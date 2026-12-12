package com.example.ashavaani.speech

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Stage 3b-2: PCM16 -> float conversion and the energy-based silence gate. */
class SpeechEnergyTest {

    @Test
    fun convertsPcm16FullScale() {
        val pcm = SpeechEnergy.pcm16ToFloat(shortArrayOf(Short.MIN_VALUE, 0, Short.MAX_VALUE))

        assertEquals(-1f, pcm[0], 0.0001f)
        assertEquals(0f, pcm[1], 0.0001f)
        assertEquals(1f, pcm[2], 0.0001f)
    }

    @Test
    fun convertsOnlyTheRequestedSampleCount() {
        val pcm = SpeechEnergy.pcm16ToFloat(shortArrayOf(1000, 2000, 3000), count = 2)

        assertEquals(2, pcm.size)
    }

    @Test
    fun emptyRecordingIsSilent() {
        assertTrue(SpeechEnergy.isSilent(FloatArray(0)))
    }

    @Test
    fun digitalSilenceIsSilent() {
        assertTrue(SpeechEnergy.isSilent(FloatArray(16_000)))
    }

    @Test
    fun quietNoiseFloorIsSilent() {
        val noise = FloatArray(16_000) { if (it % 2 == 0) 0.001f else -0.001f }

        assertTrue(SpeechEnergy.isSilent(noise))
    }

    @Test
    fun speechLevelSignalIsNotSilent() {
        val tone = FloatArray(16_000) { if (it % 2 == 0) 0.05f else -0.05f }

        assertFalse(SpeechEnergy.isSilent(tone))
    }

    @Test
    fun rmsOfConstantSignalIsItsAmplitude() {
        assertEquals(0.25f, SpeechEnergy.rms(FloatArray(100) { 0.25f }), 0.0001f)
    }
}
