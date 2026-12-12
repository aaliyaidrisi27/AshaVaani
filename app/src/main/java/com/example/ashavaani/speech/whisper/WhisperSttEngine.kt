package com.example.ashavaani.speech.whisper

import android.content.Context
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.speech.AudioRecorder
import com.example.ashavaani.speech.RecordingResult
import com.example.ashavaani.speech.SttEngine
import com.example.ashavaani.speech.SttEvent
import com.example.ashavaani.speech.deviceIsLowRam
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Offline Whisper engine (PLAN.md Stage 3b): record 16 kHz mono in memory, validate the chosen
 * ggml model, transcribe with a forced language + Devanagari prompt, free the model.
 *
 * Default model is ggml-small with ggml-base on low-RAM devices ([defaultWhisperModel]); if that
 * file is not usable the other supported model is tried. One model is loaded at a time and always
 * freed in `finally`, including on cancellation.
 */
class WhisperSttEngine(
    context: Context,
    private val lowRam: Boolean = deviceIsLowRam(context),
    private val threads: Int = DEFAULT_THREADS,
    private val store: WhisperModelStore = WhisperModelStore(
        File(context.getExternalFilesDir(null) ?: context.filesDir, MODELS_DIR)
    )
) : SttEngine {

    private val appContext = context.applicationContext

    /** Recorder for the attempt in flight; null when idle. */
    @Volatile
    private var activeRecorder: AudioRecorder? = null

    /** Model that the next recognition would run: device default first, then the other model. */
    fun selectedModel(): WhisperModelKind? = pickWhisperModel(lowRam) { store.hasExpectedSize(it) }

    override fun isAvailable(): Boolean = WhisperJni.loaded && selectedModel() != null

    override fun listen(language: AppLanguage): Flow<SttEvent> = flow {
        val model = selectedModel()
        val recorder = AudioRecorder(appContext)
        when {
            !WhisperJni.loaded || model == null -> emit(SttEvent.EngineUnavailable)
            !recorder.hasPermission() -> emit(SttEvent.PermissionDenied)
            else -> try {
                // One recorder per attempt: a cancelled attempt can never clear the next one.
                activeRecorder = recorder
                val recorded = withContext(Dispatchers.IO) { recorder.record() }
                when (recorded) {
                    is RecordingResult.Success -> {
                        emit(SttEvent.Processing)
                        emit(transcribe(model, recorded.pcm, language))
                    }

                    RecordingResult.NoSpeech -> emit(SttEvent.NoSpeech)
                    RecordingResult.PermissionRequired -> emit(SttEvent.PermissionDenied)
                    is RecordingResult.Failure -> emit(SttEvent.Error)
                }
            } finally {
                if (activeRecorder === recorder) activeRecorder = null
            }
        }
    }

    override fun stop() {
        activeRecorder?.stop()
    }

    /**
     * Nothing is kept loaded between attempts (the model is freed in `finally`), so this only ends
     * an active recording. The engine stays usable for the next attempt.
     */
    override fun release() {
        activeRecorder?.stop()
    }

    /** Strict validation, load, transcribe, free. Runs off the main thread. */
    private suspend fun transcribe(
        model: WhisperModelKind,
        pcm: FloatArray,
        language: AppLanguage
    ): SttEvent = withContext(Dispatchers.Default) {
        if (store.state(model) !is WhisperModelState.Ready) return@withContext SttEvent.Error

        var handle = 0L
        try {
            handle = WhisperJni.loadModel(store.fileFor(model).absolutePath)
            if (handle == 0L) return@withContext SttEvent.Error
            transcriptionEvent(
                WhisperJni.transcribeWithPrompt(
                    handle = handle,
                    pcm = pcm,
                    language = language.whisperLanguageCode(),
                    threads = threads,
                    prompt = devanagariPrompt(language)
                )
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            SttEvent.Error
        } finally {
            if (handle != 0L) runCatching { WhisperJni.freeModel(handle) }
        }
    }

    private companion object {
        const val MODELS_DIR = "models"
        const val DEFAULT_THREADS = 4
    }
}
