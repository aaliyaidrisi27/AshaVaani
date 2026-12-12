package com.example.ashavaani.speech

import com.example.ashavaani.domain.AppLanguage
import com.example.ashavaani.speech.whisper.WHISPER_LOW_RAM_THRESHOLD_BYTES
import com.example.ashavaani.speech.whisper.WHISPER_MIN_RAM_BYTES
import com.example.ashavaani.speech.whisper.WhisperModelKind
import com.example.ashavaani.speech.whisper.WhisperModelState
import com.example.ashavaani.speech.whisper.WhisperProblem
import com.example.ashavaani.speech.whisper.defaultWhisperModel
import com.example.ashavaani.speech.whisper.fallbackSelectionAfterWhisperFailure
import com.example.ashavaani.speech.whisper.isLowRamDevice
import com.example.ashavaani.speech.whisper.pickWhisperModel
import com.example.ashavaani.speech.whisper.ramIsEnoughForWhisper
import com.example.ashavaani.speech.whisper.transcriptionEvent
import com.example.ashavaani.speech.whisper.whisperIsSelectable
import com.example.ashavaani.speech.whisper.whisperLanguageCode
import com.example.ashavaani.speech.whisper.whisperProblem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Stage 3b-3: model choice (small, base on low RAM), the Whisper availability gates, model-state
 * mapping for the Listening message and the fallback after a Whisper failure. Pure JVM: no device,
 * model file or native library.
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
    fun ramMustCoverTheDerivedMinimum() {
        assertFalse(ramIsEnoughForWhisper(0L))
        assertFalse(ramIsEnoughForWhisper(WHISPER_MIN_RAM_BYTES - 1))
        assertTrue(ramIsEnoughForWhisper(WHISPER_MIN_RAM_BYTES))
        assertTrue(ramIsEnoughForWhisper(6L * gib))
        assertTrue(WHISPER_MIN_RAM_BYTES < WHISPER_LOW_RAM_THRESHOLD_BYTES)
    }

    @Test
    fun defaultModelIsSmallWithBaseOnLowRam() {
        assertEquals(WhisperModelKind.SMALL_Q5_1, defaultWhisperModel(lowRam = false))
        assertEquals(WhisperModelKind.BASE_Q5_1, defaultWhisperModel(lowRam = true))
    }

    @Test
    fun sixGigabytePhoneUsesSmallAndThreeGigabytePhoneUsesBase() {
        // The Poco M4 Pro reports ~5.6 GiB; a 3 GB phone is below the boundary.
        assertFalse(isLowRamDevice(6L * gib))
        assertEquals(
            WhisperModelKind.SMALL_Q5_1,
            defaultWhisperModel(isLowRamDevice(6L * gib))
        )
        assertTrue(isLowRamDevice(3L * gib))
        assertEquals(
            WhisperModelKind.BASE_Q5_1,
            defaultWhisperModel(isLowRamDevice(3L * gib))
        )
    }

    @Test
    fun pickKeepsTheDefaultWhenItIsUsable() {
        assertEquals(WhisperModelKind.SMALL_Q5_1, pickWhisperModel(lowRam = false) { true })
        assertEquals(WhisperModelKind.BASE_Q5_1, pickWhisperModel(lowRam = true) { true })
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
    fun whisperRequiresModelJniArm64AndRam() {
        assertTrue(whisperIsSelectable(true, true, true, 6L * gib))
        assertFalse("no model file", whisperIsSelectable(false, true, true, 6L * gib))
        assertFalse("JNI not loaded", whisperIsSelectable(true, false, true, 6L * gib))
        assertFalse("not arm64", whisperIsSelectable(true, true, false, 6L * gib))
        assertFalse("too little RAM", whisperIsSelectable(true, true, true, 1L * gib))
    }

    @Test
    fun modelStateMapsToTheListeningMessage() {
        assertEquals(WhisperProblem.MISSING, whisperProblem(WhisperModelState.Missing))
        assertEquals(
            WhisperProblem.INVALID,
            whisperProblem(WhisperModelState.Invalid("SHA-256 mismatch"))
        )
        assertNull(whisperProblem(WhisperModelState.Ready(WhisperModelKind.SMALL_Q5_1)))
    }

    @Test
    fun afterAFailureTheNextEngineIsTheRecognizer() {
        assertEquals(
            SttSelection.SpeechRecognizer,
            fallbackSelectionAfterWhisperFailure(speechRecognizerAvailable = true)
        )
        assertEquals(
            SttSelection.Unavailable,
            fallbackSelectionAfterWhisperFailure(speechRecognizerAvailable = false)
        )
    }

    @Test
    fun languageCodesAreForcedLikeTheDebugScreen() {
        assertEquals("mr", AppLanguage.MR.whisperLanguageCode())
        assertEquals("hi", AppLanguage.HI.whisperLanguageCode())
        assertEquals("en", AppLanguage.EN.whisperLanguageCode())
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
