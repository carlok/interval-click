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
        assertNull(Timing.autoStopFrames(60.0, null))
        assertNull(Timing.autoStopFrames(60.0, 0))
        assertNull(Timing.autoStopFrames(60.0, -5))
    }

    @Test
    fun `auto stop is the run duration in frames not the click count`() {
        // Ten minutes at a sixty second interval: 600 s of audio, not 10 clicks of audio.
        assertEquals(26_460_000L, Timing.autoStopFrames(60.0, 10))
        assertEquals(26_460_000L, Timing.autoStopFrames(10.0, 60))
        assertEquals(600.0, Timing.runDurationSeconds(60.0, 10)!!, 1e-9)
    }

    @Test
    fun `seconds and frames round trip`() {
        val frames = Timing.framesForSeconds(7.5)
        assertEquals(7.5, Timing.secondsForFrames(frames), 1e-6)
    }
}
