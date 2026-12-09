package io.github.carlok.intervalclick.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormattingTest {

    @Test
    fun `countdown is whole seconds as m ss`() {
        assertEquals("0:59", formatCountdown(58.2))
        assertEquals("0:33", formatCountdown(32.4))
        assertEquals("1:00", formatCountdown(60.0))
        assertEquals("15:00", formatCountdown(900.0))
    }

    @Test
    fun `countdown rounds up so it never reads zero before a click`() {
        assertEquals("0:01", formatCountdown(0.01))
        assertEquals("0:00", formatCountdown(0.0))
        assertEquals("0:00", formatCountdown(-3.0))
    }

    @Test
    fun `countdown has no decimal separator`() {
        listOf(0.5, 12.7, 59.9, 61.3).forEach { assertEquals(false, formatCountdown(it).contains(',') || formatCountdown(it).contains('.')) }
    }

    @Test
    fun `elapsed rounds down and switches to hours`() {
        assertEquals("0:26", formatElapsed(26.8))
        assertEquals("1:05", formatElapsed(65.0))
        assertEquals("1:00:00", formatElapsed(3600.0))
        assertEquals("2:03:04", formatElapsed(7384.9))
    }

    @Test
    fun `interval labels keep their short forms`() {
        assertEquals("10 s", formatInterval(10))
        assertEquals("10 min", formatInterval(600))
        assertEquals("2 min 30 s", formatInterval(150))
    }
}
