package com.example.ashavaani.speech

import com.example.ashavaani.speech.whisper.WavPcm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Stage 3b-1: the debug screen must feed 16 kHz mono float PCM to the JNI bridge. */
class WavPcmTest {

    @Test
    fun decodesMonoPcm16At16k() {
        val samples = shortArrayOf(Short.MIN_VALUE, 0, Short.MAX_VALUE)
        val pcm = WavPcm.decode(wav(format = 1, channels = 1, rate = 16_000, bits = 16, data = shorts(samples)))

        assertEquals(3, pcm.size)
        assertEquals(-1f, pcm[0], 0.0001f)
        assertEquals(0f, pcm[1], 0.0001f)
        assertEquals(1f, pcm[2], 0.0001f)
    }

    @Test
    fun downmixesStereoAndResamplesTo16k() {
        val frames = 48_000 // one second at 48 kHz
        val data = ByteArray(frames * 4) // stereo 16-bit
        val buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        repeat(frames) {
            buffer.putShort(10_000) // left
            buffer.putShort(30_000) // right
        }

        val pcm = WavPcm.decode(wav(format = 1, channels = 2, rate = 48_000, bits = 16, data = data))

        assertEquals(WavPcm.TARGET_SAMPLE_RATE, pcm.size)
        // Average of 10000/32768 and 30000/32768, constant over the whole file.
        assertEquals(20_000 / 32768f, pcm[0], 0.0001f)
        assertEquals(20_000 / 32768f, pcm[pcm.lastIndex], 0.0001f)
    }

    @Test
    fun decodesFloat32Pcm() {
        val data = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
            .putFloat(-0.5f)
            .putFloat(0.25f)
            .array()
        val pcm = WavPcm.decode(wav(format = 3, channels = 1, rate = 16_000, bits = 32, data = data))

        assertEquals(2, pcm.size)
        assertEquals(-0.5f, pcm[0], 0.0001f)
        assertEquals(0.25f, pcm[1], 0.0001f)
    }

    @Test
    fun resampleKeepsRateAsIs() {
        val input = floatArrayOf(0.1f, 0.2f, 0.3f)
        assertTrue(input.contentEquals(WavPcm.resample(input, 16_000)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonRiffData() {
        WavPcm.decode(ByteArray(64))
    }

    private fun shorts(values: ShortArray): ByteArray =
        ByteBuffer.allocate(values.size * 2).order(ByteOrder.LITTLE_ENDIAN)
            .also { buffer -> values.forEach(buffer::putShort) }
            .array()

    private fun wav(format: Int, channels: Int, rate: Int, bits: Int, data: ByteArray): ByteArray {
        val buffer = ByteBuffer.allocate(44 + data.size).order(ByteOrder.LITTLE_ENDIAN)
        buffer.put("RIFF".toByteArray(Charsets.US_ASCII))
        buffer.putInt(36 + data.size)
        buffer.put("WAVE".toByteArray(Charsets.US_ASCII))
        buffer.put("fmt ".toByteArray(Charsets.US_ASCII))
        buffer.putInt(16)
        buffer.putShort(format.toShort())
        buffer.putShort(channels.toShort())
        buffer.putInt(rate)
        buffer.putInt(rate * channels * bits / 8)
        buffer.putShort((channels * bits / 8).toShort())
        buffer.putShort(bits.toShort())
        buffer.put("data".toByteArray(Charsets.US_ASCII))
        buffer.putInt(data.size)
        buffer.put(data)
        return buffer.array()
    }
}
