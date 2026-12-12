package com.example.ashavaani.speech.whisper

import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.speech.SttEvent

/**
 * Total RAM below which the app uses ggml-base instead of ggml-small.
 *
 * 4 GiB is the single threshold: a 6 GB Poco-class phone reports about 5.5-5.8 GiB of total RAM
 * and keeps the default (small), while 2-3 GB devices fall back to base. Change only here.
 */
const val WHISPER_LOW_RAM_THRESHOLD_BYTES: Long = 4L * 1024L * 1024L * 1024L

/** True when the device has less RAM than [WHISPER_LOW_RAM_THRESHOLD_BYTES]. */
fun isLowRamDevice(totalMemBytes: Long): Boolean = totalMemBytes in 1 until WHISPER_LOW_RAM_THRESHOLD_BYTES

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

/** whisper.cpp language codes; forced like the debug screen, never auto-detected. */
fun AppLanguage.whisperLanguageCode(): String = when (this) {
    AppLanguage.MR -> "mr"
    AppLanguage.HI -> "hi"
    AppLanguage.EN -> "en"
}

/**
 * Initial prompt that keeps the decoder in Devanagari script. Encoder/decoder prompt text, not a
 * medical rule: it carries no sign ids, risk levels or advice. English gets no prompt.
 * NEEDS HUMAN REVIEW (see STATUS.md): wording and prompt-echo behaviour on a device.
 */
fun devanagariPrompt(language: AppLanguage): String = when (language) {
    AppLanguage.MR -> "रुग्ण मराठीत बोलत आहे."
    AppLanguage.HI -> "मरीज़ हिंदी में बोल रहा है।"
    AppLanguage.EN -> ""
}

/** Maps raw whisper output to an engine event. Blank output is "nothing heard", never a result. */
fun transcriptionEvent(text: String): SttEvent {
    val trimmed = text.trim()
    return if (trimmed.isEmpty()) SttEvent.NoSpeech else SttEvent.Final(trimmed)
}
