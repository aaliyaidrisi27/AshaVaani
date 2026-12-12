package com.example.ashavaani.speech.whisper

import androidx.annotation.Keep

/**
 * Stage 3b-1 JNI surface (libashavaani_whisper.so). Mirrors app/src/main/cpp/whisper_jni.cpp.
 * The object is kept from R8 so the native symbol names stay stable.
 */
@Keep
object WhisperJni {

    /** False on ABIs without the library (only arm64-v8a is built) or if loading failed. */
    val loaded: Boolean = runCatching {
        System.loadLibrary("ashavaani_whisper")
    }.isSuccess

    /** Loads a ggml model from an absolute file path. Returns 0 on failure. */
    external fun loadModel(modelPath: String): Long

    /**
     * Transcribes 16 kHz mono float PCM. [language] must be "mr", "hi" or "en";
     * [threads] is clamped to 1..8 by the native side. Returns "" on failure.
     */
    external fun transcribe(handle: Long, pcm: FloatArray, language: String, threads: Int): String

    /**
     * Same as [transcribe] plus an initial prompt (Stage 3b: Devanagari script nudge).
     * An empty [prompt] behaves exactly like [transcribe].
     */
    external fun transcribeWithPrompt(
        handle: Long,
        pcm: FloatArray,
        language: String,
        threads: Int,
        prompt: String
    ): String

    /** Frees the model. Safe with 0. */
    external fun freeModel(handle: Long)
}
