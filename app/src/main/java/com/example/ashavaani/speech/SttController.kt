package com.example.ashavaani.speech

import android.content.Context
import com.example.ashavaani.BuildConfig

/**
 * Single place that resolves which STT engine to use (docs/DECISIONS.md).
 * Stage 3b only has to provide a real whisper model check + engine here; the UI is untouched.
 */
class SttController(
    context: Context,
    private val debugOverride: DebugSttOverride = DebugSttOverride(context)
) {

    private val appContext = context.applicationContext
    private val androidEngine: SttEngine = AndroidSttEngine(appContext)

    /** Release builds ignore the debug preference entirely. */
    fun selection(): SttSelection {
        val kind = if (BuildConfig.DEBUG) debugOverride.load() else SttEngineKind.AUTO
        return selectSttEngine(kind, capabilities())
    }

    /** Returns null when the selected engine is not available (e.g. Whisper before Stage 3b). */
    fun engineFor(selection: SttSelection): SttEngine? = when (selection) {
        SttSelection.SpeechRecognizer -> androidEngine
        SttSelection.Whisper -> null
        SttSelection.Unavailable -> null
    }

    fun debugEngineKind(): SttEngineKind = debugOverride.load()

    fun setDebugEngineKind(kind: SttEngineKind) = debugOverride.save(kind)

    fun release() {
        androidEngine.release()
    }

    private fun capabilities(): SttCapabilities = SttCapabilities(
        whisperModelReady = WhisperStt.isModelAvailable(appContext),
        speechRecognizerAvailable = androidEngine.isAvailable()
    )
}

/**
 * Whisper is a later stage (PLAN.md Stage 3b). When it lands it replaces this stub with the real
 * model-path + size/checksum validation; the selector above already prefers it when ready.
 */
internal object WhisperStt {
    fun isModelAvailable(context: Context): Boolean = false
}
