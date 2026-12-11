package com.example.ashavaani

import android.content.Context
import com.example.ashavaani.data.CaseRepository
import com.example.ashavaani.data.RomanKeywordsRepository
import com.example.ashavaani.data.RulesRepository
import com.example.ashavaani.data.SettingsRepository
import com.example.ashavaani.data.db.AppDatabase
import com.example.ashavaani.domain.KeywordExtractor
import com.example.ashavaani.domain.RuleEngine
import com.example.ashavaani.domain.Symptom
import com.example.ashavaani.domain.SymptomExtractor
import com.example.ashavaani.speech.SttController
import com.example.ashavaani.speech.TtsSpeaker

/** Manual dependency graph (no DI framework needed at this size). */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val rules = RulesRepository.fromAssets(appContext).rules
    private val romanKeywords = RomanKeywordsRepository.fromAssets(appContext).keywords

    val extractor: SymptomExtractor = KeywordExtractor(rules, romanKeywords)
    val ruleEngine = RuleEngine(rules)
    val signs: List<Symptom> = rules.signs
    val caseRepository = CaseRepository(AppDatabase.get(appContext).caseDao())
    val settingsRepository = SettingsRepository(appContext)

    /** One system TTS engine for the whole app. */
    val ttsSpeaker = TtsSpeaker(appContext)

    /** Speech-to-text selection lives here; the UI only asks for the result. */
    val sttController = SttController(appContext)

    fun shutdown() {
        ttsSpeaker.shutdown()
        sttController.release()
    }
}
