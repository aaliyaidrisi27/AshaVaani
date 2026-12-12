package com.example.ashavaani.speech

import android.content.Context
import com.example.ashavaani.BuildConfig
import com.example.ashavaani.speech.whisper.WhisperSttEngine

/**
 * Single place that resolves which STT engine to use (docs/DECISIONS.md).
 * Whisper is used only when a supported model file is present; the on-device SpeechRecognizer is
 * the fallback, and the UI only asks this controller.
 */
class SttController(
    context: Context,
    private val debugOverride: DebugSttOverride = DebugSttOverride(context)
) {

    private val appContext = context.applicationContext
    private val androidEngine: SttEngine = AndroidSttEngine(appContext)

    /** Model choice (small, or base on low-RAM devices) lives in the engine + policy file. */
    private val whisperEngine = WhisperSttEngine(appContext)

    /** Release builds ignore the debug preference entirely. */
    fun selection(): SttSelection {
        val kind = if (BuildConfig.DEBUG) debugOverride.load() else SttEngineKind.AUTO
        return selectSttEngine(kind, capabilities())
    }

    /** Returns null when the selected engine is not available on this device. */
    fun engineFor(selection: SttSelection): SttEngine? = when (selection) {
        SttSelection.SpeechRecognizer -> androidEngine
        SttSelection.Whisper -> whisperEngine
        SttSelection.Unavailable -> null
    }

    fun debugEngineKind(): SttEngineKind = debugOverride.load()

    fun setDebugEngineKind(kind: SttEngineKind) = debugOverride.save(kind)

    fun release() {
        androidEngine.release()
        whisperEngine.release()
    }

    private fun capabilities(): SttCapabilities = SttCapabilities(
        whisperModelReady = whisperEngine.isAvailable(),
        speechRecognizerAvailable = androidEngine.isAvailable()
    )
}

