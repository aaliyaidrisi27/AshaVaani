package com.example.ashavaani.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** SpokenText is pure: a fake resolver stands in for strings.xml of each language. */
class SpokenTextTest {

    private val signBleeding = Symptom("heavy_bleeding", RiskLevel.RED, "refer_today", emptyMap())
    private val signFever = Symptom("fever", RiskLevel.YELLOW, "visit_phc_soon", emptyMap())
    private val signSwelling = Symptom("swelling", RiskLevel.YELLOW, "visit_phc_soon", emptyMap())

    private fun resolver(lang: String): (String) -> String? {
        val strings = mapOf(
            SpokenText.RISK_RED to "$lang-refer",
            SpokenText.RISK_YELLOW to "$lang-phc",
            SpokenText.RISK_GREEN to "$lang-routine",
            SpokenText.REFER_TODAY to "$lang-go-now",
            SpokenText.VISIT_PHC_SOON to "$lang-go-soon",
            SpokenText.REFER_IF_WORRIED to "$lang-worried",
            SpokenText.signKey("heavy_bleeding") to "$lang-bleeding",
            SpokenText.signKey("fever") to "$lang-fever",
            SpokenText.signKey("swelling") to "$lang-swelling"
        )
        return { key -> strings[key] }
    }

    private fun red() = TriageResult.Risk(RiskLevel.RED, listOf(signBleeding, signFever), "refer_today")

    private fun yellow() =
        TriageResult.Risk(RiskLevel.YELLOW, listOf(signFever, signSwelling), "visit_phc_soon")

    private fun green() = TriageResult.Risk(RiskLevel.GREEN, emptyList(), null)

    @Test
    fun `red in english`() {
        assertEquals(
            "en-refer. en-go-now. en-bleeding, en-fever",
            SpokenText.build(red(), resolver("en"))
        )
    }

    @Test
    fun `red in hindi`() {
        assertEquals(
            "hi-refer. hi-go-now. hi-bleeding, hi-fever",
            SpokenText.build(red(), resolver("hi"))
        )
    }

    @Test
    fun `red in marathi`() {
        assertEquals(
            "mr-refer. mr-go-now. mr-bleeding, mr-fever",
            SpokenText.build(red(), resolver("mr"))
        )
    }

    @Test
    fun `yellow in english`() {
        assertEquals(
            "en-phc. en-go-soon. en-fever, en-swelling",
            SpokenText.build(yellow(), resolver("en"))
        )
    }

    @Test
    fun `yellow in hindi`() {
        assertEquals(
            "hi-phc. hi-go-soon. hi-fever, hi-swelling",
            SpokenText.build(yellow(), resolver("hi"))
        )
    }

    @Test
    fun `yellow in marathi`() {
        assertEquals(
            "mr-phc. mr-go-soon. mr-fever, mr-swelling",
            SpokenText.build(yellow(), resolver("mr"))
        )
    }

    @Test
    fun `green in english`() {
        assertEquals("en-routine. en-worried", SpokenText.build(green(), resolver("en")))
    }

    @Test
    fun `green in hindi`() {
        assertEquals("hi-routine. hi-worried", SpokenText.build(green(), resolver("hi")))
    }

    @Test
    fun `green in marathi`() {
        assertEquals("mr-routine. mr-worried", SpokenText.build(green(), resolver("mr")))
    }

    @Test
    fun `green ignores an action key`() {
        val result = TriageResult.Risk(RiskLevel.GREEN, emptyList(), "refer_today")
        assertEquals("en-routine. en-worried", SpokenText.build(result, resolver("en")))
    }

    @Test
    fun `sign names come from the resolver and unknown names are skipped`() {
        val result = TriageResult.Risk(
            RiskLevel.YELLOW,
            listOf(signFever, Symptom("unknown", RiskLevel.YELLOW, "visit_phc_soon", emptyMap())),
            "visit_phc_soon"
        )
        assertEquals("en-phc. en-go-soon. en-fever", SpokenText.build(result, resolver("en")))
    }

    @Test
    fun `missing risk word yields no speech`() {
        assertTrue(SpokenText.build(green()) { null }.isEmpty())
    }
}
