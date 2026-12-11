package com.example.ashavaani.speech

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.ashavaani.data.SettingsRepository
import com.example.ashavaani.domain.AppLanguage
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Voice availability of the system TTS engine for the app language. */
enum class TtsState {
    INITIALIZING,
    READY,
    VOICE_MISSING,
    ERROR
}

/**
 * Wraps the on-device `android.speech.tts.TextToSpeech` engine. Android system TTS only:
 * offline (the app has no INTERNET permission) and never a cloud service.
 *
 * Created once in [com.example.ashavaani.AppContainer] and shut down with the app.
 */
class TtsSpeaker(context: Context) {

    private val appContext = context.applicationContext
    private val _state = MutableStateFlow(TtsState.INITIALIZING)
    val state: StateFlow<TtsState> = _state.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private var engine: TextToSpeech? = null
    private var rate = SettingsRepository.DEFAULT_VOICE_SPEED
    private var pending: PendingSpeech? = null
    private var utteranceCount = 0
    private var released = false

    init {
        engine = TextToSpeech(appContext) { status -> onInit(status) }
    }

    private fun onInit(status: Int) {
        val tts = engine ?: return
        if (released) return
        if (status != TextToSpeech.SUCCESS) {
            _state.value = TtsState.ERROR
            pending = null
            return
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
            }

            override fun onStop(utteranceId: String?, interrupted: Boolean) {
                _isSpeaking.value = false
            }
        })
        _state.value = TtsState.READY
        // A result screen may ask to speak before the engine finished starting.
        pending?.let { speak(it.text, it.language) }
        pending = null
    }

    /** Speaks [text] in the app language. Stops any running utterance first. */
    fun speak(text: String, language: AppLanguage) {
        val tts = engine
        when {
            released || tts == null || _state.value == TtsState.ERROR -> {
                pending = null
                return
            }
            _state.value == TtsState.INITIALIZING -> {
                pending = PendingSpeech(text, language)
                return
            }
        }
        tts.stop()
        _isSpeaking.value = false
        if (text.isBlank()) return

        val locale = localeFor(language)
        val availability = tts.setLanguage(locale)
        if (availability == TextToSpeech.LANG_MISSING_DATA ||
            availability == TextToSpeech.LANG_NOT_SUPPORTED
        ) {
            _state.value = TtsState.VOICE_MISSING
            return
        }
        // Prefer an installed (offline) voice over a network-only one.
        localVoice(tts, locale)?.let { voice -> tts.voice = voice }

        _state.value = TtsState.READY
        tts.setSpeechRate(rate)
        utteranceCount += 1
        val queued = tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_PREFIX + utteranceCount)
        if (queued != TextToSpeech.SUCCESS) {
            _state.value = TtsState.ERROR
            return
        }
        _isSpeaking.value = true
    }

    /** Stops speaking; used when leaving the result screen or tapping Listen again. */
    fun stop() {
        pending = null
        engine?.stop()
        _isSpeaking.value = false
    }

    /** Voice speed from Settings, 0.5x-1.5x. Takes effect on the current utterance too. */
    fun setSpeechRate(speed: Float) {
        rate = speed.coerceIn(SettingsRepository.MIN_VOICE_SPEED, SettingsRepository.MAX_VOICE_SPEED)
        engine?.setSpeechRate(rate)
    }

    fun shutdown() {
        released = true
        pending = null
        engine?.stop()
        engine?.shutdown()
        engine = null
        _isSpeaking.value = false
    }

    private fun localVoice(tts: TextToSpeech, locale: Locale) = runCatching {
        tts.voices
            ?.filter { it.locale.language == locale.language && !it.isNetworkConnectionRequired }
            ?.sortedByDescending { it.locale.country == locale.country }
            ?.firstOrNull()
    }.getOrNull()

    private data class PendingSpeech(val text: String, val language: AppLanguage)

    companion object {
        private const val UTTERANCE_PREFIX = "ashavaani-"
        private const val TTS_SETTINGS_ACTION = "com.android.settings.TTS_SETTINGS"

        fun localeFor(language: AppLanguage): Locale = when (language) {
            AppLanguage.MR -> Locale.forLanguageTag("mr-IN")
            AppLanguage.HI -> Locale.forLanguageTag("hi-IN")
            AppLanguage.EN -> Locale.forLanguageTag("en-IN")
        }

        /** Opens the system voice installer, falling back to the TTS settings page. */
        fun startVoiceInstall(context: Context) {
            val intents = listOf(
                Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
                Intent(TTS_SETTINGS_ACTION)
            )
            intents.forEach { intent ->
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(intent) }.isSuccess) return
            }
        }
    }
}
