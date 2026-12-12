package com.example.ashavaani.speech.whisper

import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.speech.SttEvent
import com.example.ashavaani.speech.SttSelection

/**
 * Total RAM boundary between the two supported models: at or above it ggml-small is the default,
 * below it ggml-base. This is the ONE threshold used for model choice; ramp it here only.
 *
 * A 6 GB Poco-class phone reports about 5.5-5.8 GiB of total RAM and keeps small; 2-3 GB devices
 * fall back to base.
 */
const val WHISPER_LOW_RAM_THRESHOLD_BYTES: Long = 4L * 1024L * 1024L * 1024L

/**
 * Lower bound for running whisper at all, derived from the threshold above: two thirds of the
 * small/base boundary (base q5_1 plus the Android runtime does not fit comfortably below it).
 */
val WHISPER_MIN_RAM_BYTES: Long get() = WHISPER_LOW_RAM_THRESHOLD_BYTES / 3 * 2

/** True when the device is below [WHISPER_LOW_RAM_THRESHOLD_BYTES] (unknown 0 is not low). */
fun isLowRamDevice(totalMemBytes: Long): Boolean = totalMemBytes in 1 until WHISPER_LOW_RAM_THRESHOLD_BYTES

/** False when RAM is unknown or too small: whisper must then fall back to the next engine. */
fun ramIsEnoughForWhisper(totalMemBytes: Long): Boolean = totalMemBytes >= WHISPER_MIN_RAM_BYTES

/** Default model: small, base on low-RAM devices (PLAN.md Stage 3b). Never tiny. */
fun defaultWhisperModel(lowRam: Boolean): WhisperModelKind =
    if (lowRam) WhisperModelKind.BASE_Q5_1 else WhisperModelKind.SMALL_Q5_1

/**
 * Picks the model to run: the default for this device when it is usable, otherwise the other
 * supported model. Null means neither model is usable, so Whisper must not be selected.
 */
fun pickWhisperModel(
    lowRam: Boolean,
    isUsable: (WhisperModelKind) -> Boolean
): WhisperModelKind? {
    val preferred = defaultWhisperModel(lowRam)
    if (isUsable(preferred)) return preferred
    return WhisperModelKind.entries.firstOrNull { it != preferred && isUsable(it) }
}

/**
 * Full gate used by the controller before Whisper is offered at all: model file present,
 * arm64 native library loaded, and enough RAM. The SHA-256 is still checked before every load.
 */
fun whisperIsSelectable(
    modelFileComplete: Boolean,
    jniLoaded: Boolean,
    arm64: Boolean,
    totalMemBytes: Long
): Boolean = modelFileComplete && jniLoaded && arm64 && ramIsEnoughForWhisper(totalMemBytes)

/** What the Listening screen tells the user when the model cannot be used. */
enum class WhisperProblem { MISSING, INVALID }

/** Model state -> user-facing problem. [WhisperModelState.Ready] has none. */
fun whisperProblem(modelState: WhisperModelState): WhisperProblem? = when (modelState) {
    WhisperModelState.Missing -> WhisperProblem.MISSING
    is WhisperModelState.Invalid -> WhisperProblem.INVALID
    is WhisperModelState.Ready -> null
}

/**
 * Next engine after a Whisper attempt failed (native load error, out of memory, corrupt model).
 * Whisper is not retried in the same process; the stock recognizer is the allowed fallback.
 */
fun fallbackSelectionAfterWhisperFailure(speechRecognizerAvailable: Boolean): SttSelection =
    if (speechRecognizerAvailable) SttSelection.SpeechRecognizer else SttSelection.Unavailable

/** whisper.cpp language codes; forced like the debug screen, never auto-detected. */
fun AppLanguage.whisperLanguageCode(): String = when (this) {
    AppLanguage.MR -> "mr"
    AppLanguage.HI -> "hi"
    AppLanguage.EN -> "en"
}

/** Maps raw whisper output to an engine event. Blank output is "nothing heard", never a result. */
fun transcriptionEvent(text: String): SttEvent {
    val trimmed = text.trim()
    return if (trimmed.isEmpty()) SttEvent.NoSpeech else SttEvent.Final(trimmed)
}
