package com.example.ashavaani.speech

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat

/** Outcome of one recording pass. [Success.pcm] is 16 kHz mono float PCM for WhisperJni. */
sealed interface RecordingResult {
    data class Success(val pcm: FloatArray, val durationMs: Long) : RecordingResult
    data object NoSpeech : RecordingResult
    data object PermissionRequired : RecordingResult
    data class Failure(val message: String) : RecordingResult
}

/**
 * Records 16 kHz mono PCM16 with [AudioRecord] for at most [maxDurationMs].
 *
 * [record] blocks the calling thread (call it from Dispatchers.IO), so it is never on the main
 * thread. [stop] may be called from the main thread; the recording loop ends at the next buffer.
 * The [AudioRecord] is released on every path (normal stop, error, exception) and no model or
 * file is written: the samples are returned in memory.
 */
class AudioRecorder(
    private val context: Context,
    private val sampleRate: Int = SAMPLE_RATE,
    private val maxDurationMs: Int = MAX_DURATION_MS
) {

    @Volatile
    private var stopRequested = false

    @Volatile
    private var activeRecord: AudioRecord? = null

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    /** Asks a running [record] to stop at the next read. Safe from any thread, no-op if idle. */
    fun stop() {
        stopRequested = true
        runCatching { activeRecord?.stop() }
    }

    /** Blocking recording pass. Use `withContext(Dispatchers.IO) { record() }`. */
    fun record(): RecordingResult {
        if (!hasPermission()) return RecordingResult.PermissionRequired

        val minBufferBytes = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufferBytes <= 0) {
            return RecordingResult.Failure("AudioRecord is not available (buffer $minBufferBytes)")
        }
        val bufferBytes = maxOf(minBufferBytes, sampleRate / 5 * BYTES_PER_SAMPLE)

        val audioRecord = runCatching {
            AudioRecord.Builder()
                .setAudioSource(MediaRecorder.AudioSource.VOICE_RECOGNITION)
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .build()
        }.getOrNull() ?: return RecordingResult.Failure("AudioRecord could not be created")

        if (audioRecord.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { audioRecord.release() }
            return RecordingResult.Failure("AudioRecord could not be initialised")
        }

        stopRequested = false
        activeRecord = audioRecord
        val totalSamples = sampleRate * maxDurationMs / 1000
        val chunk = ShortArray(bufferBytes / BYTES_PER_SAMPLE)
        val collected = ShortArray(totalSamples)
        var count = 0
        var failure: String? = null

        try {
            audioRecord.startRecording()
            if (audioRecord.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                failure = "Microphone could not start recording"
            }
            while (failure == null && !stopRequested && count < totalSamples) {
                val want = minOf(chunk.size, totalSamples - count)
                val read = audioRecord.read(chunk, 0, want)
                when {
                    read > 0 -> {
                        System.arraycopy(chunk, 0, collected, count, read)
                        count += read
                    }

                    read == 0 -> Unit
                    stopRequested -> break
                    read == AudioRecord.ERROR_DEAD_OBJECT -> {
                        failure = "Audio device was lost"
                    }

                    else -> failure = "Microphone read failed ($read)"
                }
            }
        } catch (error: Throwable) {
            failure = error.message ?: error.javaClass.simpleName
        } finally {
            activeRecord = null
            runCatching { audioRecord.stop() }
            runCatching { audioRecord.release() }
        }

        failure?.let { return RecordingResult.Failure(it) }
        if (count == 0) return RecordingResult.Failure("No audio was captured")

        val pcm = SpeechEnergy.pcm16ToFloat(collected, count)
        if (SpeechEnergy.isSilent(pcm)) return RecordingResult.NoSpeech
        return RecordingResult.Success(pcm, count * 1000L / sampleRate)
    }

    companion object {
        const val SAMPLE_RATE = 16_000
        const val MAX_DURATION_MS = 30_000
        private const val BYTES_PER_SAMPLE = 2
    }
}
