package io.github.carlok.intervalclick.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import io.github.carlok.intervalclick.MainActivity
import io.github.carlok.intervalclick.R
import io.github.carlok.intervalclick.audio.ClickStream
import io.github.carlok.intervalclick.audio.ClickSynthesizer
import io.github.carlok.intervalclick.audio.Timing
import io.github.carlok.intervalclick.data.Settings
import io.github.carlok.intervalclick.data.SettingsRepository
import io.github.carlok.intervalclick.state.Playback
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.concurrent.thread

/**
 * Plays the click for as long as the user wants, with the screen off.
 *
 * Three decisions shape this class:
 *
 *  * A foreground service of type `mediaPlayback`, because the click is media the user started and
 *    expects to keep playing; anything else would be killed when the app leaves the foreground.
 *  * A partial wake lock, because the CPU must not sleep while the audio thread is still writing
 *    frames. The screen may — and should — turn off.
 *  * Spacing comes from frames written. There is no `Handler`, no `Timer`, no `delay`: the audio
 *    thread writes blocks and the stream decides where clicks fall, so a scheduling hiccup can
 *    only make a click late inside its block, never drift the interval.
 *
 * Audio focus is deliberately not requested. This app is a metronome, not media the user is
 * listening to, and stealing focus would silence other audio for hours.
 */
class ClickService : Service() {

    private var audioThread: Thread? = null
    @Volatile
    private var track: AudioTrack? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private var mediaSession: MediaSession? = null

    @Volatile
    private var running = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
        mediaSession = MediaSession(this, MEDIA_SESSION_TAG).apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() {
                    // A media button or lock-screen play starts with the settings that were last
                    // playing; there may be no Activity in front of the user to supply them.
                    startPlayback(Playback.lastSettings)
                }

                override fun onPause() {
                    stopPlayback()
                }

                override fun onStop() {
                    stopPlayback()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopPlayback()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val settings = settingsFrom(intent)
                startPlayback(settings)
                return START_STICKY
            }
            else -> {
                // A null intent means the system restarted the service after killing the process
                // (memory pressure, an aggressive vendor battery manager). Playback that was
                // running then should come back; playback that was stopped on purpose must not.
                if (intent == null && wasPlaying()) {
                    val resumed = runCatching {
                        val saved = runBlocking { SettingsRepository(applicationContext).settings.first() }
                        startPlayback(saved)
                    }
                    if (resumed.isFailure) {
                        // Android may refuse to start a foreground service from the background.
                        setPlaying(false)
                        stopSelf()
                        return START_NOT_STICKY
                    }
                    return START_STICKY
                }
                if (intent == null) {
                    stopSelf()
                    return START_NOT_STICKY
                }
                return START_STICKY
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        stopAudio()
        mediaSession?.release()
        mediaSession = null
        Playback.markStopped()
        super.onDestroy()
    }

    private fun settingsFrom(intent: Intent): Settings = Settings(
        intervalSeconds = intent.getIntExtra(EXTRA_INTERVAL_SECONDS, Settings.DEFAULT_INTERVAL_SECONDS),
        pitchHz = intent.getFloatExtra(EXTRA_PITCH_HZ, Settings.DEFAULT_PITCH_HZ),
        volume = intent.getFloatExtra(EXTRA_VOLUME, Settings.DEFAULT_VOLUME),
        doubleClick = intent.getBooleanExtra(EXTRA_DOUBLE_CLICK, Settings.DEFAULT_DOUBLE_CLICK),
        autoStopMinutes = intent.getIntExtra(
            EXTRA_AUTO_STOP_MINUTES,
            Settings.DEFAULT_AUTO_STOP_MINUTES,
        ),
    ).sanitized()

    @Synchronized
    private fun startPlayback(requested: Settings) {
        val settings = requested.sanitized()
        if (running) {
            stopAudio()
            audioThread?.let { old ->
                old.interrupt()
                runCatching { old.join(1_000) }
            }
            audioThread = null
        }

        // ServiceCompat applies the service type on API 29+ and ignores it below, so minSdk 26 is fine.
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            buildNotification(settings),
            android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        acquireWakeLock()
        setPlaying(true)

        val stream = ClickStream(
            intervalSeconds = settings.intervalSeconds.toDouble(),
            doubleClick = settings.doubleClick,
            synthesizer = ClickSynthesizer(
                pitchHz = settings.pitchHz.toDouble(),
                volume = settings.volume,
            ),
            autoStopFrames = Timing.autoStopFrames(
                settings.autoStopMinutes.takeIf { it > 0 },
            ),
        )
        val audioTrack = buildTrack()
        track = audioTrack
        running = true
        Playback.markRunning(settings)
        publishMediaState(PlaybackState.STATE_PLAYING)

        audioThread = thread(start = true, name = "click-audio") {
            audioTrack.play()
            val block = ShortArray(BLOCK_FRAMES)
            try {
                var failures = 0
                render@ while (running) {
                    val rendered = stream.renderBlock(block.size)
                    if (rendered.isEmpty()) break
                    var offset = 0
                    while (running && offset < rendered.size) {
                        // Blocking write: this is the only place the thread waits, and it waits on
                        // the audio device, which is what keeps the click spacing honest.
                        val written = writeBlock(rendered, offset)
                        if (written > 0) {
                            offset += written
                            failures = 0
                            continue
                        }
                        // The device refused the write: the track died (audio server restart, route
                        // change to or from Bluetooth, a vendor power manager). Ignoring this would
                        // leave the thread spinning in silence while the UI claims to be playing.
                        if (!running) break@render
                        failures++
                        if (!pauseThenRebuild(failures)) break@render
                    }
                    Playback.reportProgress(
                        secondsPlayed = Timing.secondsForFrames(stream.framesWritten),
                        secondsToNextClick = Timing.secondsForFrames(stream.framesUntilNextClick()),
                    )
                }
            } finally {
                // Ran to the end of its frame budget (auto-stop) or told to stop.
                if (running) {
                    running = false
                    stopAudio()
                    stopForegroundAndSelf()
                }
            }
        }
    }

    /** Writes the rest of [data] from [offset]; returns frames accepted, or <= 0 on failure. */
    private fun writeBlock(data: ShortArray, offset: Int): Int {
        val current = track ?: return -1
        return runCatching { current.write(data, offset, data.size - offset) }.getOrDefault(-1)
    }

    /**
     * Waits a growing, bounded time and then replaces the dead track. Returns false only when
     * playback was stopped meanwhile; a device that is still unavailable is retried, because
     * stopping silently is exactly the failure this exists to remove.
     */
    private fun pauseThenRebuild(failures: Int): Boolean {
        // An interrupt (stop pressed) cuts the sleep short; `running` then decides what happens.
        runCatching { Thread.sleep(minOf(2_000L, 100L * failures)) }
        return running && rebuildTrack()
    }

    @Synchronized
    private fun rebuildTrack(): Boolean {
        if (!running) return false
        track?.let { old -> runCatching { old.release() } }
        track = runCatching { buildTrack().also { it.play() } }.getOrNull()
        return true
    }

    @Synchronized
    private fun stopPlayback() {
        running = false
        audioThread?.let { worker ->
            worker.interrupt()
            runCatching { worker.join(1_000) }
        }
        audioThread = null
        stopAudio()
        Playback.markStopped()
        publishMediaState(PlaybackState.STATE_STOPPED)
        stopForegroundAndSelf()
    }

    private fun stopAudio() {
        running = false
        track?.let { audioTrack ->
            runCatching { audioTrack.pause() }
            runCatching { audioTrack.flush() }
            runCatching { audioTrack.stop() }
            runCatching { audioTrack.release() }
        }
        track = null
        releaseWakeLock()
    }

    private fun stopForegroundAndSelf() {
        setPlaying(false)
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildTrack(): AudioTrack {
        val minBuffer = AudioTrack.getMinBufferSize(
            Timing.SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        val bufferBytes = maxOf(minBuffer * 2, BLOCK_FRAMES * 2 * 4)
        return AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(Timing.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setBufferSizeInBytes(bufferBytes)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
    }

    private fun acquireWakeLock() {
        if (wakeLock != null) return
        val power = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = power.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, WAKE_LOCK_TAG).apply {
            setReferenceCounted(false)
            acquire()
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock -> if (lock.isHeld) runCatching { lock.release() } }
        wakeLock = null
    }

    private fun publishMediaState(state: Int) {
        val session = mediaSession ?: return
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(
                    PlaybackState.ACTION_PLAY or
                        PlaybackState.ACTION_PAUSE or
                        PlaybackState.ACTION_PLAY_PAUSE or
                        PlaybackState.ACTION_STOP,
                )
                .setState(state, PlaybackState.PLAYBACK_POSITION_UNKNOWN, 1.0f)
                .build(),
        )
    }

    private fun setPlaying(playing: Boolean) {
        getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_PLAYING, playing).apply()
    }

    private fun wasPlaying(): Boolean =
        getSharedPreferences(STATE_PREFS, Context.MODE_PRIVATE).getBoolean(KEY_PLAYING, false)

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.notification_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.notification_channel_description)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(settings: Settings): Notification {
        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, ClickService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val interval = formatInterval(settings.intervalSeconds)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_text, interval))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.notification_stop), stop)
            .build()
    }

    private fun formatInterval(seconds: Int): String = when {
        seconds % 60 == 0 -> "${seconds / 60} min"
        else -> "$seconds s"
    }

    companion object {
        const val ACTION_START = "io.github.carlok.intervalclick.action.START"
        const val ACTION_STOP = "io.github.carlok.intervalclick.action.STOP"

        const val EXTRA_INTERVAL_SECONDS = "interval_seconds"
        const val EXTRA_PITCH_HZ = "pitch_hz"
        const val EXTRA_VOLUME = "volume"
        const val EXTRA_DOUBLE_CLICK = "double_click"
        const val EXTRA_AUTO_STOP_MINUTES = "auto_stop_minutes"

        private const val CHANNEL_ID = "click_playback"
        private const val NOTIFICATION_ID = 1
        private const val BLOCK_FRAMES = 2048
        private const val WAKE_LOCK_TAG = "IntervalClick::click"
        private const val MEDIA_SESSION_TAG = "IntervalClick"
        private const val STATE_PREFS = "service_state"
        private const val KEY_PLAYING = "playing"

        /** Starts playback from the UI. */
        fun start(context: Context, settings: Settings) {
            val intent = Intent(context, ClickService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_INTERVAL_SECONDS, settings.intervalSeconds)
                putExtra(EXTRA_PITCH_HZ, settings.pitchHz)
                putExtra(EXTRA_VOLUME, settings.volume)
                putExtra(EXTRA_DOUBLE_CLICK, settings.doubleClick)
                putExtra(EXTRA_AUTO_STOP_MINUTES, settings.autoStopMinutes)
            }
            context.startForegroundService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, ClickService::class.java).setAction(ACTION_STOP)
            context.startService(intent)
        }
    }
}
