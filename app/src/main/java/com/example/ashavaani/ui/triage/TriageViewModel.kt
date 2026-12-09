package com.example.ashavaani.ui.triage

import androidx.lifecycle.ViewModel
import com.example.ashavaani.data.CaseRepository
import com.example.ashavaani.data.SettingsRepository
import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.domain.ExtractedCase
import com.example.ashavaani.domain.RuleEngine
import com.example.ashavaani.domain.SavedCase
import com.example.ashavaani.domain.SignChecklist
import com.example.ashavaani.domain.SymptomExtractor
import com.example.ashavaani.domain.TriageResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext

/**
 * Holds the transcript and the current triage result.
 * Risk level comes only from [RuleEngine]; this class never decides it.
 */
data class TriageUiState(
    /** Language used for keyword extraction of the current transcript. */
    val language: AppLanguage,
    val transcript: String = "",
    val result: TriageResult? = null
)

class TriageViewModel(
    private val extractor: SymptomExtractor,
    private val ruleEngine: RuleEngine,
    private val caseRepository: CaseRepository,
    settingsRepository: SettingsRepository,
    private val clock: () -> Long = System::currentTimeMillis
) : ViewModel() {

    private val _state = MutableStateFlow(
        TriageUiState(language = settingsRepository.load().language)
    )
    val state: StateFlow<TriageUiState> = _state.asStateFlow()

    /** Starts a fresh transcript in [language] (also used as extraction language). */
    fun start(language: AppLanguage) {
        _state.value = TriageUiState(language = language)
    }

    /** Resets state for the checklist path; the app language is the case language. */
    fun startChecklist(language: AppLanguage) {
        _state.value = TriageUiState(language = language)
    }

    /**
     * Checklist "Check": selected sign ids go straight to the RuleEngine.
     * Returns null when the selection is empty (not submittable).
     */
    fun evaluateChecklist(signIds: List<String>): TriageResult.Risk? {
        val result = SignChecklist.evaluate(ruleEngine, signIds) ?: return null
        _state.update { it.copy(result = result) }
        return result
    }

    fun updateTranscript(text: String) {
        _state.update { it.copy(transcript = text) }
    }

    /** Runs extraction + rules off the main thread; returns the result to navigate on. */
    suspend fun analyze(): TriageResult = withContext(Dispatchers.Default) {
        val current = _state.value
        val extracted = extractor.extract(current.transcript, current.language.code)
        val result = ruleEngine.evaluate(extracted)
        _state.update { it.copy(result = result) }
        result
    }

    /** Explicit "No danger signs" button: the only way to reach GREEN. */
    fun chooseNoDanger(): TriageResult.Risk {
        val result = ruleEngine.evaluate(
            ExtractedCase(signs = emptyList(), explicitNoSymptoms = true)
        ) as TriageResult.Risk
        _state.update { it.copy(result = result) }
        return result
    }

    /** Saves the current risk card. Retry prompts are never saved. */
    suspend fun save(): Boolean {
        val current = _state.value
        val result = current.result as? TriageResult.Risk ?: return false
        caseRepository.save(
            SavedCase(
                createdAt = clock(),
                language = current.language.code,
                transcript = current.transcript,
                signIds = result.matchedSigns.map { it.id },
                riskLevel = result.level,
                actionKey = result.actionKey
            )
        )
        return true
    }
}
