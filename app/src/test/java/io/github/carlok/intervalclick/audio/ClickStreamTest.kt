package io.github.carlok.intervalclick.audio

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ClickStreamTest {

    private fun stream(
        intervalSeconds: Double = 1.0,
        doubleClick: Boolean = false,
        autoStopFrames: Long? = null,
        volume: Float = 0.8f,
    ) = ClickStream(
        intervalSeconds = intervalSeconds,
        doubleClick = doubleClick,
        synthesizer = ClickSynthesizer(volume = volume),
        autoStopFrames = autoStopFrames,
    )

    /** Loudest sample in [length] frames from [start]. A sine starts at zero, so one frame is not enough. */
    private fun ClickStream.peakFrom(start: Long, length: Int): Int =
        (0 until length).maxOf { abs(sampleAt(start + it).toInt()) }

    @Test
    fun `interval frames come from the interval in seconds`() {
        assertEquals(44_100L, stream(1.0).intervalFrames)
        assertEquals(2_646_000L, stream(60.0).intervalFrames)
        assertEquals(39_690_000L, stream(900.0).intervalFrames)
    }

    @Test
    fun `first frame is the click and the click lasts its own length`() {
        val s = stream(intervalSeconds = 1.0)
        val clickLength = ClickSynthesizer().lengthFrames
        assertTrue("click region must be audible", s.peakFrom(0, clickLength) > 1_000)
        // The device is silent immediately after the click, for the rest of the period.
        assertEquals(0.toShort(), s.sampleAt(clickLength.toLong()))
        assertEquals(0.toShort(), s.sampleAt(clickLength + 1L))
        assertEquals(0.toShort(), s.sampleAt(44_099L))
    }

    @Test
    fun `next click lands exactly one interval later`() {
        val s = stream(intervalSeconds = 1.0)
        val clickLength = ClickSynthesizer().lengthFrames
        assertEquals(s.sampleAt(0), s.sampleAt(44_100L))
        assertTrue("second click must be audible", s.peakFrom(44_100L, clickLength) > 1_000)
        assertEquals(0.toShort(), s.sampleAt(44_100L + clickLength))
    }

    @Test
    fun `double click second onset sits at the gap offset`() {
        val s = stream(intervalSeconds = 1.0, doubleClick = true)
        val gap = Timing.framesForMillis(120.0)
        val clickLength = ClickSynthesizer().lengthFrames
        assertEquals("nothing between the two clicks", 0.toShort(), s.sampleAt(gap - 1L))
        assertEquals("second click starts at the gap", s.sampleAt(0), s.sampleAt(gap.toLong()))
        assertEquals(0.toShort(), s.sampleAt(gap + clickLength.toLong()))
    }

    @Test
    fun `a double click that cannot fit is dropped rather than overlapping`() {
        // 0.13 s cannot hold a 120 ms gap plus a 12 ms click twice; the flag is reported false and
        // the stream behaves as a single click instead of inventing a third onset.
        val s = stream(intervalSeconds = 0.13, doubleClick = true)
        assertFalse(s.doubleClickFits)
        assertEquals(0.toShort(), s.sampleAt(Timing.framesForMillis(120.0).toLong()))
    }

    @Test
    fun `block rendering is frame exact and contiguous`() {
        val one = stream(intervalSeconds = 1.0)
        val two = stream(intervalSeconds = 1.0)
        val whole = one.renderBlock(8_192)
        val first = two.renderBlock(4_096)
        val second = two.renderBlock(4_096)
        assertArrayEquals(whole, first + second)
        assertEquals(8_192L, one.framesWritten)
        assertEquals(8_192L, two.framesWritten)
    }

    @Test
    fun `auto stop truncates the final block and then reports finished`() {
        val total = Timing.framesForSeconds(1.0) * 2 // two clicks, 2 s of audio
        val s = stream(intervalSeconds = 1.0, autoStopFrames = total)
        var produced = 0L
        while (!s.finished) {
            val block = s.renderBlock(1_000)
            assertTrue("block must never exceed the budget", s.framesWritten <= total)
            produced += block.size
        }
        assertEquals(total, produced)
        assertEquals(0, s.renderBlock(1_000).size)
    }

    @Test
    fun `countdown matches the audio position`() {
        val s = stream(intervalSeconds = 2.0)
        assertEquals(0L, s.framesUntilNextClick())
        s.renderBlock(44_100) // half a period
        assertEquals(44_100L, s.framesUntilNextClick())
        s.renderBlock(44_100) // exactly on the next onset
        assertEquals(0L, s.framesUntilNextClick())
    }

    @Test
    fun `zero volume produces silence but still counts frames`() {
        val s = stream(intervalSeconds = 1.0, volume = 0f)
        val block = s.renderBlock(4_096)
        assertTrue(block.all { it.toInt() == 0 })
        assertEquals(4_096L, s.framesWritten)
    }
}
