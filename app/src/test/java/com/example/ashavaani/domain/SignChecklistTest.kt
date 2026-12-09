package com.example.ashavaani.domain

import com.example.ashavaani.data.parseRules
import com.example.ashavaani.rulesJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Checklist selection goes straight to the RuleEngine; no extraction involved. */
class SignChecklistTest {

    private val rules = parseRules(rulesJson())
    private val engine = RuleEngine(rules)

    @Test
    fun heavyBleedingIsRed() {
        val result = SignChecklist.evaluate(engine, listOf("heavy_bleeding"))
        assertEquals(RiskLevel.RED, result?.level)
    }

    @Test
    fun feverIsYellow() {
        val result = SignChecklist.evaluate(engine, listOf("fever"))
        assertEquals(RiskLevel.YELLOW, result?.level)
    }

    @Test
    fun headacheAndSwellingFollowTheRulesFile() {
        val combination = rules.combinationRules.first { rule ->
            rule.ifAll.toSet() == setOf("headache_mild", "swelling")
        }
        val result = SignChecklist.evaluate(engine, listOf("headache_mild", "swelling"))
        assertEquals(combination.level, result?.level)
    }

    @Test
    fun emptySelectionCannotBeSubmitted() {
        assertNull(SignChecklist.toCase(emptyList()))
        assertNull(SignChecklist.evaluate(engine, emptyList()))
    }
}
