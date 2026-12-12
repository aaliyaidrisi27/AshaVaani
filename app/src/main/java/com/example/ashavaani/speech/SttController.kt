package com.example.ashavaani.speech

import android.content.Context
import com.example.ashavaani.BuildConfig
import com.example.ashavaani.speech.whisper.WhisperProblem

/**
 * Single place that resolves which STT engine to use (docs/DECISIONS.md):
 * Whisper (model present, arm64, JNI loaded, enough RAM) -> stock SpeechRecognizer -> unavailable.
 * Release builds always evaluate AUTO; the debug override only forces one branch.
 *
 * A native load error, corrupt model or out-of-memory failure during an attempt sets
 * [whisperFailed], and AUTO then continues with the next engine instead of retrying Whisper.
 */
class SttController(
    context: Context,
    private val debugOverride: DebugSttOverride = DebugSttOverride(context)
) {

    private val appContext = context.applicationContext
    private val androidEngine: SttEngine = AndroidSttEngine(appContext)

    @Volatile
    private var whisperFailed = false

    /** Model choice (small, or base on low-RAM devices) lives in WhisperStt + WhisperModelPolicy. */
    private val whisperEngine = WhisperStt(
        context = appContext,
        onFatalFailure = { whisperFailed = true }
    )

    /** Release builds ignore the debug preference entirely. */
    fun selection(): SttSelection {
        val kind = if (BuildConfig.DEBUG) debugOverride.load() else SttEngineKind.AUTO
        return selectSttEngine(kind, capabilities(), whisperFailed)
    }

    /** Returns null when the selected engine is not available on this device. */
    fun engineFor(selection: SttSelection): SttEngine? = when (selection) {
        SttSelection.SpeechRecognizer -> androidEngine
        SttSelection.Whisper -> whisperEngine
        SttSelection.Unavailable -> null
    }

    /**
     * Model state for the Listening screen's "voice model missing/damaged" message.
     * Reads and hashes the model files, so call it from a background thread.
     */
    fun whisperModelProblem(): WhisperProblem? = whisperEngine.modelProblem()

    fun debugEngineKind(): SttEngineKind = debugOverride.load()

    fun setDebugEngineKind(kind: SttEngineKind) = debugOverride.save(kind)

    fun release() {
        androidEngine.release()
        whisperEngine.release()
    }

    private fun capabilities(): SttCapabilities = SttCapabilities(
        whisperModelReady = !whisperFailed && whisperEngine.isAvailable(),
        speechRecognizerAvailable = androidEngine.isAvailable()
    )
}
