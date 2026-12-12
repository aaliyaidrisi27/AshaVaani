package com.example.ashavaani.speech

import kotlin.math.sqrt

/**
 * Pure helpers for the recorder: PCM16 -> float conversion and a simple energy-based silence
 * check. No Android types, so it is unit-testable on the JVM.
 *
 * The threshold is a coarse "is there any signal" gate, not a voice-activity detector: it exists
 * to show a clear "No speech" state instead of transcribing 30 s of room noise. Tune on device.
 */
object SpeechEnergy {

    /** RMS below ~-46 dBFS is treated as silence. */
    const val DEFAULT_RMS_THRESHOLD = 0.005f

    /** Converts [count] mono PCM16 samples to the float range used by the JNI bridge (-1..1). */
    fun pcm16ToFloat(samples: ShortArray, count: Int = samples.size): FloatArray {
        require(count in 0..samples.size) { "count $count outside 0..${samples.size}" }
        return FloatArray(count) { samples[it] / 32768f }
    }

    fun rms(samples: FloatArray): Float {
        if (samples.isEmpty()) return 0f
        var sum = 0.0
        for (sample in samples) {
            sum += sample.toDouble() * sample.toDouble()
        }
        return sqrt(sum / samples.size).toFloat()
    }

    fun isSilent(
        samples: FloatArray,
        threshold: Float = DEFAULT_RMS_THRESHOLD
    ): Boolean = samples.isEmpty() || rms(samples) < threshold
}
