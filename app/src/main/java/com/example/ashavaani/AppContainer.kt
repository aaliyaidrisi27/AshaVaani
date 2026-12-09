package com.example.ashavaani

import android.content.Context
import com.example.ashavaani.data.CaseRepository
import com.example.ashavaani.data.RulesRepository
import com.example.ashavaani.data.SettingsRepository
import com.example.ashavaani.data.db.AppDatabase
import com.example.ashavaani.domain.KeywordExtractor
import com.example.ashavaani.domain.RuleEngine
import com.example.ashavaani.domain.SymptomExtractor

/** Manual dependency graph (no DI framework needed at this size). */
class AppContainer(context: Context) {

    private val appContext = context.applicationContext
    private val rules = RulesRepository.fromAssets(appContext).rules

    val extractor: SymptomExtractor = KeywordExtractor(rules)
    val ruleEngine = RuleEngine(rules)
    val caseRepository = CaseRepository(AppDatabase.get(appContext).caseDao())
    val settingsRepository = SettingsRepository(appContext)
}
