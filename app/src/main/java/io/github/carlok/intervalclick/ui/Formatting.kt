package io.github.carlok.intervalclick.ui

import kotlin.math.ceil

/** Human interval, e.g. "60 s", "1 min", "2 min 30 s". Seconds are exact, never rounded up. */
fun formatInterval(seconds: Int): String = when {
    seconds < 60 -> "$seconds s"
    seconds % 60 == 0 -> "${seconds / 60} min"
    else -> "${seconds / 60} min ${seconds % 60} s"
}

/**
 * Countdown as m:ss, or s.ss under a minute so the final second is visibly counting. The value
 * comes from frames written, so it agrees with what is being heard.
 */
fun formatCountdown(seconds: Double): String {
    if (seconds <= 0.0) return "0.0"
    return if (seconds >= 60.0) {
        val whole = ceil(seconds).toInt()
        "%d:%02d".format(whole / 60, whole % 60)
    } else {
        "%.1f".format(seconds)
    }
}
