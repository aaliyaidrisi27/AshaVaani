package com.example.ashavaani.ui.whisper

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ashavaani.speech.whisper.WavPcm
import com.example.ashavaani.speech.whisper.WhisperJni
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Debug-only state for the whisper.cpp smoke test (Stage 3b-1). */
data class WhisperDebugState(
    val jniLoaded: Boolean = WhisperJni.loaded,
    val modelPath: String = "",
    val modelPresent: Boolean = false,
    val modelSizeBytes: Long? = null,
    val wavDir: String = "",
    val wavFiles: List<String> = emptyList(),
    val selectedWav: String? = null,
    val language: String = "mr",
    val threads: Int = 4,
    val running: Boolean = false,
    val audioMs: Long? = null,
    val loadMs: Long? = null,
    val transcribeMs: Long? = null,
    val text: String? = null,
    val error: String? = null
)

/**
 * Loads ggml-base-q5_1.bin from the app-specific external files dir `models/`, transcribes a
 * WAV from `test/`, then frees the model immediately (one heavy model at a time).
 * Not used by the shipping STT path: `SttController` is untouched in Stage 3b-1.
 */
class WhisperDebugViewModel(
    context: Context,
    initialLanguage: String = "mr"
) : ViewModel() {

    private val appContext = context.applicationContext
    private val baseDir: File = appContext.getExternalFilesDir(null) ?: appContext.filesDir
    private val modelFile = File(File(baseDir, "models"), "ggml-base-q5_1.bin")
    private val wavDir = File(baseDir, "test")

    private val _state = MutableStateFlow(snapshot(initialLanguage))
    val state: StateFlow<WhisperDebugState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        _state.update { previous ->
            val files = wavFiles()
            snapshot(previous.language).copy(
                selectedWav = previous.selectedWav?.takeIf(files::contains) ?: files.firstOrNull(),
                threads = previous.threads
            )
        }
    }

    fun selectWav(name: String) = _state.update { it.copy(selectedWav = name, text = null, error = null) }

    fun setLanguage(code: String) {
        if (code == "mr" || code == "hi" || code == "en") {
            _state.update { it.copy(language = code) }
        }
    }

    fun setThreads(count: Int) = _state.update {
        it.copy(threads = count.coerceIn(MIN_THREADS, MAX_THREADS))
    }

    /** Load -> transcribe -> free. Never leaves a model loaded. */
    fun run() {
        val current = _state.value
        if (current.running) return
        val wavName = current.selectedWav
        val wav = wavName?.let { File(wavDir, it) }

        when {
            !WhisperJni.loaded -> {
                _state.update { it.copy(error = "libashavaani_whisper.so is not available on this ABI") }
                return
            }
            !modelFile.isFile -> {
                _state.update { it.copy(error = "Model missing: ${modelFile.absolutePath}") }
                return
            }
            wav == null || !wav.isFile -> {
                _state.update { it.copy(error = "Pick a WAV from ${wavDir.absolutePath} first") }
                return
            }
        }

        val language = current.language
        val threads = current.threads
        _state.update {
            it.copy(running = true, error = null, text = null, audioMs = null, loadMs = null, transcribeMs = null)
        }

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) {
                runCatching {
                    val pcm = WavPcm.decode(wav!!)
                    check(pcm.isNotEmpty()) { "WAV contains no samples" }

                    val loadStart = SystemClock.elapsedRealtime()
                    val handle = WhisperJni.loadModel(modelFile.absolutePath)
                    val loadMs = SystemClock.elapsedRealtime() - loadStart
                    check(handle != 0L) { "Model load failed (wrong/corrupt model?)" }

                    val transcribeStart = SystemClock.elapsedRealtime()
                    val text = try {
                        WhisperJni.transcribe(handle, pcm, language, threads)
                    } finally {
                        WhisperJni.freeModel(handle)
                    }
                    TranscriptionResult(
                        loadMs = loadMs,
                        transcribeMs = SystemClock.elapsedRealtime() - transcribeStart,
                        audioMs = pcm.size * 1000L / WavPcm.TARGET_SAMPLE_RATE,
                        text = text
                    )
                }
            }

            outcome.onSuccess { result ->
                _state.update {
                    it.copy(
                        running = false,
                        audioMs = result.audioMs,
                        loadMs = result.loadMs,
                        transcribeMs = result.transcribeMs,
                        text = result.text.ifBlank { "(empty transcription)" },
                        error = null
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        running = false,
                        error = throwable.message ?: throwable.javaClass.simpleName
                    )
                }
            }
        }
    }

    private fun snapshot(language: String): WhisperDebugState = WhisperDebugState(
        jniLoaded = WhisperJni.loaded,
        modelPath = modelFile.absolutePath,
        modelPresent = modelFile.isFile,
        modelSizeBytes = modelFile.takeIf { it.isFile }?.length(),
        wavDir = wavDir.absolutePath,
        wavFiles = wavFiles(),
        selectedWav = wavFiles().firstOrNull(),
        language = language,
        threads = 4
    )

    private fun wavFiles(): List<String> = wavDir.listFiles()
        ?.filter { it.isFile && it.extension.equals("wav", ignoreCase = true) }
        ?.map { it.name }
        ?.sorted()
        .orEmpty()

    private data class TranscriptionResult(
        val loadMs: Long,
        val transcribeMs: Long,
        val audioMs: Long,
        val text: String
    )

    companion object {
        const val MIN_THREADS = 1
        const val MAX_THREADS = 8
    }
}
