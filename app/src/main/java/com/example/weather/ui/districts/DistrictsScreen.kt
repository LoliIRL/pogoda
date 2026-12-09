package com.example.weather.ui.districts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.weather.domain.model.DistrictWeather
import com.example.weather.domain.model.UnitSettings
import com.example.weather.ui.components.CacheBanner
import com.example.weather.ui.components.ErrorState
import com.example.weather.ui.components.LoadingSkeleton
import com.example.weather.ui.components.formatTemperature

/**
 * ЭКРАН «ПОГОДА ПО РАЙОНАМ».
 *
 * Простой список: название района + температура.
 * Районы — это 9 точек сетки вокруг центра города (север/центр/юг × запад/центр/восток),
 * загружаются одним запросом к Open-Meteo и кэшируются в Room.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DistrictsScreen(
    cityId: Long,
    onBack: () -> Unit,
    viewModel: DistrictsViewModel = viewModel(factory = DistrictsViewModel.factory(cityId)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = error.userMessage)
        viewModel.onEvent(DistrictsEvent.ErrorShown)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Погода по районам") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.onEvent(DistrictsEvent.Refresh) }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Обновить")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when {
                state.isLoading -> LoadingSkeleton()

                !state.hasData -> ErrorState(
                    message = state.error?.userMessage ?: "Не удалось получить данные по районам.",
                    onRetry = { viewModel.onEvent(DistrictsEvent.Refresh) },
                )

                else -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { viewModel.onEvent(DistrictsEvent.Refresh) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    DistrictsList(state = state)
                }
            }
        }
    }
}

/** Список районов */
@Composable
private fun DistrictsList(state: DistrictsUiState) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(text = state.cityName, style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Девять районов вокруг центра города. " +
                        "Температура текущая, по данным Open-Meteo.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        items(items = state.districts, key = { "${it.row}-${it.col}" }) { district ->
            DistrictRow(district = district, units = state.units)
        }

        if (state.error != null) {
            item { CacheBanner(text = "Нет сети — показаны сохранённые данные") }
        }
    }
}

/**
 * Строка района: название + состояние + температура.
 * Колонки фиксированной ширины, поэтому значения во всех строках выровнены.
 */
@Composable
private fun DistrictRow(district: DistrictWeather, units: UnitSettings) {
    val isCenter = district.name == "Центр"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isCenter) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = district.name, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = district.condition.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = district.condition.icon(isDay = true),
                fontSize = 20.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(32.dp),
            )
            Text(
                text = formatTemperature(district.temperature, units.temperature),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.End,
                modifier = Modifier.width(64.dp),
            )
        }
    }
}