package com.example.ashavaani.data

import android.content.Context
import com.example.ashavaani.domain.AppLanguage
import java.util.Locale

/** App settings: language, voice speed and the (optional) ambulance number. */
data class AppSettings(
    val language: AppLanguage,
    val voiceSpeed: Float = 1.0f,
    val ambulanceNumber: String = "",
    val autoSpeak: Boolean = true
)

/**
 * SharedPreferences-backed settings. Local only; nothing leaves the device.
 * DataStore was not added: one dependency less (see docs/DECISIONS.md).
 */
class SettingsRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppSettings {
        val defaultLanguage = AppLanguage.fromDeviceLanguage(Locale.getDefault().language)
        val language = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, null)) ?: defaultLanguage
        return AppSettings(
            language = language,
            voiceSpeed = prefs.getFloat(KEY_VOICE_SPEED, DEFAULT_VOICE_SPEED),
            ambulanceNumber = prefs.getString(KEY_AMBULANCE_NUMBER, "").orEmpty(),
            autoSpeak = prefs.getBoolean(KEY_AUTO_SPEAK, DEFAULT_AUTO_SPEAK)
        )
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, language.code).apply()
    }

    fun setVoiceSpeed(speed: Float) {
        prefs.edit().putFloat(KEY_VOICE_SPEED, speed).apply()
    }

    fun setAmbulanceNumber(number: String) {
        prefs.edit().putString(KEY_AMBULANCE_NUMBER, number).apply()
    }

    fun setAutoSpeak(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_SPEAK, enabled).apply()
    }

    companion object {
        private const val PREFS_NAME = "ashavaani_settings"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_VOICE_SPEED = "voice_speed"
        private const val KEY_AMBULANCE_NUMBER = "ambulance_number"
        private const val KEY_AUTO_SPEAK = "auto_speak"
        const val DEFAULT_VOICE_SPEED = 1.0f
        const val DEFAULT_AUTO_SPEAK = true
        const val MIN_VOICE_SPEED = 0.5f
        const val MAX_VOICE_SPEED = 1.5f
    }
}
