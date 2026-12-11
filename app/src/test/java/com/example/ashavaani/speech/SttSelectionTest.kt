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
    fun `language tags are Indian locales`() {
        assertEquals("mr-IN", AppLanguage.MR.sttLanguageTag())
        assertEquals("hi-IN", AppLanguage.HI.sttLanguageTag())
        assertEquals("en-IN", AppLanguage.EN.sttLanguageTag())
    }
}
