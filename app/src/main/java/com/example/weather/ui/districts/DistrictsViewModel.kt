package com.example.weather.ui.districts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.weather.WeatherApplication
import com.example.weather.domain.model.DistrictWeather
import com.example.weather.domain.model.UnitSettings
import com.example.weather.domain.repository.SettingsRepository
import com.example.weather.domain.repository.WeatherRepository
import com.example.weather.domain.util.ErrorKind
import com.example.weather.domain.util.errorOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Состояние экрана «погода по районам».
 * Районы приходят из Room (кэш), поэтому список отображается и без интернета.
 */
data class DistrictsUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val cityName: String = "",
    val districts: List<DistrictWeather> = emptyList(),
    val units: UnitSettings = UnitSettings(),
    val error: ErrorKind? = null,
) {
    val hasData: Boolean get() = districts.isNotEmpty()
}

sealed interface DistrictsEvent {
    data object Refresh : DistrictsEvent
    data object ErrorShown : DistrictsEvent
}

/**
 * ViewModel экрана районов.
 * Сетку точек загружает репозиторий: 9 координат уходят одним запросом к Open-Meteo.
 */
class DistrictsViewModel(
    private val cityId: Long,
    private val repository: WeatherRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DistrictsUiState())
    val state: StateFlow<DistrictsUiState> = _state.asStateFlow()

    init {
        // Три источника -> одно состояние: районы из Room, название города, единицы из DataStore
        viewModelScope.launch {
            combine(
                repository.observeDistricts(cityId),
                repository.observeDetails(cityId),
                settingsRepository.units,
            ) { districts, details, units ->
                Triple(districts, details?.city?.name.orEmpty(), units)
            }.collect { (districts, cityName, units) ->
                _state.update {
                    it.copy(
                        isLoading = false,
                        districts = districts,
                        cityName = cityName,
                        units = units,
                    )
                }
            }
        }
        refresh()
    }

    fun onEvent(event: DistrictsEvent) {
        when (event) {
            DistrictsEvent.Refresh -> refresh()
            DistrictsEvent.ErrorShown -> _state.update { it.copy(error = null) }
        }
    }

    private fun refresh() {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            val result = repository.refreshDistricts(cityId)
            _state.update {
                it.copy(
                    isRefreshing = false,
                    isLoading = false,
                    error = result.errorOrNull(),
                )
            }
        }
    }

    companion object {
        fun factory(cityId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as WeatherApplication
                DistrictsViewModel(
                    cityId = cityId,
                    repository = app.container.weatherRepository,
                    settingsRepository = app.container.settingsRepository,
                )
            }
        }
    }
}