package com.example.ashavaani.domain

/**
 * Checklist path: selected sign ids go straight to [RuleEngine], with no text
 * extraction. An empty selection is not submittable, so it can never reach a
 * risk level (the UI keeps its Check button disabled).
 */
object SignChecklist {

    /** Null when nothing is selected; otherwise a case with those sign ids. */
    fun toCase(selectedIds: Collection<String>): ExtractedCase? =
        if (selectedIds.isEmpty()) null else ExtractedCase(signs = selectedIds.distinct())

    /** Evaluates a selection; null means "not submittable" (empty selection). */
    fun evaluate(ruleEngine: RuleEngine, selectedIds: Collection<String>): TriageResult.Risk? {
        val case = toCase(selectedIds) ?: return null
        return ruleEngine.evaluate(case) as? TriageResult.Risk
    }
}
