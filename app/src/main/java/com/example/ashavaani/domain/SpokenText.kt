package com.example.ashavaani.domain

/**
 * Text read aloud on a result screen.
 *
 * Every word comes from [resolve], which maps an existing strings.xml key of the selected
 * language to its value. No clinical wording is invented here: risk level and action still
 * come from the rules engine.
 */
object SpokenText {

    const val RISK_RED = "risk_red"
    const val RISK_YELLOW = "risk_yellow"
    const val RISK_GREEN = "risk_green"
    const val REFER_TODAY = "refer_today_action"
    const val VISIT_PHC_SOON = "visit_phc_soon_action"
    const val REFER_IF_WORRIED = "refer_if_worried"

    fun signKey(signId: String): String = "sign_$signId"

    /**
     * RED/YELLOW: "<risk word>. <action line>. <comma-separated sign names>"
     * GREEN: "<risk word>. <refer if worried>"
     * Missing strings are skipped, so a result still reads without a voice.
     */
    fun build(result: TriageResult.Risk, resolve: (String) -> String?): String {
        val riskWord = resolve(riskKey(result.level))?.trim().orEmpty()
        if (riskWord.isEmpty()) return ""

        val parts = mutableListOf(riskWord)
        if (result.level == RiskLevel.GREEN) {
            resolve(REFER_IF_WORRIED)?.trim()?.takeIf { it.isNotEmpty() }?.let { parts += it }
        } else {
            resolve(actionStringKey(result.actionKey, result.level))
                ?.trim()?.takeIf { it.isNotEmpty() }?.let { parts += it }
            val names = result.matchedSigns
                .mapNotNull { sign -> resolve(signKey(sign.id))?.trim() }
                .filter { it.isNotEmpty() }
            if (names.isNotEmpty()) parts += names.joinToString(", ")
        }
        return parts.joinToString(". ")
    }

    /** The rules JSON uses `refer_today`; strings.xml keys end in `_action`. */
    private fun actionStringKey(actionKey: String?, level: RiskLevel): String = when (actionKey) {
        "refer_today" -> REFER_TODAY
        "visit_phc_soon" -> VISIT_PHC_SOON
        "refer_if_worried" -> REFER_IF_WORRIED
        else -> defaultActionKey(level)
    }

    private fun riskKey(level: RiskLevel): String = when (level) {
        RiskLevel.RED -> RISK_RED
        RiskLevel.YELLOW -> RISK_YELLOW
        RiskLevel.GREEN -> RISK_GREEN
    }

    private fun defaultActionKey(level: RiskLevel): String = when (level) {
        RiskLevel.RED -> REFER_TODAY
        RiskLevel.YELLOW -> VISIT_PHC_SOON
        RiskLevel.GREEN -> REFER_IF_WORRIED
    }
}
