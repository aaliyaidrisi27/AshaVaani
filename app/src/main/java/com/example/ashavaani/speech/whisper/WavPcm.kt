package com.example.ashavaani.speech.whisper

import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Minimal WAV reader for the debug Whisper screen: PCM (8/16/24/32-bit or 32/64-bit float),
 * any channel count, downmixed to mono and linearly resampled to 16 kHz mono float PCM.
 * Pure JVM code so it is unit-testable.
 */
object WavPcm {

    const val TARGET_SAMPLE_RATE = 16_000

    fun decode(file: File): FloatArray = decode(file.readBytes())

    fun decode(bytes: ByteArray): FloatArray {
        require(bytes.size >= 44) { "WAV file is too short" }
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        require(buffer.readFourCc(0) == "RIFF") { "Not a RIFF file" }
        require(buffer.readFourCc(8) == "WAVE") { "Not a WAVE file" }

        var format = -1
        var channels = 0
        var sampleRate = 0
        var bitsPerSample = 0
        var dataOffset = -1
        var dataSize = 0

        var position = 12
        while (position + 8 <= bytes.size) {
            val chunkId = buffer.readFourCc(position)
            val chunkSize = buffer.getInt(position + 4)
            val chunkStart = position + 8
            if (chunkSize < 0) {
                break
            }

            when (chunkId) {
                "fmt " -> {
                    require(chunkSize >= 16) { "Invalid fmt chunk" }
                    format = buffer.getShort(chunkStart).toInt() and 0xFFFF
                    channels = buffer.getShort(chunkStart + 2).toInt() and 0xFFFF
                    sampleRate = buffer.getInt(chunkStart + 4)
                    bitsPerSample = buffer.getShort(chunkStart + 14).toInt() and 0xFFFF
                    // WAVE_FORMAT_EXTENSIBLE: real format is the first two bytes of the GUID.
                    if (format == 0xFFFE && chunkSize >= 40) {
                        format = buffer.getShort(chunkStart + 24).toInt() and 0xFFFF
                    }
                }

                "data" -> {
                    dataOffset = chunkStart
                    dataSize = minOf(chunkSize, bytes.size - chunkStart)
                }
            }

            val next = chunkStart + chunkSize + (chunkSize and 1)
            if (next <= position || next > bytes.size) {
                break
            }
            position = next
        }

        require(format == 1 || format == 3) { "Unsupported WAV format $format (PCM/float only)" }
        require(channels in 1..8) { "Unsupported WAV channel count $channels" }
        require(sampleRate > 0) { "Missing WAV sample rate" }
        require(dataOffset >= 0) { "Missing data chunk" }

        val bytesPerSample = when {
            format == 3 && bitsPerSample == 32 -> 4
            format == 3 && bitsPerSample == 64 -> 8
            format == 1 -> bitsPerSample / 8
            else -> 0
        }
        require(bytesPerSample in 1..8) { "Unsupported WAV bit depth $bitsPerSample" }

        val frameBytes = bytesPerSample * channels
        require(frameBytes > 0) { "Invalid WAV block size" }
        val frames = dataSize / frameBytes
        val mono = FloatArray(frames)
        for (frame in 0 until frames) {
            var sum = 0f
            for (channel in 0 until channels) {
                val offset = dataOffset + (frame * channels + channel) * bytesPerSample
                sum += readSample(buffer, offset, format, bitsPerSample)
            }
            mono[frame] = (sum / channels).coerceIn(-1f, 1f)
        }

        return resample(mono, sampleRate)
    }

    /** Linear resampling; enough for a debug test file, no audio-quality claims. */
    fun resample(samples: FloatArray, sourceRate: Int, targetRate: Int = TARGET_SAMPLE_RATE): FloatArray {
        require(sourceRate > 0 && targetRate > 0) { "Sample rate must be positive" }
        if (samples.isEmpty() || sourceRate == targetRate) {
            return samples
        }
        val outSize = (samples.size.toLong() * targetRate / sourceRate).toInt()
        if (outSize <= 0) {
            return FloatArray(0)
        }
        val ratio = sourceRate.toDouble() / targetRate
        val lastIndex = samples.lastIndex
        return FloatArray(outSize) { index ->
            val source = index * ratio
            val left = source.toInt().coerceIn(0, lastIndex)
            val right = (left + 1).coerceAtMost(lastIndex)
            val fraction = (source - left).toFloat()
            samples[left] * (1f - fraction) + samples[right] * fraction
        }
    }

    private fun readSample(
        buffer: ByteBuffer,
        offset: Int,
        format: Int,
        bitsPerSample: Int
    ): Float = when {
        format == 3 && bitsPerSample == 32 -> buffer.getFloat(offset)
        format == 3 && bitsPerSample == 64 -> buffer.getDouble(offset).toFloat()
        format == 1 && bitsPerSample == 8 -> ((buffer.get(offset).toInt() and 0xFF) - 128) / 128f
        format == 1 && bitsPerSample == 16 -> buffer.getShort(offset) / 32768f
        format == 1 && bitsPerSample == 24 -> {
            val b0 = buffer.get(offset).toInt() and 0xFF
            val b1 = buffer.get(offset + 1).toInt() and 0xFF
            val b2 = buffer.get(offset + 2).toInt()
            val value = (b2 shl 16) or (b1 shl 8) or b0
            value / 8388608f
        }
        format == 1 && bitsPerSample == 32 -> buffer.getInt(offset) / 2147483648f
        else -> 0f
    }

    private fun ByteBuffer.readFourCc(offset: Int): String =
        String(ByteArray(4) { get(offset + it) }, Charsets.US_ASCII)
}
