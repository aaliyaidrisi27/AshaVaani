package com.example.ashavaani.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormalizerTest {

    @Test
    fun lowercasesAndCollapsesWhitespace() {
        assertEquals("heavy bleeding", TextNormalizer.normalize("  HEAVY \t\n Bleeding  "))
    }

    @Test
    fun stripsPunctuationAndZeroWidthCharacters() {
        assertEquals("बाळ हलत नाही", TextNormalizer.normalize("बाळ\u200B हलत, नाही!"))
    }

    @Test
    fun foldsPrecomposedNuktaLetters() {
        assertEquals("ज\u093C", TextNormalizer.normalize("\u095B"))
        assertEquals("ड\u093C", TextNormalizer.normalize("\u095C"))
    }

    @Test
    fun normalizationIsIdempotent() {
        val once = TextNormalizer.normalize("तीव्र डोकेदुखी!")
        assertEquals(once, TextNormalizer.normalize(once))
    }

    @Test
    fun detectsContent() {
        assertTrue(TextNormalizer.hasContent(TextNormalizer.normalize("fever")))
        assertFalse(TextNormalizer.hasContent(TextNormalizer.normalize("... --- ...")))
        assertFalse(TextNormalizer.hasContent(TextNormalizer.normalize("  ")))
    }
}
