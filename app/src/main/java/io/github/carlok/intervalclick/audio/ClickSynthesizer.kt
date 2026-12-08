package io.github.carlok.intervalclick.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Generates the click in code — there is no audio asset in this repository.
 *
 * The waveform is a tone at [pitchHz] shaped by a short attack and an exponential decay. The attack
 * matters more than the tone: a click that starts at full amplitude sounds like a pop and leaks
 * energy into neighbouring samples, while a one-millisecond ramp keeps the transient sharp without
 * the thump. Output is normalised so the loudest sample is exactly [volume] of full scale, which is
 * what makes the volume control mean something and the peak testable.
 */
class ClickSynthesizer(
    private val sampleRate: Int = Timing.SAMPLE_RATE,
    private val clickMillis: Double = 12.0,
    private val pitchHz: Double = 1000.0,
    private val volume: Float = 0.8f,
) {
    /** Frames occupied by one click. Zero when the click has no duration or the volume is nil. */
    val lengthFrames: Int = (clickMillis * sampleRate / 1000.0).roundToInt()

    private val attackMillis: Double = minOf(1.0, clickMillis / 4.0)

    fun render(): ShortArray {
        if (lengthFrames <= 0) return ShortArray(0)
        val peakTarget = (volume.coerceIn(0f, 1f) * Short.MAX_VALUE).roundToInt()
        if (peakTarget <= 0) return ShortArray(lengthFrames)

        val raw = DoubleArray(lengthFrames)
        val attackFrames = (attackMillis * sampleRate / 1000.0).coerceAtLeast(1.0)
        val decayTau = lengthFrames / 4.0
        var maxAbs = 0.0
        for (i in raw.indices) {
            val t = i.toDouble() / sampleRate
            val attack = if (i < attackFrames) (i + 1) / attackFrames else 1.0
            val decay = exp(-(i.toDouble() / decayTau))
            val value = sin(2.0 * PI * pitchHz * t) * attack * decay
            raw[i] = value
            val magnitude = abs(value)
            if (magnitude > maxAbs) maxAbs = magnitude
        }
        if (maxAbs == 0.0) return ShortArray(lengthFrames)

        val scale = peakTarget / maxAbs
        return ShortArray(lengthFrames) { index ->
            (raw[index] * scale).roundToInt().coerceIn(
                Short.MIN_VALUE.toInt(),
                Short.MAX_VALUE.toInt(),
            ).toShort()
        }
    }
}
