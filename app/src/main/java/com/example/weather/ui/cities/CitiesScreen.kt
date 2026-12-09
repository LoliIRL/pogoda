package com.example.weather.ui.cities

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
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
import com.example.weather.domain.model.CityWithWeather
import com.example.weather.domain.model.UnitSettings
import com.example.weather.ui.components.CacheBanner
import com.example.weather.ui.components.EmptyState
import com.example.weather.ui.components.ErrorState
import com.example.weather.ui.components.LoadingSkeleton
import com.example.weather.ui.components.formatTemperature
import com.example.weather.ui.components.formatUpdatedAgo

/**
 * Главный экран: список сохранённых городов.
 *
 * UI не делает запросов сам — он только:
 *  1) подписывается на state из ViewModel;
 *  2) отправляет события обратно во ViewModel через onEvent.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CitiesScreen(
    onCityClick: (Long) -> Unit,
    onAddCityClick: () -> Unit,
    onSettingsClick: () -> Unit,
    viewModel: CitiesViewModel = viewModel(factory = CitiesViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    // Ошибка показывается Snackbar-ом с кнопкой «Повторить» (текст берём из UiState)
    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = error.userMessage,
            actionLabel = "Повторить",
            withDismissAction = true,
        )
        viewModel.onEvent(CitiesEvent.ErrorShown)
        if (result == SnackbarResult.ActionPerformed) viewModel.onEvent(CitiesEvent.Refresh)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Мои города") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(imageVector = Icons.Filled.Settings, contentDescription = "Настройки")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddCityClick,
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                text = { Text(text = "Город") },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when {
                state.isLoading -> LoadingSkeleton()

                state.cities.isEmpty() && state.error != null -> ErrorState(
                    message = state.error?.userMessage.orEmpty(),
                    onRetry = { viewModel.onEvent(CitiesEvent.Refresh) },
                )

                state.isEmpty -> EmptyState(
                    icon = "🌍",
                    title = "Пока нет городов",
                    message = "Добавьте город, чтобы увидеть погоду. Данные сохранятся в базе и будут доступны без интернета.",
                    actionText = "Добавить город",
                    onAction = onAddCityClick,
                )

                else -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { viewModel.onEvent(CitiesEvent.Refresh) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.isOffline) {
                            item {
                                CacheBanner(text = "Нет сети — показаны сохранённые данные")
                            }
                        }
                        items(items = state.cities, key = { it.city.id }) { item ->
                            CityCard(
                                item = item,
                                units = state.units,
                                onClick = { onCityClick(item.city.id) },
                                onDelete = { viewModel.onEvent(CitiesEvent.DeleteCity(item.city.id)) },
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Карточка одного города в списке */
@Composable
private fun CityCard(
    item: CityWithWeather,
    units: UnitSettings,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = item.condition?.icon(isDay = true) ?: "❔",
                fontSize = 30.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(38.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.city.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                )
                if (item.city.subtitle.isNotBlank()) {
                    Text(
                        text = item.city.subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = item.condition?.label ?: "Нет данных",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                formatUpdatedAgo(item.updatedAt)?.let { ago ->
                    Text(
                        text = "обновлено $ago",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = item.temperature?.let { formatTemperature(it, units.temperature) } ?: "—",
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.End,
                modifier = Modifier.width(72.dp),
            )

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Удалить город",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

