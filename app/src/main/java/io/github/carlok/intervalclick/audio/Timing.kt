package io.github.carlok.intervalclick.audio

import kotlin.math.roundToInt
import kotlin.math.roundToLong

/**
 * Frame arithmetic for the click stream.
 *
 * Every duration in this app is expressed in frames, never in wall-clock time: the spacing
 * between clicks is derived from how many frames have been written, so it cannot drift when the
 * device is busy, when the screen turns off, or when the audio callback is late. Timers would give
 * an average interval; counting frames gives an exact one.
 */
object Timing {

    /** 44.1 kHz mono. One frame is one sample, one channel: frames and samples are the same thing. */
    const val SAMPLE_RATE = 44_100

    const val MIN_INTERVAL_SECONDS = 1
    const val MAX_INTERVAL_SECONDS = 15 * 60

    fun framesForSeconds(seconds: Double): Long = (seconds * SAMPLE_RATE).roundToLong()

    fun framesForMillis(millis: Double): Int = (millis * SAMPLE_RATE / 1000.0).roundToInt()

    fun secondsForFrames(frames: Long): Double = frames.toDouble() / SAMPLE_RATE

    /** Length of one playback run in frames, or null when the run is not bounded. */
    fun autoStopFrames(intervalSeconds: Double, autoStopMinutes: Int?): Long? {
        if (autoStopMinutes == null || autoStopMinutes <= 0) return null
        return framesForSeconds(intervalSeconds * 60.0 * autoStopMinutes)
    }

    /**
     * Wall-clock duration of a bounded run. This is the interval multiplied by the number of
     * minutes, which is what the user asked for, not the number of clicks times the interval.
     */
    fun runDurationSeconds(intervalSeconds: Double, autoStopMinutes: Int?): Double? {
        if (autoStopMinutes == null || autoStopMinutes <= 0) return null
        return intervalSeconds * 60.0 * autoStopMinutes
    }
}
