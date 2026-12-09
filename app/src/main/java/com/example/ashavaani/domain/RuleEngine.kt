package com.example.ashavaani.domain

/**
 * Pure rule engine. Applies only the bundled rules JSON:
 * sign levels, combination rules and the explicit "no danger signs" path.
 *
 * Safety contract:
 * - nothing recognised -> [TriageResult.Retry] (never GREEN);
 * - GREEN only when the caller explicitly reports no symptoms;
 * - the highest level among matched signs wins; a combination rule can escalate.
 */
class RuleEngine(private val rules: RulesConfig) {

    fun evaluate(extracted: ExtractedCase): TriageResult {
        val ids = extracted.signs.toSet()
        val matched = rules.signs.filter { it.id in ids }
        val combinationMatches = rules.combinationRules.filter { rule ->
            rule.ifAll.all { it in ids }
        }

        if (matched.isEmpty() && combinationMatches.isEmpty()) {
            return if (extracted.explicitNoSymptoms) {
                TriageResult.Risk(
                    level = RiskLevel.GREEN,
                    matchedSigns = emptyList(),
                    actionKey = null
                )
            } else {
                TriageResult.Retry
            }
        }

        val level = (matched.map { it.level } + combinationMatches.map { it.level })
            .maxBy { severity(it) }

        // Combination rules carry their own action; otherwise use the winning sign's action.
        val actionKey = combinationMatches.firstOrNull { it.level == level }?.actionKey
            ?: matched.filter { it.level == level }.firstNotNullOfOrNull { it.actionKey }

        return TriageResult.Risk(level = level, matchedSigns = matched, actionKey = actionKey)
    }

    private fun severity(level: RiskLevel): Int = when (level) {
        RiskLevel.RED -> 2
        RiskLevel.YELLOW -> 1
        RiskLevel.GREEN -> 0
    }
}
