package com.example.ashavaani.ui.settings

import androidx.lifecycle.ViewModel
import com.example.ashavaani.data.AppSettings
import com.example.ashavaani.data.SettingsRepository
import com.example.ashavaani.domain.AppLanguage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class SettingsViewModel(private val repository: SettingsRepository) : ViewModel() {

    private val _settings = MutableStateFlow(repository.load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun setLanguage(language: AppLanguage) {
        repository.setLanguage(language)
        _settings.update { it.copy(language = language) }
    }

    fun setVoiceSpeed(speed: Float) {
        val clamped = speed.coerceIn(
            SettingsRepository.MIN_VOICE_SPEED,
            SettingsRepository.MAX_VOICE_SPEED
        )
        repository.setVoiceSpeed(clamped)
        _settings.update { it.copy(voiceSpeed = clamped) }
    }

    fun setAmbulanceNumber(number: String) {
        val digits = number.filter(Char::isDigit)
        repository.setAmbulanceNumber(digits)
        _settings.update { it.copy(ambulanceNumber = digits) }
    }

    fun setAutoSpeak(enabled: Boolean) {
        repository.setAutoSpeak(enabled)
        _settings.update { it.copy(autoSpeak = enabled) }
    }
}
