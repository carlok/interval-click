package io.github.carlok.intervalclick.ui

import kotlin.math.ceil
import kotlin.math.floor

/** Human interval, e.g. "60 s", "1 min", "2 min 30 s". Seconds are exact, never rounded up. */
fun formatInterval(seconds: Int): String = when {
    seconds < 60 -> "$seconds s"
    seconds % 60 == 0 -> "${seconds / 60} min"
    else -> "${seconds / 60} min ${seconds % 60} s"
}

private fun two(n: Int): String = n.toString().padStart(2, '0')

/**
 * Countdown as m:ss in whole seconds ("0:59", "1:00"), rounded up so it never shows 0:00 while a
 * click is still ahead. Built by hand rather than with String.format, which would use the
 * device locale for digits and separators. The value comes from frames written, so it agrees
 * with what is being heard.
 */
fun formatCountdown(seconds: Double): String {
    val whole = if (seconds <= 0.0) 0 else ceil(seconds).toInt()
    return "${whole / 60}:${two(whole % 60)}"
}

/** Elapsed time in whole seconds as m:ss, or h:mm:ss from one hour on. Rounded down. */
fun formatElapsed(seconds: Double): String {
    val whole = if (seconds <= 0.0) 0 else floor(seconds).toInt()
    val h = whole / 3600
    val m = (whole % 3600) / 60
    val s = whole % 60
    return if (h > 0) "$h:${two(m)}:${two(s)}" else "$m:${two(s)}"
}
