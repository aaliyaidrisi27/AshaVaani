package com.example.ashavaani.domain

/** Risk level. There is deliberately no UNKNOWN/UNCLEAR level. */
enum class RiskLevel { RED, YELLOW, GREEN }

/** One danger/warning sign as declared in danger_signs.json. */
data class Symptom(
    val id: String,
    val level: RiskLevel,
    val actionKey: String?,
    val keywords: Map<String, List<String>>
)

/** A rule that escalates when all listed sign ids are present. */
data class CombinationRule(
    val ifAll: List<String>,
    val level: RiskLevel,
    val actionKey: String?
)

/** Parsed danger_signs.json. Levels/defaults are kept for completeness. */
data class RulesConfig(
    val signs: List<Symptom>,
    val combinationRules: List<CombinationRule>,
    val levels: List<RiskLevel>,
    val defaults: Map<String, String>
) {
    val signsById: Map<String, Symptom> = signs.associateBy { it.id }
}

/** Extractor output. Only sign ids that exist in the rules JSON are allowed. */
data class ExtractedCase(
    val signs: List<String>,
    val explicitNoSymptoms: Boolean = false,
    val lang: String? = null
)

/** Rule engine output: either a risk card or the "didn't catch that" retry prompt. */
sealed interface TriageResult {
    data class Risk(
        val level: RiskLevel,
        val matchedSigns: List<Symptom>,
        val actionKey: String?
    ) : TriageResult

    data object Retry : TriageResult
}
