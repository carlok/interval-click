package io.github.carlok.intervalclick.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimingTest {

    @Test
    fun `one second is the sample rate in frames`() {
        assertEquals(44_100L, Timing.framesForSeconds(1.0))
    }

    @Test
    fun `sixty seconds is 2 646 000 frames`() {
        assertEquals(2_646_000L, Timing.framesForSeconds(60.0))
    }

    @Test
    fun `fifteen minutes is 39 690 000 frames`() {
        assertEquals(39_690_000L, Timing.framesForSeconds(15.0 * 60.0))
    }

    @Test
    fun `milliseconds convert at the same rate`() {
        assertEquals(44, Timing.framesForMillis(1.0))
        assertEquals(4_410, Timing.framesForMillis(100.0))
        assertEquals(5_292, Timing.framesForMillis(120.0))
    }

    @Test
    fun `no auto stop means no frame limit`() {
        assertNull(Timing.autoStopFrames(null))
        assertNull(Timing.autoStopFrames(0))
        assertNull(Timing.autoStopFrames(-5))
        assertNull(Timing.runDurationSeconds(null))
    }

    @Test
    fun `auto stop is real minutes in frames whatever the interval is`() {
        // Ten minutes is 600 s of audio: 26,460,000 frames at 44.1 kHz.
        assertEquals(26_460_000L, Timing.autoStopFrames(10))
        // One hour is 3600 s: 158,760,000 frames.
        assertEquals(158_760_000L, Timing.autoStopFrames(60))
        assertEquals(600.0, Timing.runDurationSeconds(10)!!, 1e-9)
    }

    @Test
    fun `seconds and frames round trip`() {
        val frames = Timing.framesForSeconds(7.5)
        assertEquals(7.5, Timing.secondsForFrames(frames), 1e-6)
    }
}
