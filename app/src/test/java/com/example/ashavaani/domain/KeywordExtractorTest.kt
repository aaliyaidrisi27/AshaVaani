package com.example.ashavaani.domain

import com.example.ashavaani.data.parseRules
import com.example.ashavaani.rulesJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KeywordExtractorTest {

    private val rules = parseRules(rulesJson())
    private val extractor = KeywordExtractor(rules)

    @Test
    fun longestKeywordWins() {
        val case = extractor.extract("she has severe headache", "en")
        assertEquals(listOf("severe_headache"), case.signs)
    }

    @Test
    fun longestEnglishKeywordDoesNotAlsoReportMilderSign() {
        val case = extractor.extract("heavy bleeding", "en")
        assertEquals(listOf("heavy_bleeding"), case.signs)
    }

    @Test
    fun multipleSignsAreCollected() {
        val case = extractor.extract("severe headache and blurred vision", "en")
        assertEquals(setOf("severe_headache", "blurred_vision"), case.signs.toSet())
    }

    @Test
    fun devanagariExtraSpacesStillMatch() {
        val case = extractor.extract("बाळ   हलत   नाही", "mr")
        assertEquals(listOf("reduced_fetal_movement"), case.signs)
    }

    @Test
    fun nuktaVariantsMatch() {
        // Precomposed ज़ (U+095B) vs decomposed ज + nukta (U+093C).
        val precomposed = TextNormalizer.normalize("ज़")
        val decomposed = TextNormalizer.normalize("ज\u093C")
        assertEquals(decomposed, precomposed)
    }

    @Test
    fun punctuationAndCasingDoNotBlockMatches() {
        val case = extractor.extract("SHE HAS HEAVY BLEEDING!", "en")
        assertTrue("heavy_bleeding" in case.signs)
    }

    @Test
    fun blankTextYieldsNoSigns() {
        assertTrue(extractor.extract("   ", "en").signs.isEmpty())
        assertTrue(extractor.extract("!!!", "en").signs.isEmpty())
    }

    @Test
    fun extractorOnlyEmitsIdsFromRules() {
        val texts = listOf(
            "fever and swelling", "दौरे", "धुंधला दिखना", "पाणी जाणे",
            "breathless", "उलटी", "unknown words here"
        )
        texts.forEach { text ->
            extractor.extract(text, null).signs.forEach { id ->
                assertTrue("Unknown id '$id' from '$text'", id in rules.signsById)
            }
        }
    }
}
