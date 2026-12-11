package com.example.ashavaani.speech

import android.content.Context
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.annotation.RequiresApi

/**
 * The only place allowed to reference SpeechRecognizer methods added in API 31.
 *
 * Keeping both calls in a dedicated `object` that is annotated with [RequiresApi] means
 * devices below API 31 never load this class, so class verification cannot fail with a
 * VerifyError / NoSuchMethodError. `AndroidSttEngine` must never call these directly.
 */
@RequiresApi(Build.VERSION_CODES.S)
private object OnDeviceSpeechRecognizerApi31 {

    fun isAvailable(context: Context): Boolean =
        SpeechRecognizer.isOnDeviceRecognitionAvailable(context)

    fun create(context: Context): SpeechRecognizer =
        SpeechRecognizer.createOnDeviceSpeechRecognizer(context)
}

/**
 * API-level-safe SpeechRecognizer factory/availability check.
 *
 * - API 31+: on-device recognizer only (same behavior as before).
 * - API 26-30: system [SpeechRecognizer.createSpeechRecognizer] fallback. No API 31 method
 *   reference is reachable from this branch, and `EXTRA_PREFER_OFFLINE` is still set by
 *   [AndroidSttEngine] (a hint, not a guarantee: the recognizer service may use network).
 */
internal object SpeechRecognizerCompat {

    fun isAvailable(context: Context): Boolean {
        val onDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        return if (onDevice) {
            OnDeviceSpeechRecognizerApi31.isAvailable(context)
        } else {
            SpeechRecognizer.isRecognitionAvailable(context)
        }
    }

    fun create(context: Context): SpeechRecognizer? =
        runCatching {
            val onDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            if (onDevice) {
                OnDeviceSpeechRecognizerApi31.create(context)
            } else {
                SpeechRecognizer.createSpeechRecognizer(context)
            }
        }.getOrNull()
}
