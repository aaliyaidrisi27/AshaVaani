package com.example.ashavaani.speech

import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.speech.whisper.WHISPER_LOW_RAM_THRESHOLD_BYTES
import com.example.ashavaani.speech.whisper.WhisperModelKind
import com.example.ashavaani.speech.whisper.defaultWhisperModel
import com.example.ashavaani.speech.whisper.devanagariPrompt
import com.example.ashavaani.speech.whisper.isLowRamDevice
import com.example.ashavaani.speech.whisper.pickWhisperModel
import com.example.ashavaani.speech.whisper.transcriptionEvent
import com.example.ashavaani.speech.whisper.whisperLanguageCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Stage 3b-3: default model selection (small, base on low RAM), forced language/prompt and the
 * pure mapping from whisper output to an engine event. No device, model file or native library.
 */
class WhisperModelPolicyTest {

    private val gib = 1024L * 1024L * 1024L

    @Test
    fun thresholdIsFourGibibytes() {
        assertEquals(4L * gib, WHISPER_LOW_RAM_THRESHOLD_BYTES)
    }

    @Test
    fun lowRamMeansLessThanTheThreshold() {
        assertTrue(isLowRamDevice(3L * gib))
        assertTrue(isLowRamDevice(WHISPER_LOW_RAM_THRESHOLD_BYTES - 1))
        assertFalse(isLowRamDevice(WHISPER_LOW_RAM_THRESHOLD_BYTES))
        assertFalse(isLowRamDevice(6L * gib))
    }

    @Test
    fun unknownRamIsNotTreatedAsLowRam() {
        // 0 = ActivityManager unavailable; keep the documented default (small) instead of guessing.
        assertFalse(isLowRamDevice(0L))
    }

    @Test
    fun defaultModelIsSmallWithBaseOnLowRam() {
        assertEquals(WhisperModelKind.SMALL_Q5_1, defaultWhisperModel(lowRam = false))
        assertEquals(WhisperModelKind.BASE_Q5_1, defaultWhisperModel(lowRam = true))
    }

    @Test
    fun pickKeepsTheDefaultWhenItIsUsable() {
        assertEquals(
            WhisperModelKind.SMALL_Q5_1,
            pickWhisperModel(lowRam = false) { true }
        )
        assertEquals(
            WhisperModelKind.BASE_Q5_1,
            pickWhisperModel(lowRam = true) { true }
        )
    }

    @Test
    fun pickFallsBackToTheOtherModel() {
        assertEquals(
            WhisperModelKind.BASE_Q5_1,
            pickWhisperModel(lowRam = false) { it == WhisperModelKind.BASE_Q5_1 }
        )
        assertEquals(
            WhisperModelKind.SMALL_Q5_1,
            pickWhisperModel(lowRam = true) { it == WhisperModelKind.SMALL_Q5_1 }
        )
    }

    @Test
    fun pickIsNullWhenNoModelIsUsable() {
        assertNull(pickWhisperModel(lowRam = false) { false })
        assertNull(pickWhisperModel(lowRam = true) { false })
    }

    @Test
    fun languageCodesAreForcedLikeTheDebugScreen() {
        assertEquals("mr", AppLanguage.MR.whisperLanguageCode())
        assertEquals("hi", AppLanguage.HI.whisperLanguageCode())
        assertEquals("en", AppLanguage.EN.whisperLanguageCode())
    }

    @Test
    fun devanagariPromptOnlyForMarathiAndHindi() {
        listOf(AppLanguage.MR, AppLanguage.HI).forEach { language ->
            val prompt = devanagariPrompt(language)
            assertTrue(prompt.isNotBlank())
            assertTrue(
                "expected Devanagari for $language: $prompt",
                prompt.any { it.code in 0x0900..0x097F }
            )
            assertFalse(
                "prompt must not contain Latin letters: $prompt",
                prompt.any { it in 'a'..'z' || it in 'A'..'Z' }
            )
        }
        assertEquals("", devanagariPrompt(AppLanguage.EN))
    }

    @Test
    fun blankTranscriptionIsNoSpeech() {
        assertEquals(SttEvent.NoSpeech, transcriptionEvent(""))
        assertEquals(SttEvent.NoSpeech, transcriptionEvent("   \n "))
    }

    @Test
    fun transcribedTextIsTrimmedAndFinal() {
        assertEquals(SttEvent.Final("तेज़ सिरदर्द"), transcriptionEvent("  तेज़ सिरदर्द \n"))
    }
}
