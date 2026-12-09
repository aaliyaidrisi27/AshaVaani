package com.example.ashavaani.domain

import com.example.ashavaani.data.parseRomanKeywords
import com.example.ashavaani.data.parseRules
import com.example.ashavaani.romanKeywordsJson
import com.example.ashavaani.rulesJson
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Vowel tolerance applies only to hi/mr Roman keywords of 5+ characters:
 * exactly one vowel may differ after Roman normalization and space removal.
 */
class VowelTolerantRomanMatchingTest {

    private val rules = parseRules(rulesJson())
    private val romanKeywords = parseRomanKeywords(romanKeywordsJson())
    private val extractor = KeywordExtractor(rules, romanKeywords)
    private val engine = RuleEngine(rules)

    private fun result(text: String, language: String): TriageResult =
        engine.evaluate(extractor.extract(text, language))

    @Test
    fun hindiVowelVariantOfSevereHeadacheIsRed() {
        listOf("tez sar dard", "sar me tez dard").forEach { text ->
            assertEquals("signs for '$text'", listOf("severe_headache"), extractor.extract(text, "hi").signs)
            val risk = result(text, "hi") as TriageResult.Risk
            assertEquals("level for '$text'", RiskLevel.RED, risk.level)
        }
    }

    @Test
    fun hindiVowelVariantOfMildHeadacheIsYellow() {
        assertEquals(listOf("headache_mild"), extractor.extract("sar dard", "hi").signs)
        val risk = result("sar dard", "hi") as TriageResult.Risk
        assertEquals(RiskLevel.YELLOW, risk.level)
    }

    @Test
    fun shortKeywordsStillMatchExactlyOnly() {
        // Marathi fever keyword "tap" is under 5 characters, so "top"/"tip" must not match.
        listOf("top", "tip").forEach { text ->
            assertEquals("'$text' must not become a sign", TriageResult.Retry, result(text, "mr"))
        }
    }

    @Test
    fun moreThanOneVowelSubstitutionDoesNotMatch() {
        // "bukar" (from bukhar) with two vowels changed must not match fever.
        assertEquals(TriageResult.Retry, result("bakor", "hi"))
    }
}
