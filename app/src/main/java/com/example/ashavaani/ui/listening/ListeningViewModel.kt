package com.example.ashavaani.ui.listening

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ashavaani.BuildConfig
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.speech.SttController
import com.example.ashavaani.speech.SttEngine
import com.example.ashavaani.speech.SttEvent
import com.example.ashavaani.speech.SttSelection
import com.example.ashavaani.speech.isTranscriptTooShort
import com.example.ashavaani.speech.whisper.WhisperProblem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class ListeningPhase { LISTENING, TRANSCRIBING, FINAL, NO_SPEECH, UNAVAILABLE, ERROR }

data class ListeningUiState(
    val language: AppLanguage = AppLanguage.MR,
    val phase: ListeningPhase = ListeningPhase.LISTENING,
    val transcript: String = "",
    /** Engine name shown only in debug builds. */
    val engineName: String? = null,
    /** True when the engine exists but lacks this language (offer Hindi / typing). */
    val languageUnavailable: Boolean = false,
    /** Set when the Whisper model is missing or damaged (shown on the unavailable card). */
    val modelProblem: WhisperProblem? = null
)

/** Owns one recognition attempt. The engine is chosen by [SttController], never by the UI. */
class ListeningViewModel(
    private val controller: SttController,
    private val showEngineName: Boolean = BuildConfig.DEBUG
) : ViewModel() {

    private val _state = MutableStateFlow(ListeningUiState())
    val state: StateFlow<ListeningUiState> = _state.asStateFlow()

    private var engine: SttEngine? = null
    private var job: Job? = null

    /** Starts (or restarts) recognition in [language]. */
    fun start(language: AppLanguage) {
        cancel()
        val selection = controller.selection()
        val selected = controller.engineFor(selection)
        _state.value = ListeningUiState(
            language = language,
            phase = if (selected == null) ListeningPhase.UNAVAILABLE else ListeningPhase.LISTENING,
            engineName = if (showEngineName) selection.debugName() else null
        )
        refreshModelProblem()
        if (selected == null) return

        engine = selected
        job = viewModelScope.launch {
            selected.listen(language).collect { event ->
                when (event) {
                    is SttEvent.Partial -> _state.update {
                        it.copy(transcript = event.text, phase = ListeningPhase.LISTENING)
                    }
                    is SttEvent.Final -> {
                        // Too short to confirm: send the user to "Didn't catch that" instead.
                        if (isTranscriptTooShort(event.text)) {
                            _state.update { it.copy(phase = ListeningPhase.NO_SPEECH) }
                        } else {
                            _state.update {
                                it.copy(transcript = event.text, phase = ListeningPhase.FINAL)
                            }
                        }
                    }
                    SttEvent.Processing -> _state.update {
                        it.copy(phase = ListeningPhase.TRANSCRIBING)
                    }
                    SttEvent.NoSpeech -> _state.update { it.copy(phase = ListeningPhase.NO_SPEECH) }
                    SttEvent.LanguageUnavailable -> _state.update {
                        it.copy(phase = ListeningPhase.UNAVAILABLE, languageUnavailable = true)
                    }
                    SttEvent.PermissionDenied,
                    SttEvent.EngineUnavailable -> _state.update {
                        it.copy(phase = ListeningPhase.UNAVAILABLE)
                    }
                    SttEvent.Error -> _state.update { it.copy(phase = ListeningPhase.ERROR) }
                }
            }
        }
    }

    /** Reads/hashes the model off the main thread and shows a missing/invalid message if needed. */
    private fun refreshModelProblem() {
        viewModelScope.launch {
            val problem = withContext(Dispatchers.IO) { controller.whisperModelProblem() }
            _state.update { it.copy(modelProblem = problem) }
        }
    }

    fun stop() {
        engine?.stop()
    }

    /** Leaving the screen (back or navigation): stop recognition and drop the microphone. */
    fun cancel() {
        job?.cancel()
        job = null
        engine?.stop()
        engine?.release()
        engine = null
    }

    override fun onCleared() {
        cancel()
        super.onCleared()
    }
}

private fun SttSelection.debugName(): String = when (this) {
    SttSelection.Whisper -> "Whisper"
    SttSelection.SpeechRecognizer -> "SpeechRecognizer"
    SttSelection.Unavailable -> "Unavailable"
}
