package com.example.ashavaani.speech

import android.content.Context
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.speech.whisper.WhisperJni
import com.example.ashavaani.speech.whisper.WhisperModelKind
import com.example.ashavaani.speech.whisper.WhisperModelState
import com.example.ashavaani.speech.whisper.WhisperModelStore
import com.example.ashavaani.speech.whisper.WhisperProblem
import com.example.ashavaani.speech.whisper.isLowRamDevice
import com.example.ashavaani.speech.whisper.pickWhisperModel
import com.example.ashavaani.speech.whisper.transcriptionEvent
import com.example.ashavaani.speech.whisper.whisperIsSelectable
import com.example.ashavaani.speech.whisper.whisperLanguageCode
import com.example.ashavaani.speech.whisper.whisperProblem
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext

/**
 * Offline whisper.cpp engine (PLAN.md Stage 3b).
 *
 * One attempt = record 16 kHz mono in memory (max 30 s, [AudioRecorder]) -> transcribe ->
 * free. The model starts loading while the user is still speaking, is validated with
 * [WhisperModelStore] (size + SHA-256) before use, and is always freed in the flow's `finally`,
 * so Back/cancel frees it too. Language is forced from the app language; no auto-detect, no
 * prompt. All work runs off the main thread.
 *
 * On a native load error, a corrupt model or an out-of-memory failure the attempt ends as
 * [SttEvent.Error] and [onFatalFailure] is called, so the controller stops offering Whisper and
 * falls back to the next engine. This class never throws to the caller.
 */
class WhisperStt(
    context: Context,
    private val ramBytes: Long = totalRamBytes(context),
    private val threads: Int = DEFAULT_THREADS,
    private val store: WhisperModelStore = WhisperModelStore(modelDirectory(context)),
    private val arm64: Boolean = isArm64Device(),
    private val onFatalFailure: () -> Unit = {}
) : SttEngine {

    private val appContext = context.applicationContext

    /** Recorder of the attempt in flight; null when idle. */
    @Volatile
    private var activeRecorder: AudioRecorder? = null

    /** Usable model for this device: small, base on low RAM, or the other one as fallback. */
    fun modelForDevice(): WhisperModelKind? =
        pickWhisperModel(isLowRamDevice(ramBytes)) { store.hasExpectedSize(it) }

    override fun isAvailable(): Boolean = whisperIsSelectable(
        modelFileComplete = modelForDevice() != null,
        jniLoaded = WhisperJni.loaded,
        arm64 = arm64,
        totalMemBytes = ramBytes
    )

    /**
     * Model state for the Listening screen. Reads and hashes the model files, so call it off the
     * main thread. Null means no model problem (a usable model exists or Whisper cannot run here).
     */
    fun modelProblem(): WhisperProblem? {
        if (!WhisperJni.loaded || !arm64) return null
        val states = WhisperModelKind.entries.map { store.state(it) }
        if (states.any { it is WhisperModelState.Ready }) return null
        val problem = states.firstNotNullOfOrNull { whisperProblem(it) }
        return problem ?: WhisperProblem.MISSING
    }

    override fun listen(language: AppLanguage): Flow<SttEvent> = flow {
        val model = modelForDevice()
        val recorder = AudioRecorder(appContext)
        when {
            model == null || !isAvailable() -> emit(SttEvent.EngineUnavailable)
            !recorder.hasPermission() -> emit(SttEvent.PermissionDenied)
            else -> {
                // One slot per attempt: it owns the native handle and frees it exactly once.
                val slot = ModelSlot()
                try {
                    coroutineScope {
                        // Preload while the user is speaking; awaiting it later costs little.
                        val preload = async(Dispatchers.Default) { loadModel(model, slot) }
                        activeRecorder = recorder
                        val recorded = try {
                            withContext(Dispatchers.IO) { recorder.record() }
                        } finally {
                            if (activeRecorder === recorder) activeRecorder = null
                        }
                        when (recorded) {
                            is RecordingResult.Success -> {
                                emit(SttEvent.Processing)
                                val handle = awaitHandle(preload)
                                if (handle == 0L) {
                                    onFatalFailure()
                                    emit(SttEvent.Error)
                                } else {
                                    emit(transcribe(handle, recorded.pcm, language))
                                }
                            }

                            RecordingResult.NoSpeech -> emit(SttEvent.NoSpeech)
                            RecordingResult.PermissionRequired -> emit(SttEvent.PermissionDenied)
                            is RecordingResult.Failure -> emit(SttEvent.Error)
                        }
                    }
                } finally {
                    slot.release()
                }
            }
        }
    }

    /** Ends the recording; the model stays owned by the attempt and is freed when it ends. */
    override fun stop() {
        activeRecorder?.stop()
    }

    /** Cancelling the collector frees the model; this only ends an in-flight recording. */
    override fun release() {
        activeRecorder?.stop()
    }

    private suspend fun awaitHandle(preload: Deferred<Long>): Long = try {
        preload.await()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Throwable) {
        0L
    }

    /** Validate (off main) + load. Cancellation during the native load frees the handle. */
    private suspend fun loadModel(kind: WhisperModelKind, slot: ModelSlot): Long =
        withContext(Dispatchers.Default) {
            if (store.state(kind) !is WhisperModelState.Ready) return@withContext 0L
            val handle = runCatching {
                WhisperJni.loadModel(store.fileFor(kind).absolutePath)
            }.getOrElse { 0L }
            if (handle == 0L) return@withContext 0L

            slot.store(handle)
            try {
                this.ensureActive()
            } catch (cancelled: CancellationException) {
                slot.release()
                throw cancelled
            }
            handle
        }

    /** Native inference off the main thread. Any failure is an Error, never a crash or a risk. */
    private suspend fun transcribe(
        handle: Long,
        pcm: FloatArray,
        language: AppLanguage
    ): SttEvent = withContext(Dispatchers.Default) {
        try {
            transcriptionEvent(
                WhisperJni.transcribe(
                    handle = handle,
                    pcm = pcm,
                    language = language.whisperLanguageCode(),
                    threads = threads
                )
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            onFatalFailure()
            SttEvent.Error
        }
    }

    /** Owns one native model handle so it is freed exactly once (use, cancel, back). */
    private class ModelSlot {
        private val lock = Any()
        private var handle = 0L

        fun store(value: Long) {
            synchronized(lock) { handle = value }
        }

        fun release() {
            val value = synchronized(lock) {
                val current = handle
                handle = 0L
                current
            }
            if (value != 0L) runCatching { WhisperJni.freeModel(value) }
        }
    }

    private companion object {
        const val MODELS_DIR = "models"
        const val DEFAULT_THREADS = 4

        fun modelDirectory(context: Context): File = File(
            context.getExternalFilesDir(null) ?: context.filesDir,
            MODELS_DIR
        )
    }
}
