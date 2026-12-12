package com.example.ashavaani.speech

import com.example.ashavaani.domain.AppLanguage
import org.junit.Assert.assertEquals
import org.junit.Test

class SttSelectionTest {

    private val whisperReady = SttCapabilities(
        whisperModelReady = true,
        speechRecognizerAvailable = true
    )
    private val recognizerOnly = SttCapabilities(
        whisperModelReady = false,
        speechRecognizerAvailable = true
    )
    private val nothing = SttCapabilities(
        whisperModelReady = false,
        speechRecognizerAvailable = false
    )

    @Test
    fun `auto prefers whisper when its model is ready`() {
        assertEquals(SttSelection.Whisper, selectSttEngine(SttEngineKind.AUTO, whisperReady))
    }

    @Test
    fun `auto falls back to the on-device recognizer`() {
        assertEquals(
            SttSelection.SpeechRecognizer,
            selectSttEngine(SttEngineKind.AUTO, recognizerOnly)
        )
    }

    @Test
    fun `auto is unavailable when neither engine can run`() {
        assertEquals(SttSelection.Unavailable, selectSttEngine(SttEngineKind.AUTO, nothing))
    }

    @Test
    fun `forced whisper stays unavailable without a valid model`() {
        // The debug override must never bypass model validation.
        assertEquals(
            SttSelection.Unavailable,
            selectSttEngine(SttEngineKind.WHISPER, recognizerOnly)
        )
        assertEquals(SttSelection.Whisper, selectSttEngine(SttEngineKind.WHISPER, whisperReady))
    }

    @Test
    fun `forced recognizer never uses whisper`() {
        assertEquals(
            SttSelection.SpeechRecognizer,
            selectSttEngine(SttEngineKind.SPEECH_RECOGNIZER, whisperReady)
        )
        assertEquals(
            SttSelection.Unavailable,
            selectSttEngine(SttEngineKind.SPEECH_RECOGNIZER, nothing)
        )
    }

    @Test
    fun `auto order is whisper then recognizer then unavailable`() {
        assertEquals(
            SttSelection.Whisper,
            selectSttEngine(SttEngineKind.AUTO, whisperReady)
        )
        assertEquals(
            SttSelection.SpeechRecognizer,
            selectSttEngine(SttEngineKind.AUTO, recognizerOnly)
        )
        assertEquals(
            SttSelection.Unavailable,
            selectSttEngine(SttEngineKind.AUTO, nothing)
        )
    }

    @Test
    fun `a whisper failure falls back to the recognizer`() {
        assertEquals(
            SttSelection.SpeechRecognizer,
            selectSttEngine(SttEngineKind.AUTO, whisperReady, whisperFailed = true)
        )
    }

    @Test
    fun `a whisper failure without a recognizer is unavailable`() {
        val whisperOnly = SttCapabilities(
            whisperModelReady = true,
            speechRecognizerAvailable = false
        )
        assertEquals(
            SttSelection.Unavailable,
            selectSttEngine(SttEngineKind.AUTO, whisperOnly, whisperFailed = true)
        )
    }

    @Test
    fun `forced whisper is explicitly unavailable after a failure`() {
        // No silent switch in a forced debug run: the error stays visible.
        assertEquals(
            SttSelection.Unavailable,
            selectSttEngine(SttEngineKind.WHISPER, whisperReady, whisperFailed = true)
        )
    }

    @Test
    fun `forced recognizer is unaffected by a whisper failure`() {
        assertEquals(
            SttSelection.SpeechRecognizer,
            selectSttEngine(
                SttEngineKind.SPEECH_RECOGNIZER,
                whisperReady,
                whisperFailed = true
            )
        )
    }

    @Test
    fun `language tags are Indian locales`() {
        assertEquals("mr-IN", AppLanguage.MR.sttLanguageTag())
        assertEquals("hi-IN", AppLanguage.HI.sttLanguageTag())
        assertEquals("en-IN", AppLanguage.EN.sttLanguageTag())
    }
}
