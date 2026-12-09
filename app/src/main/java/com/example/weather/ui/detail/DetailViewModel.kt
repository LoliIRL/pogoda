package com.example.weather.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.weather.WeatherApplication
import com.example.weather.domain.model.UnitSettings
import com.example.weather.domain.model.WeatherDetails
import com.example.weather.domain.repository.SettingsRepository
import com.example.weather.domain.repository.WeatherRepository
import com.example.weather.domain.util.ApiResult
import com.example.weather.domain.util.ErrorKind
import com.example.weather.domain.util.errorOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Состояние экрана погоды города */
data class DetailUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val details: WeatherDetails? = null,
    val units: UnitSettings = UnitSettings(),
    val error: ErrorKind? = null,
    /** true -> показываем старые данные, потому что обновление не удалось */
    val isStale: Boolean = false,
)

sealed interface DetailEvent {
    data object Refresh : DetailEvent
    data object ErrorShown : DetailEvent
}

/**
 * ViewModel экрана погоды.
 * Данные приходят из Room через Flow (реактивно), а refreshWeather просит
 * репозиторий обновить кэш из сети.
 */
class DetailViewModel(
    private val cityId: Long,
    private val repository: WeatherRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(DetailUiState())
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    init {
        // Room + DataStore -> одно состояние экрана
        viewModelScope.launch {
            combine(repository.observeDetails(cityId), settingsRepository.units) { details, units ->
                details to units
            }.collect { (details, units) ->
                _state.update { current ->
                    current.copy(isLoading = false, details = details, units = units)
                }
            }
        }
        // force = false: если кэш свежий (моложе 15 минут), запроса в сеть не будет
        refresh(force = false)
    }

    fun onEvent(event: DetailEvent) {
        when (event) {
            DetailEvent.Refresh -> refresh(force = true)
            DetailEvent.ErrorShown -> _state.update { it.copy(error = null) }
        }
    }

    private fun refresh(force: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true) }
            val result = repository.refreshWeather(cityId = cityId, force = force)
            _state.update { current ->
                current.copy(
                    isRefreshing = false,
                    error = result.errorOrNull(),
                    // Данные есть, но обновить не удалось -> помечаем их как устаревшие
                    isStale = result is ApiResult.Failure && current.details?.current != null,
                )
            }
        }
    }

    companion object {
        /**
         * Фабрика с аргументом: cityId передаётся из навигации (типизированный маршрут),
         * а не хранится в глобальном состоянии.
         */
        fun factory(cityId: Long): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as WeatherApplication
                DetailViewModel(
                    cityId = cityId,
                    repository = app.container.weatherRepository,
                    settingsRepository = app.container.settingsRepository,
                )
            }
        }
    }
}
