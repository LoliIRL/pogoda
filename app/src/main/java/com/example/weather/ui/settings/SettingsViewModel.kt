package com.example.weather.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.weather.WeatherApplication
import com.example.weather.domain.model.TemperatureUnit
import com.example.weather.domain.model.UnitSettings
import com.example.weather.domain.model.WindSpeedUnit
import com.example.weather.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Состояние экрана настроек */
data class SettingsUiState(
    val units: UnitSettings = UnitSettings(),
)

sealed interface SettingsEvent {
    data class TemperatureUnitChanged(val unit: TemperatureUnit) : SettingsEvent
    data class WindUnitChanged(val unit: WindSpeedUnit) : SettingsEvent
}

/**
 * ViewModel настроек.
 * Здесь Flow из DataStore превращается в StateFlow через stateIn:
 * подписка живёт, пока экран на экране (WhileSubscribed), и не течёт в фоне.
 */
class SettingsViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    val state: StateFlow<SettingsUiState> = settingsRepository.units
        .map { units -> SettingsUiState(units = units) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsUiState(),
        )

    fun onEvent(event: SettingsEvent) {
        viewModelScope.launch {
            when (event) {
                is SettingsEvent.TemperatureUnitChanged -> settingsRepository.setTemperatureUnit(event.unit)
                is SettingsEvent.WindUnitChanged -> settingsRepository.setWindSpeedUnit(event.unit)
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as WeatherApplication
                SettingsViewModel(settingsRepository = app.container.settingsRepository)
            }
        }
    }
}
