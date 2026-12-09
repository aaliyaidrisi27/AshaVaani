package com.example.ashavaani.domain

import com.example.ashavaani.data.parseRules
import com.example.ashavaani.rulesJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RuleEngineTest {

    private val rules = parseRules(rulesJson())
    private val engine = RuleEngine(rules)

    @Test
    fun nothingRecognizedRetries() {
        assertEquals(TriageResult.Retry, engine.evaluate(ExtractedCase(emptyList())))
    }

    @Test
    fun explicitNoSymptomsIsGreen() {
        val result = engine.evaluate(ExtractedCase(emptyList(), explicitNoSymptoms = true))
        assertTrue(result is TriageResult.Risk)
        result as TriageResult.Risk
        assertEquals(RiskLevel.GREEN, result.level)
        assertTrue(result.matchedSigns.isEmpty())
    }

    @Test
    fun explicitNoSymptomsDoesNotOverrideMatchedSigns() {
        val result = engine.evaluate(ExtractedCase(listOf("fever"), explicitNoSymptoms = true))
        assertEquals(RiskLevel.YELLOW, (result as TriageResult.Risk).level)
    }

    @Test
    fun yellowSignIsYellow() {
        val result = engine.evaluate(ExtractedCase(listOf("fever")))
        result as TriageResult.Risk
        assertEquals(RiskLevel.YELLOW, result.level)
        assertEquals("visit_phc_soon", result.actionKey)
    }

    @Test
    fun redOutranksYellow() {
        val result = engine.evaluate(ExtractedCase(listOf("fever", "heavy_bleeding")))
        result as TriageResult.Risk
        assertEquals(RiskLevel.RED, result.level)
        assertEquals("refer_today", result.actionKey)
    }

    @Test
    fun combinationRuleEscalatesTwoYellowSignsToRed() {
        val result = engine.evaluate(ExtractedCase(listOf("headache_mild", "swelling")))
        result as TriageResult.Risk
        assertEquals(RiskLevel.RED, result.level)
        assertEquals("refer_today", result.actionKey)
    }

    @Test
    fun combinationNeedsAllSigns() {
        val result = engine.evaluate(ExtractedCase(listOf("headache_mild")))
        assertEquals(RiskLevel.YELLOW, (result as TriageResult.Risk).level)
    }

    @Test
    fun unknownSignIdsAreIgnored() {
        assertEquals(TriageResult.Retry, engine.evaluate(ExtractedCase(listOf("not_a_sign"))))
    }

    @Test
    fun redSignsCarryReferTodayAction() {
        rules.signs.filter { it.level == RiskLevel.RED }.forEach { sign ->
            val result = engine.evaluate(ExtractedCase(listOf(sign.id))) as TriageResult.Risk
            assertEquals(sign.id, "refer_today", result.actionKey)
        }
    }
}
