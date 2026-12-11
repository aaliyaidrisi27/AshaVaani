package com.example.ashavaani.speech

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.example.ashavaani.domain.AppLanguage
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Android SpeechRecognizer STT. Temporary until whisper.cpp lands (Stage 3b).
 *
 * Rules (docs/DECISIONS.md):
 * - API 31+: on-device recognizer only (`createOnDeviceSpeechRecognizer`);
 * - API 26-30: system `createSpeechRecognizer` fallback (via [SpeechRecognizerCompat], so no
 *   API 31 method reference is loaded or verified on older devices);
 * - `EXTRA_PREFER_OFFLINE` is still set as a belt-and-braces guard;
 * - a missing language model becomes an explicit [SttEvent.LanguageUnavailable].
 */
class AndroidSttEngine(context: Context) : SttEngine {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var recognizer: SpeechRecognizer? = null

    override fun isAvailable(): Boolean = SpeechRecognizerCompat.isAvailable(appContext)

    override fun listen(language: AppLanguage): Flow<SttEvent> = callbackFlow {
        if (!isAvailable()) {
            trySend(SttEvent.EngineUnavailable)
            close()
            return@callbackFlow
        }
        if (!hasRecordPermission()) {
            trySend(SttEvent.PermissionDenied)
            close()
            return@callbackFlow
        }

        // SpeechRecognizer must be created and driven on the main thread.
        val created = CompletableDeferred<SpeechRecognizer?>()
        mainHandler.post {
            val instance = SpeechRecognizerCompat.create(appContext)?.also {
                recognizer = it
            }
            created.complete(instance)
        }
        val speech = created.await()
        if (speech == null) {
            trySend(SttEvent.EngineUnavailable)
            close()
            return@callbackFlow
        }

        speech.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) = Unit
            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onEvent(eventType: Int, params: Bundle?) = Unit

            override fun onPartialResults(partialResults: Bundle?) {
                partialResults.firstResult()?.let { trySend(SttEvent.Partial(it)) }
            }

            override fun onResults(results: Bundle?) {
                val text = results.firstResult()
                if (text.isNullOrBlank()) {
                    trySend(SttEvent.NoSpeech)
                } else {
                    trySend(SttEvent.Final(text))
                }
                close()
            }

            override fun onError(error: Int) {
                trySend(
                    when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SttEvent.PermissionDenied
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT,
                        SpeechRecognizer.ERROR_CLIENT -> SttEvent.NoSpeech
                        SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE,
                        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED -> SttEvent.LanguageUnavailable
                        else -> SttEvent.Error
                    }
                )
                close()
            }
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.sttLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        val started = AtomicBoolean(false)
        mainHandler.post {
            if (started.compareAndSet(false, true)) {
                runCatching { speech.startListening(intent) }
                    .onFailure {
                        trySend(SttEvent.EngineUnavailable)
                        close()
                    }
            }
        }

        awaitClose {
            mainHandler.post {
                runCatching { speech.destroy() }
                if (recognizer === speech) recognizer = null
            }
        }
    }

    override fun stop() {
        mainHandler.post { runCatching { recognizer?.stopListening() } }
    }

    override fun release() {
        mainHandler.post {
            runCatching { recognizer?.destroy() }
            recognizer = null
        }
    }

    private fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

    private fun Bundle?.firstResult(): String? =
        this?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
}
