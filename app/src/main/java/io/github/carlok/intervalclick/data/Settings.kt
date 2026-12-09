package io.github.carlok.intervalclick.data

/**
 * Everything the app remembers, in one place. Values are stored in SI-ish units the UI also uses:
 * seconds for the interval, hertz for the pitch, 0..1 for volume, minutes for the auto-stop.
 *
 * Defaults are the ones the app ships with, and "reset to defaults" means this exact object.
 */
data class Settings(
    val intervalSeconds: Int = DEFAULT_INTERVAL_SECONDS,
    val pitchHz: Float = DEFAULT_PITCH_HZ,
    val volume: Float = DEFAULT_VOLUME,
    val doubleClick: Boolean = DEFAULT_DOUBLE_CLICK,
    val flashOnClick: Boolean = DEFAULT_FLASH_ON_CLICK,
    val autoStopMinutes: Int = DEFAULT_AUTO_STOP_MINUTES,
) {
    companion object {
        const val MIN_INTERVAL_SECONDS = 1
        const val MAX_INTERVAL_SECONDS = 15 * 60
        const val DEFAULT_INTERVAL_SECONDS = 60
        const val MIN_PITCH_HZ = 200f
        const val MAX_PITCH_HZ = 4000f
        const val DEFAULT_PITCH_HZ = 1000f
        const val DEFAULT_VOLUME = 0.8f
        const val DEFAULT_DOUBLE_CLICK = false
        const val DEFAULT_FLASH_ON_CLICK = true
        const val MIN_AUTO_STOP_MINUTES = 0
        const val MAX_AUTO_STOP_MINUTES = 24 * 60
        const val DEFAULT_AUTO_STOP_MINUTES = 0

        val DEFAULT = Settings()

        /** Presets offered under the interval field, in seconds. */
        val PRESETS = listOf(10, 30, 60, 300, 600)
    }

    /** Clamped copy: persisted or resumed values can be out of range and must not reach audio. */
    fun sanitized(): Settings = copy(
        intervalSeconds = intervalSeconds.coerceIn(MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS),
        pitchHz = pitchHz.coerceIn(MIN_PITCH_HZ, MAX_PITCH_HZ),
        volume = volume.coerceIn(0f, 1f),
        autoStopMinutes = autoStopMinutes.coerceIn(MIN_AUTO_STOP_MINUTES, MAX_AUTO_STOP_MINUTES),
    )
}
