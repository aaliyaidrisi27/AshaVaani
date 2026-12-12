package com.example.ashavaani.speech

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Stage 3b-3: very short recognition results must not open Confirm; they go to the
 * "Didn't catch that" retry instead.
 */
class TranscriptGateTest {

    @Test
    fun emptyAndPunctuationOnlyAreTooShort() {
        assertTrue(isTranscriptTooShort(""))
        assertTrue(isTranscriptTooShort("   "))
        assertTrue(isTranscriptTooShort("..."))
        assertTrue(isTranscriptTooShort("?"))
    }

    @Test
    fun oneOrTwoCharactersAreTooShort() {
        assertTrue(isTranscriptTooShort("ok"))
        assertTrue(isTranscriptTooShort("हो"))
        assertTrue(isTranscriptTooShort("a"))
    }

    @Test
    fun aShortButRealSymptomWordPasses() {
        assertFalse(isTranscriptTooShort("ताप"))
        assertFalse(isTranscriptTooShort("fever"))
        assertFalse(isTranscriptTooShort("मला ताप आहे"))
    }

    @Test
    fun surroundingPunctuationDoesNotMakeTextLonger() {
        assertTrue(isTranscriptTooShort(" ho! "))
    }
}
