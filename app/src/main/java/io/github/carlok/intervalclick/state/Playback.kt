package io.github.carlok.intervalclick.state

import io.github.carlok.intervalclick.data.Settings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The one place the UI and the service agree on what is happening.
 *
 * The service is the writer; the UI only reads. That direction matters: a screen that kept its own
 * idea of "running" would disagree with the audio as soon as a media button or the notification
 * stopped playback, so there is a single source and the UI renders it.
 *
 * The service lives in the app's process, so this survives configuration changes and screen
 * rotation. If the process is killed the service is gone too, and `running = false` is then the
 * truth rather than a stale flag.
 */
object Playback {

    private val _running = MutableStateFlow(false)
    val running: StateFlow<Boolean> = _running.asStateFlow()

    /** Seconds until the next click onset, derived from frames written, not from a timer. */
    private val _secondsToNextClick = MutableStateFlow(0.0)
    val secondsToNextClick: StateFlow<Double> = _secondsToNextClick.asStateFlow()

    private val _secondsPlayed = MutableStateFlow(0.0)
    val secondsPlayed: StateFlow<Double> = _secondsPlayed.asStateFlow()

    /**
     * Settings the session was last started with. Media buttons start playback without any UI in
     * front of the user, so the service needs a copy of what was playing.
     */
    var lastSettings: Settings = Settings.DEFAULT

    fun markRunning(settings: Settings) {
        lastSettings = settings
        _running.value = true
        _secondsPlayed.value = 0.0
        _secondsToNextClick.value = settings.intervalSeconds.toDouble()
    }

    fun markStopped() {
        _running.value = false
        _secondsPlayed.value = 0.0
        _secondsToNextClick.value = 0.0
    }

    fun reportProgress(secondsPlayed: Double, secondsToNextClick: Double) {
        _secondsPlayed.value = secondsPlayed
        _secondsToNextClick.value = secondsToNextClick
    }
}
