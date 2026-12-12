package com.example.ashavaani.speech

import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.speech.whisper.fallbackSelectionAfterWhisperFailure
import kotlinx.coroutines.flow.Flow

/**
 * Result of one recognition attempt, independent of the engine behind it.
 * DOCS: docs/ARCHITECTURE.md (pipeline) and docs/DECISIONS.md (Stage 3).
 */
sealed interface SttEvent {
    /** Live text while the user is still speaking. */
    data class Partial(val text: String) : SttEvent

    /** Final text; the fix for Stage 3 is to send it to Confirm. */
    data class Final(val text: String) : SttEvent

    /** The engine is working on audio it already has (batch engines such as Whisper). */
    data object Processing : SttEvent

    /** Nothing recognisable was heard (silence or no match). */
    data object NoSpeech : SttEvent

    /** The on-device recognizer has no model for this language. */
    data object LanguageUnavailable : SttEvent

    /** RECORD_AUDIO was not granted. */
    data object PermissionDenied : SttEvent

    /** This engine cannot run on this device/build at all. */
    data object EngineUnavailable : SttEvent

    /** Any other recognizer error. Never retried over the network. */
    data object Error : SttEvent
}

/**
 * Speech-to-text contract. `TtsSpeaker` is the output side; this is the input side.
 * Implementations must stay fully offline: no INTERNET permission exists.
 */
interface SttEngine {
    /** True when this engine can run at all on this device/build. */
    fun isAvailable(): Boolean

    /**
     * Cold stream for one utterance. Collecting starts recognition; cancelling the
     * collector (or calling [stop]) ends it. The stream completes after one terminal event.
     */
    fun listen(language: AppLanguage): Flow<SttEvent>

    /** Asks for a graceful stop; a final result may still arrive. */
    fun stop()

    /** Frees the recognizer/native model. Safe to call more than once. */
    fun release()
}

/** Engines the selector may pick. AUTO is the only value used by release builds. */
enum class SttEngineKind { AUTO, WHISPER, SPEECH_RECOGNIZER }

/** What the device currently supports, used by the pure selector. */
data class SttCapabilities(
    /**
     * A supported ggml model file is present with the expected size. The SHA-256 check still runs
     * before the model is loaded, so a corrupt file ends as a recognition error, not a result.
     */
    val whisperModelReady: Boolean,
    val speechRecognizerAvailable: Boolean
)

/** Outcome of the single selection point. */
sealed interface SttSelection {
    data object Whisper : SttSelection
    data object SpeechRecognizer : SttSelection
    data object Unavailable : SttSelection
}

/**
 * The one place that decides which engine to use (docs/DECISIONS.md):
 * whisper.cpp when its model is valid, else the on-device SpeechRecognizer, else unavailable.
 * Release builds always pass [SttEngineKind.AUTO]; the debug override only forces a branch here
 * and can never enable network recognition or skip model validation.
 *
 * [whisperFailed] means a Whisper attempt already failed in this process (native error, corrupt
 * model, out of memory): AUTO then moves to the next option instead of retrying Whisper.
 */
fun selectSttEngine(
    kind: SttEngineKind,
    capabilities: SttCapabilities,
    whisperFailed: Boolean = false
): SttSelection = when {
    kind == SttEngineKind.SPEECH_RECOGNIZER ->
        if (capabilities.speechRecognizerAvailable) {
            SttSelection.SpeechRecognizer
        } else {
            SttSelection.Unavailable
        }

    whisperFailed && kind == SttEngineKind.AUTO ->
        fallbackSelectionAfterWhisperFailure(capabilities.speechRecognizerAvailable)

    // A forced debug run shows the failure instead of silently switching engines.
    whisperFailed -> SttSelection.Unavailable

    kind == SttEngineKind.WHISPER ->
        if (capabilities.whisperModelReady) SttSelection.Whisper else SttSelection.Unavailable

    capabilities.whisperModelReady -> SttSelection.Whisper
    capabilities.speechRecognizerAvailable -> SttSelection.SpeechRecognizer
    else -> SttSelection.Unavailable
}

/** BCP-47 tag for the on-device recognizer (Indian English, not en-US). */
fun AppLanguage.sttLanguageTag(): String = when (this) {
    AppLanguage.MR -> "mr-IN"
    AppLanguage.HI -> "hi-IN"
    AppLanguage.EN -> "en-IN"
}
