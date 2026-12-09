package com.example.ashavaani

import com.example.ashavaani.data.parseRomanKeywords
import com.example.ashavaani.data.parseRules
import com.example.ashavaani.domain.KeywordExtractor
import com.example.ashavaani.domain.RomanNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RomanKeywordsTest {

    private val rules = parseRules(rulesJson())
    private val romanKeywords = parseRomanKeywords(romanKeywordsJson())
    private val extractor = KeywordExtractor(rules, romanKeywords)

    @Test
    fun everyRomanKeywordMapsToAnExistingSignId() {
        assertTrue(romanKeywords.isNotEmpty())
        romanKeywords.forEach { (language, bySign) ->
            assertTrue("Unexpected language '$language'", language == "hi" || language == "mr")
            assertTrue("No signs for '$language'", bySign.isNotEmpty())
            bySign.forEach { (signId, keywords) ->
                assertTrue(
                    "Roman keyword sign id '$signId' does not exist in danger_signs.json",
                    signId in rules.signsById
                )
                assertTrue("No keywords listed for '$signId'", keywords.isNotEmpty())
            }
        }
    }

    @Test
    fun romanNormalizerFoldsCommonSpellings() {
        assertEquals("dava", RomanNormalizer.normalize("daavaa"))
        assertEquals("bukar", RomanNormalizer.normalize("bukhaar"))
        assertEquals("sir", RomanNormalizer.normalize("sir"))
        assertEquals("vah", RomanNormalizer.normalize("wah"))
    }

    @Test
    fun romanSpellingsMatchExistingSigns() {
        assertEquals(listOf("heavy_bleeding"), extractor.extract("mujhe khoon aa raha hai", "hi").signs)
        assertEquals(listOf("fever"), extractor.extract("mujhe bukhar hai", "hi").signs)
        assertEquals(listOf("headache_mild"), extractor.extract("dokedukhi aahe", "mr").signs)
    }

    @Test
    fun spaceInsidePhraseIsIgnored() {
        assertEquals(listOf("headache_mild"), extractor.extract("head ache", "en").signs)
        assertEquals(listOf("headache_mild"), extractor.extract("sir dard", "hi").signs)
        assertEquals(listOf("headache_mild"), extractor.extract("sirdard", "hi").signs)
    }

    @Test
    fun keywordNeverMatchesInsideALongerWord() {
        assertTrue(extractor.extract("she has benefits from rest", "en").signs.isEmpty())
        assertTrue(extractor.extract("benefits", "en").signs.isEmpty())
    }

    @Test
    fun selectedLanguageRomanKeywordsOnly() {
        // "dokedukhi" is a Marathi spelling; it must not be used when Hindi is selected.
        assertTrue(extractor.extract("dokedukhi", "hi").signs.isEmpty())
        assertEquals(listOf("headache_mild"), extractor.extract("dokedukhi", "mr").signs)
    }

    @Test
    fun englishKeywordsAlsoApplyToRomanInput() {
        assertEquals(listOf("heavy_bleeding"), extractor.extract("she has bleeding", "hi").signs)
        assertEquals(listOf("fever"), extractor.extract("fever", "mr").signs)
    }

    @Test
    fun extractorOnlyEmitsIdsFromRules() {
        romanKeywords.values.flatMap { it.entries }.forEach { (signId, keywords) ->
            keywords.forEach { keyword ->
                extractor.extract(keyword, null).signs.forEach { id ->
                    assertTrue("Unknown id '$id' for '$keyword'", id in rules.signsById)
                }
            }
            assertTrue(signId in rules.signsById)
        }
    }
}
