package cat.rellotgeparlant.speech

import kotlin.math.roundToInt

/** Converts the settings slider (10–100 %) to the phone's alarm-volume steps and back. */
object VoiceVolume {
    const val MIN_PERCENT = 10

    /** The alarm-volume step for a slider percentage; never 0 (silent) when the phone has steps. */
    fun indexFor(percent: Int, maxIndex: Int): Int {
        if (maxIndex <= 0) return 0
        return (percent / 100f * maxIndex).roundToInt().coerceIn(1, maxIndex)
    }

    /** The slider percentage for an alarm-volume step, clamped to the slider's range. */
    fun percentFor(index: Int, maxIndex: Int): Int {
        if (maxIndex <= 0) return 100
        return (index * 100f / maxIndex).roundToInt().coerceIn(MIN_PERCENT, 100)
    }
}
