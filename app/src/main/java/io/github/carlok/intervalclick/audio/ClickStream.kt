package io.github.carlok.intervalclick.audio

/**
 * An endless (or bounded) sequence of clicks, addressed by frame index.
 *
 * The stream is a pure function of the frame counter: frame `n` is either inside a click or
 * silent, decided by `n % intervalFrames`. Nothing is scheduled and nothing is slept, so a late
 * audio callback shifts which block a click lands in, never when it lands relative to its
 * neighbours.
 *
 * @param intervalSeconds spacing between click onsets, 1 s to 15 min.
 * @param doubleClick when true each period plays a second click [doubleClickGapMillis] after the
 *   first, which is audible as a marker at short intervals and still unambiguous at long ones.
 * @param autoStopFrames total frames to produce before the run ends, or null to run indefinitely.
 */
class ClickStream(
    intervalSeconds: Double,
    private val doubleClick: Boolean = false,
    private val doubleClickGapMillis: Double = 120.0,
    private val synthesizer: ClickSynthesizer = ClickSynthesizer(),
    private val autoStopFrames: Long? = null,
) {
    private val click: ShortArray = synthesizer.render()
    private val gapFrames: Int = Timing.framesForMillis(doubleClickGapMillis)

    /** Frames between click onsets. At least one, so a nonsense interval cannot divide by zero. */
    val intervalFrames: Long =
        Timing.framesForSeconds(intervalSeconds).coerceAtLeast(1L)

    /**
     * A double click needs room for both clicks inside one period. If the interval is too short,
     * the second click is dropped rather than overlapping the next period, which would produce a
     * third click at a spacing the user did not ask for.
     */
    val doubleClickFits: Boolean =
        gapFrames + click.size <= intervalFrames

    /** Frames produced so far. This, not a clock, is what the UI counts down from. */
    var framesWritten: Long = 0L
        private set

    val finished: Boolean
        get() = autoStopFrames != null && framesWritten >= autoStopFrames

    fun sampleAt(frame: Long): Short {
        val offset = frame % intervalFrames
        if (offset < click.size) return click[offset.toInt()]
        if (doubleClick && doubleClickFits) {
            if (offset >= gapFrames && offset < gapFrames + click.size) {
                return click[(offset - gapFrames).toInt()]
            }
        }
        return 0
    }

    /**
     * Renders the next block. Returns fewer than [size] frames only when an auto-stop boundary
     * falls inside the block, and an empty array once the run is finished — the caller treats
     * empty as "stop", never as "silence".
     */
    fun renderBlock(size: Int): ShortArray {
        require(size > 0) { "block size must be positive" }
        val remaining = autoStopFrames?.let { (it - framesWritten).coerceAtLeast(0L) }
        val count = if (remaining == null) size else minOf(size.toLong(), remaining).toInt()
        if (count <= 0) return ShortArray(0)
        val block = ShortArray(count)
        val start = framesWritten
        for (i in 0 until count) {
            block[i] = sampleAt(start + i)
        }
        framesWritten += count
        return block
    }

    /**
     * Frames until the next click onset, for a countdown that matches the audio exactly. It is 0
     * when the next frame to be written is itself an onset, including before the first block.
     */
    fun framesUntilNextClick(): Long =
        (intervalFrames - framesWritten % intervalFrames) % intervalFrames
}
