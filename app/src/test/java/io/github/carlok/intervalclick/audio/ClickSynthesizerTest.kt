package io.github.carlok.intervalclick.audio

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClickSynthesizerTest {

    @Test
    fun `click length follows the requested duration`() {
        val synthesizer = ClickSynthesizer(clickMillis = 12.0)
        assertEquals(529, synthesizer.lengthFrames)
        assertEquals(529, synthesizer.render().size)
    }

    @Test
    fun `peak equals the volume setting`() {
        // JUnit 4 has no assertEquals(Int, Int, delta); the one-unit tolerance is expressed in the
        // Double overload because rounding a scaled sample can land one step either side.
        val half = ClickSynthesizer(volume = 0.5f).render()
        val expectedHalf = (0.5f * Short.MAX_VALUE).toDouble()
        assertEquals(expectedHalf, half.maxOf { abs(it.toInt()) }.toDouble(), 1.0)

        val full = ClickSynthesizer(volume = 1.0f).render()
        assertEquals(
            Short.MAX_VALUE.toDouble(),
            full.maxOf { abs(it.toInt()) }.toDouble(),
            1.0,
        )
    }

    @Test
    fun `zero volume is silence of the right length`() {
        val silent = ClickSynthesizer(volume = 0f).render()
        assertEquals(529, silent.size)
        assertTrue(silent.all { it.toInt() == 0 })
    }

    @Test
    fun `click starts near zero and decays`() {
        val click = ClickSynthesizer(clickMillis = 12.0, pitchHz = 1000.0).render()
        // The attack ramp means the first sample is tiny, not full scale.
        assertTrue("first sample should be small", abs(click.first().toInt()) < 3_000)
        // The tail is quieter than the body: this is the decay envelope, not a flat burst.
        val head = click.take(100).maxOf { abs(it.toInt()) }
        val tail = click.takeLast(50).maxOf { abs(it.toInt()) }
        assertTrue("tail should be quieter than head", tail < head / 4)
    }

    @Test
    fun `pitch changes the waveform`() {
        val low = ClickSynthesizer(pitchHz = 500.0).render()
        val high = ClickSynthesizer(pitchHz = 4000.0).render()
        assertEquals(low.size, high.size)
        assertTrue("different pitch must give different samples", !low.contentEquals(high))
    }
}
