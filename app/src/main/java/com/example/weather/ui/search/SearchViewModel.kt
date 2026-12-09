package com.example.weather.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.weather.WeatherApplication
import com.example.weather.domain.model.City
import com.example.weather.domain.repository.WeatherRepository
import com.example.weather.domain.util.ApiResult
import com.example.weather.domain.util.ErrorKind
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Состояние экрана поиска */
data class SearchUiState(
    val query: String = "",
    val isLoading: Boolean = false,
    val results: List<City> = emptyList(),
    val isSaving: Boolean = false,
    val error: ErrorKind? = null,
    val emptyResults: Boolean = false,
    /** Не null -> UI выполняет переход на экран погоды (одноразовое событие через состояние) */
    val addedCityId: Long? = null,
) {
    /** Геокодер не ищет по 1 символу — подсказываем это в UI */
    val canSearch: Boolean get() = query.trim().length >= MIN_QUERY_LENGTH

    companion object {
        const val MIN_QUERY_LENGTH = 2
    }
}

/** События экрана поиска */
sealed interface SearchEvent {
    data class QueryChanged(val value: String) : SearchEvent
    data class CitySelected(val city: City) : SearchEvent
    data object ErrorShown : SearchEvent
}

/**
 * ViewModel поиска города.
 *
 * Debounce сделан через Job: на каждую введённую букву мы отменяем предыдущий
 * поиск и запускаем новый только через 400 мс. Так приложение не «заваливает»
 * геокодер запросами и не зависает.
 */
class SearchViewModel(
    private val repository: WeatherRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    fun onEvent(event: SearchEvent) {
        when (event) {
            is SearchEvent.QueryChanged -> onQueryChanged(event.value)
            is SearchEvent.CitySelected -> addCity(event.city)
            SearchEvent.ErrorShown -> _state.update { it.copy(error = null) }
        }
    }

    private fun onQueryChanged(value: String) {
        _state.update { it.copy(query = value, error = null, emptyResults = false) }
        searchJob?.cancel()

        val query = value.trim()
        if (query.length < SearchUiState.MIN_QUERY_LENGTH) {
            _state.update { it.copy(results = emptyList(), isLoading = false) }
            return
        }

        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            _state.update { it.copy(isLoading = true) }
            try {
                when (val result = repository.searchCities(query)) {
                    is ApiResult.Success -> _state.update {
                        it.copy(
                            isLoading = false,
                            results = result.data,
                            emptyResults = result.data.isEmpty(),
                        )
                    }

                    is ApiResult.Failure -> _state.update {
                        it.copy(isLoading = false, results = emptyList(), error = result.kind)
                    }
                }
            } finally {
                // Сбрасываем индикатор даже если корутину отменили (например, очистили ViewModel)
                _state.update { it.copy(isLoading = false) }
            }
        }
    }

    private fun addCity(city: City) {
        viewModelScope.launch {
            _state.update { it.copy(isSaving = true) }
            // Город сохраняется в Room в любом случае, поэтому переход выполняем
            // даже если не удалось сразу загрузить погоду (тогда сработает кэш/офлайн-режим)
            repository.addCity(city)
            _state.update { it.copy(isSaving = false, addedCityId = city.id) }
        }
    }

    companion object {
        private const val SEARCH_DEBOUNCE_MS = 400L

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as WeatherApplication
                SearchViewModel(repository = app.container.weatherRepository)
            }
        }
    }
}
