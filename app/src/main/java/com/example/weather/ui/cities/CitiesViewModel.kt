package com.example.weather.ui.cities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.weather.WeatherApplication
import com.example.weather.domain.model.CityWithWeather
import com.example.weather.domain.model.UnitSettings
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

/**
 * Состояние экрана «Мои города».
 * По требованиям — именно data class, а UI рисуется только по этим данным.
 */
data class CitiesUiState(
    val isLoading: Boolean = true,
    val isRefreshing: Boolean = false,
    val cities: List<CityWithWeather> = emptyList(),
    val units: UnitSettings = UnitSettings(),
    val error: ErrorKind? = null,
    val isOffline: Boolean = false,
) {
    /** Пустое состояние: не загрузка, нет ошибки и нет городов */
    val isEmpty: Boolean get() = !isLoading && cities.isEmpty() && error == null
}

/** События от UI. Клики и жесты не вызывают логику напрямую — только через onEvent */
sealed interface CitiesEvent {
    data object Refresh : CitiesEvent
    data class DeleteCity(val cityId: Long) : CitiesEvent
    data object ErrorShown : CitiesEvent
}

/**
 * ViewModel главного экрана.
 *
 * Что здесь есть по требованиям:
 *  - работа только с репозиторием (ни Retrofit, ни Room);
 *  - StateFlow как единственный источник состояния для UI;
 *  - все долгие операции в viewModelScope (автоматически отменяются при очистке ViewModel).
 */
class CitiesViewModel(
    private val repository: WeatherRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(CitiesUiState())
    val state: StateFlow<CitiesUiState> = _state.asStateFlow()

    init {
        // Реактивно подписываемся на Room и DataStore: изменилась база — обновился экран
        viewModelScope.launch {
            combine(repository.observeCities(), settingsRepository.units) { cities, units ->
                cities to units
            }.collect { (cities, units) ->
                _state.update { current ->
                    current.copy(isLoading = false, cities = cities, units = units)
                }
            }
        }
        // При открытии экрана обновляем только протухший кэш (force = false)
        refresh(force = false)
    }

    fun onEvent(event: CitiesEvent) {
        when (event) {
            CitiesEvent.Refresh -> refresh(force = true)
            is CitiesEvent.DeleteCity -> deleteCity(event.cityId)
            CitiesEvent.ErrorShown -> _state.update { it.copy(error = null) }
        }
    }

    /** Обновление всех городов. force = true — по свайпу, force = false — при открытии */
    private fun refresh(force: Boolean) {
        viewModelScope.launch {
            _state.update { it.copy(isRefreshing = force) }
            val result = repository.refreshAll(force)
            _state.update { current ->
                current.copy(
                    isRefreshing = false,
                    error = result.errorOrNull(),
                    // Ошибка сети не стирает данные: экран покажет кэш + пометку об офлайне
                    isOffline = result is ApiResult.Failure && current.cities.isNotEmpty(),
                )
            }
        }
    }

    private fun deleteCity(cityId: Long) {
        viewModelScope.launch {
            repository.removeCity(cityId)
        }
    }

    companion object {
        /** Фабрика ViewModel: берём зависимости из AppContainer (ручной DI) */
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as WeatherApplication
                CitiesViewModel(
                    repository = app.container.weatherRepository,
                    settingsRepository = app.container.settingsRepository,
                )
            }
        }
    }
}
