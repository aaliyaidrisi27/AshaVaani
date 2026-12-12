package com.example.ashavaani.ui.whisper

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ashavaani.speech.AudioRecorder
import com.example.ashavaani.speech.RecordingResult
import com.example.ashavaani.speech.whisper.WavPcm
import com.example.ashavaani.speech.whisper.WhisperJni
import com.example.ashavaani.speech.whisper.WhisperModelKind
import com.example.ashavaani.speech.whisper.WhisperModelState
import com.example.ashavaani.speech.whisper.WhisperModelStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Debug-only state for the whisper.cpp screen (Stage 3b-2: model validation + recording). */
data class WhisperDebugState(
    val jniLoaded: Boolean = WhisperJni.loaded,
    val modelKind: WhisperModelKind = WhisperModelKind.BASE_Q5_1,
    val modelPath: String = "",
    val modelSizeBytes: Long? = null,
    val modelState: WhisperModelState = WhisperModelState.Missing,
    val checkingModel: Boolean = false,
    val wavDir: String = "",
    val wavFiles: List<String> = emptyList(),
    val selectedWav: String? = null,
    val language: String = "mr",
    val threads: Int = 4,
    val recording: Boolean = false,
    val running: Boolean = false,
    val source: String? = null,
    val recordMs: Long? = null,
    val audioMs: Long? = null,
    val loadMs: Long? = null,
    val transcribeMs: Long? = null,
    val totalMs: Long? = null,
    val text: String? = null,
    val error: String? = null
)

/**
 * Debug-only driver for the whisper.cpp bridge. Validates a sideloaded model (size + SHA-256)
 * before every load, records 16 kHz mono audio or uses a WAV from `test/`, transcribes with the
 * selected language and threads, then frees the model (one heavy model at a time).
 *
 * Not used by the shipping STT path: `SttController` is untouched in Stage 3b-2.
 */
class WhisperDebugViewModel(
    context: Context,
    initialLanguage: String = "mr"
) : ViewModel() {

    private val appContext = context.applicationContext
    private val baseDir: File = appContext.getExternalFilesDir(null) ?: appContext.filesDir
    private val modelStore = WhisperModelStore(File(baseDir, "models"))
    private val recorder = AudioRecorder(appContext)
    private val wavDir = File(baseDir, "test")

    private val _state = MutableStateFlow(
        WhisperDebugState(
            modelKind = WhisperModelKind.BASE_Q5_1,
            modelPath = modelStore.fileFor(WhisperModelKind.BASE_Q5_1).absolutePath,
            wavDir = wavDir.absolutePath,
            language = initialLanguage
        )
    )
    val state: StateFlow<WhisperDebugState> = _state.asStateFlow()

    init {
        refresh()
    }

    /** Re-reads the model file and the WAV list; re-validates the selected model. */
    fun refresh() {
        val kind = _state.value.modelKind
        val modelFile = modelStore.fileFor(kind)
        val files = wavFiles()
        _state.update {
            it.copy(
                modelPath = modelFile.absolutePath,
                modelSizeBytes = modelFile.takeIf(File::isFile)?.length(),
                checkingModel = true,
                wavDir = wavDir.absolutePath,
                wavFiles = files,
                selectedWav = it.selectedWav?.takeIf(files::contains) ?: files.firstOrNull()
            )
        }
        validateModel(kind)
    }

    fun selectModel(kind: WhisperModelKind) {
        if (kind == _state.value.modelKind) return
        val modelFile = modelStore.fileFor(kind)
        _state.update {
            it.copy(
                modelKind = kind,
                modelPath = modelFile.absolutePath,
                modelSizeBytes = modelFile.takeIf(File::isFile)?.length(),
                modelState = WhisperModelState.Missing,
                checkingModel = true,
                text = null,
                error = null,
                totalMs = null
            )
        }
        validateModel(kind)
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

    /** Starts a 16 kHz mono recording (max 30 s) and transcribes it on stop. */
    fun startRecording() {
        val current = _state.value
        if (current.recording || current.running) return

        if (!WhisperJni.loaded) {
            _state.update { it.copy(error = "libashavaani_whisper.so is not available on this ABI") }
            return
        }
        val problem = modelProblem(current.modelKind, current.modelState)
        if (problem != null) {
            _state.update { it.copy(error = problem) }
            return
        }
        if (!recorder.hasPermission()) {
            _state.update { it.copy(error = PERMISSION_ERROR) }
            return
        }

        _state.update {
            it.copy(
                recording = true,
                error = null,
                text = null,
                source = "Microphone",
                recordMs = null,
                audioMs = null,
                loadMs = null,
                transcribeMs = null,
                totalMs = null
            )
        }
        val startedAt = SystemClock.elapsedRealtime()
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { recorder.record() }
            _state.update { it.copy(recording = false) }
            when (result) {
                is RecordingResult.Success -> {
                    _state.update { it.copy(recordMs = result.durationMs) }
                    transcribe(result.pcm, result.durationMs, startedAt)
                }

                RecordingResult.NoSpeech -> _state.update {
                    it.copy(source = null, error = "No speech detected in the recording (silence gate)")
                }

                RecordingResult.PermissionRequired -> _state.update {
                    it.copy(source = null, error = PERMISSION_ERROR)
                }

                is RecordingResult.Failure -> _state.update {
                    it.copy(source = null, error = "Recording failed: ${result.message}")
                }
            }
        }
    }

    /** Stops an in-flight recording at the next audio buffer; the ViewModel then transcribes. */
    fun stopRecording() {
        recorder.stop()
    }

    /** WAV path: decode -> load -> transcribe -> free. Never leaves a model loaded. */
    fun run() {
        val current = _state.value
        if (current.running || current.recording) return
        val wavName = current.selectedWav
        val wav = wavName?.let { File(wavDir, it) }
        val problem = modelProblem(current.modelKind, current.modelState)

        when {
            !WhisperJni.loaded -> {
                _state.update { it.copy(error = "libashavaani_whisper.so is not available on this ABI") }
                return
            }

            problem != null -> {
                _state.update { it.copy(error = problem) }
                return
            }

            wav == null || !wav.isFile -> {
                _state.update { it.copy(error = "Pick a WAV from ${wavDir.absolutePath} first") }
                return
            }
        }

        _state.update {
            it.copy(
                error = null,
                text = null,
                source = "WAV: $wavName",
                recordMs = null,
                audioMs = null,
                loadMs = null,
                transcribeMs = null,
                totalMs = null
            )
        }
        viewModelScope.launch {
            val startedAt = SystemClock.elapsedRealtime()
            val decoded = withContext(Dispatchers.Default) {
                runCatching {
                    val pcm = WavPcm.decode(wav!!)
                    check(pcm.isNotEmpty()) { "WAV contains no samples" }
                    pcm
                }
            }
            decoded.onSuccess { pcm ->
                transcribe(pcm, pcm.size * 1000L / WavPcm.TARGET_SAMPLE_RATE, startedAt)
            }.onFailure { throwable ->
                _state.update {
                    it.copy(running = false, error = throwable.message ?: throwable.javaClass.simpleName)
                }
            }
        }
    }

    override fun onCleared() {
        recorder.stop()
        super.onCleared()
    }

    private fun validateModel(kind: WhisperModelKind) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { modelStore.state(kind) }
            _state.update { current ->
                if (current.modelKind != kind) {
                    current
                } else {
                    current.copy(
                        checkingModel = false,
                        modelState = result,
                        modelSizeBytes = modelStore.fileFor(kind).takeIf(File::isFile)?.length()
                    )
                }
            }
        }
    }

    /** Load -> transcribe -> free in one background pass. [startedAt] anchors total elapsed. */
    private fun transcribe(pcm: FloatArray, audioMs: Long, startedAt: Long) {
        val current = _state.value
        val language = current.language
        val threads = current.threads
        val modelPath = modelStore.fileFor(current.modelKind).absolutePath

        _state.update {
            it.copy(
                running = true,
                error = null,
                text = null,
                audioMs = audioMs,
                loadMs = null,
                transcribeMs = null,
                totalMs = null
            )
        }

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.Default) {
                runCatching {
                    val loadStart = SystemClock.elapsedRealtime()
                    val handle = WhisperJni.loadModel(modelPath)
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
                        text = text
                    )
                }
            }

            val totalMs = SystemClock.elapsedRealtime() - startedAt
            outcome.onSuccess { result ->
                _state.update {
                    it.copy(
                        running = false,
                        loadMs = result.loadMs,
                        transcribeMs = result.transcribeMs,
                        totalMs = totalMs,
                        text = result.text.ifBlank { "(empty transcription)" },
                        error = null
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        running = false,
                        totalMs = totalMs,
                        error = throwable.message ?: throwable.javaClass.simpleName
                    )
                }
            }
        }
    }

    private fun modelProblem(kind: WhisperModelKind, state: WhisperModelState): String? = when (state) {
        WhisperModelState.Missing -> "Model missing: ${modelStore.fileFor(kind).absolutePath}"
        is WhisperModelState.Invalid -> "Model invalid: ${state.reason}"
        is WhisperModelState.Ready -> null
    }

    private fun wavFiles(): List<String> = wavDir.listFiles()
        ?.filter { it.isFile && it.extension.equals("wav", ignoreCase = true) }
        ?.map { it.name }
        ?.sorted()
        .orEmpty()

    private data class TranscriptionResult(
        val loadMs: Long,
        val transcribeMs: Long,
        val text: String
    )

    companion object {
        const val MIN_THREADS = 1
        const val MAX_THREADS = 8
        private const val PERMISSION_ERROR =
            "Microphone permission not granted. Allow RECORD_AUDIO, then record again."
    }
}
