package com.example.ashavaani

import com.example.ashavaani.data.parseRomanKeywords
import com.example.ashavaani.data.parseRules
import com.example.ashavaani.domain.KeywordExtractor
import com.example.ashavaani.domain.MiniJson
import com.example.ashavaani.domain.RiskLevel
import com.example.ashavaani.domain.RuleEngine
import com.example.ashavaani.domain.TextNormalizer
import com.example.ashavaani.domain.TriageResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Runs every case in data/test_cases.json AND data/test_cases_roman.json through
 * the offline pipeline. `expected` is the MINIMUM level, so a case may come back
 * more severe, never less. RED cases must never be GREEN or Retry, and RETRY must
 * stay Retry (nothing becomes GREEN automatically).
 */
class TestCasesTest {

    private val rules = parseRules(rulesJson())
    private val extractor = KeywordExtractor(rules, parseRomanKeywords(romanKeywordsJson()))
    private val engine = RuleEngine(rules)

    private data class Case(val lang: String, val text: String, val expected: String)

    private fun loadCases(path: String): List<Case> {
        val root = MiniJson.parse(repoFile(path).readText(Charsets.UTF_8)) as Map<*, *>
        return (root["cases"] as List<*>).map { raw ->
            val obj = raw as Map<*, *>
            Case(
                lang = obj["lang"] as String,
                text = obj["text"] as String,
                expected = obj["expected"] as String
            )
        }
    }

    private fun starterCases(): List<Case> = loadCases("data/test_cases.json")

    private fun romanCases(): List<Case> = loadCases("data/test_cases_roman.json")

    private fun triage(case: Case): TriageResult = engine.evaluate(extractor.extract(case.text, case.lang))

    private fun severity(level: RiskLevel): Int = when (level) {
        RiskLevel.RED -> 2
        RiskLevel.YELLOW -> 1
        RiskLevel.GREEN -> 0
    }

    private fun assertCasesMeetExpectedLevel(source: String, cases: List<Case>) {
        assertTrue("Expected cases in $source", cases.isNotEmpty())
        cases.forEach { case ->
            val result = triage(case)
            val label = "$source ${case.lang}: ${case.text}"
            when (case.expected) {
                "RETRY" -> assertEquals("$label should retry", TriageResult.Retry, result)
                "RED" -> {
                    assertTrue("$label must be a risk card", result is TriageResult.Risk)
                    val actual = (result as TriageResult.Risk).level
                    assertTrue("$label must be RED, was $actual", severity(actual) >= severity(RiskLevel.RED))
                }
                "YELLOW" -> {
                    assertTrue("$label must be a risk card", result is TriageResult.Risk)
                    val actual = (result as TriageResult.Risk).level
                    assertTrue("$label must be at least YELLOW, was $actual", severity(actual) >= severity(RiskLevel.YELLOW))
                }
                else -> assertEquals("Unexpected expected value in test data", "RETRY", case.expected)
            }
        }
    }

    @Test
    fun everyStarterCaseMeetsExpectedLevel() {
        assertCasesMeetExpectedLevel("test_cases.json", starterCases())
    }

    @Test
    fun everyRomanCaseMeetsExpectedLevel() {
        assertCasesMeetExpectedLevel("test_cases_roman.json", romanCases())
    }

    @Test
    fun noRedCaseIsGreenOrRetry() {
        (starterCases() + romanCases()).filter { it.expected == "RED" }.forEach { case ->
            val result = triage(case)
            assertTrue("RED case '${case.text}' came back as $result", result is TriageResult.Risk)
            val level = (result as TriageResult.Risk).level
            assertTrue("RED case '${case.text}' came back as $level", level != RiskLevel.GREEN)
        }
    }

    @Test
    fun retryCasesNeverBecomeGreen() {
        (starterCases() + romanCases()).filter { it.expected == "RETRY" }.forEach { case ->
            val result = triage(case)
            assertTrue("RETRY case '${case.text}' became $result", result !is TriageResult.Risk || (result as TriageResult.Risk).level != RiskLevel.GREEN)
        }
    }

    @Test
    fun everyRedKeywordProducesAtLeastRed() {
        val redSigns = rules.signs.filter { it.level == RiskLevel.RED }
        assertTrue(redSigns.isNotEmpty())
        redSigns.forEach { sign ->
            sign.keywords.values.flatten().forEach { keyword ->
                val result = engine.evaluate(extractor.extract(keyword, null))
                assertTrue("$keyword should be a risk", result is TriageResult.Risk)
                assertTrue("$keyword must be RED", (result as TriageResult.Risk).level == RiskLevel.RED)
            }
        }
    }

    @Test
    fun unrecognizedTextNeverBecomesGreen() {
        val result = engine.evaluate(extractor.extract("hello how are you", "en"))
        assertEquals(TriageResult.Retry, result)
        val normalizedBlank = TextNormalizer.normalize("   ...   ")
        assertEquals(TriageResult.Retry, engine.evaluate(extractor.extract(normalizedBlank, "en")))
    }
}
