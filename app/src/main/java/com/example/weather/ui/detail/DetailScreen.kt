package com.example.weather.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.weather.domain.model.City
import com.example.weather.domain.model.CurrentWeather
import com.example.weather.domain.model.DailyForecast
import com.example.weather.domain.model.HourlyForecast
import com.example.weather.domain.model.UnitSettings
import com.example.weather.ui.components.CacheBanner
import com.example.weather.ui.components.ErrorState
import com.example.weather.ui.components.LoadingSkeleton
import com.example.weather.ui.components.SectionCard
import com.example.weather.ui.components.StatItem
import com.example.weather.ui.components.StatsCard
import com.example.weather.ui.components.WeatherEmoji
import com.example.weather.ui.components.formatTemperature
import com.example.weather.ui.components.formatUpdatedAgo
import com.example.weather.ui.components.formatWind
import java.time.format.DateTimeFormatter
import java.util.Locale

private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

// Локаль нужна, чтобы день недели печатался по-русски: «пн, 9 дек»
private val dayFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEE, d MMM", Locale.forLanguageTag("ru"))

/**
 * Экран погоды города: текущая погода, почасовой прогноз, 7 дней, восход/закат
 * и переход на карту погоды по районам.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    cityId: Long,
    onBack: () -> Unit,
    onOpenDistricts: () -> Unit,
    viewModel: DetailViewModel = viewModel(factory = DetailViewModel.factory(cityId)),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(state.error) {
        val error = state.error ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message = error.userMessage)
        viewModel.onEvent(DetailEvent.ErrorShown)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = state.details?.city?.name ?: "Погода") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.onEvent(DetailEvent.Refresh) }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "Обновить")
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when {
                // Скелетон вместо пустого экрана на время первой загрузки
                state.isLoading -> LoadingSkeleton()

                // Данных нет вообще (первый запуск без сети) — предлагаем повторить
                state.details?.current == null -> ErrorState(
                    message = state.error?.userMessage
                        ?: "Данных пока нет. Проверьте соединение и попробуйте ещё раз.",
                    onRetry = { viewModel.onEvent(DetailEvent.Refresh) },
                )

                else -> PullToRefreshBox(
                    isRefreshing = state.isRefreshing,
                    onRefresh = { viewModel.onEvent(DetailEvent.Refresh) },
                    modifier = Modifier.fillMaxSize(),
                ) {
                    DetailContent(state = state, onOpenDistricts = onOpenDistricts)
                }
            }
        }
    }
}

/**
 * Содержимое экрана. Отдельная функция, чтобы DetailScreen оставался коротким
 * и его было легко читать (выделение мелких компонентов — требование по UI).
 */
@Composable
private fun DetailContent(
    state: DetailUiState,
    onOpenDistricts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val details = state.details ?: return
    val current = details.current ?: return
    val units = state.units

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.isStale) {
            item {
                val ago = formatUpdatedAgo(current.updatedAt)
                CacheBanner(text = "Нет сети — показаны сохранённые данные" + if (ago != null) " ($ago)" else "")
            }
        }

        item {
            CurrentWeatherCard(city = details.city, current = current, units = units)
        }

        item {
            // Влажность, ветер, осадки — три равные колонки в одной карточке
            StatsCard {
                StatItem(icon = "💧", label = "Влажность", value = "${current.humidity}%")
                StatItem(icon = "💨", label = "Ветер", value = formatWind(current.windSpeed, units.wind))
                StatItem(icon = "🌧", label = "Осадки", value = "${current.precipitation} мм")
            }
        }

        if (details.hourly.isNotEmpty()) {
            item {
                SectionCard(title = "Почасовой прогноз") {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        items(items = details.hourly) { hour ->
                            HourlyItem(hour = hour, units = units)
                        }
                    }
                }
            }
        }

        if (details.daily.isNotEmpty()) {
            item {
                SectionCard(title = "Прогноз на 7 дней") {
                    details.daily.forEach { day ->
                        DailyRow(day = day, units = units)
                    }
                }
            }
        }

        val today = details.daily.firstOrNull()
        if (today?.sunrise != null && today.sunset != null) {
            item {
                SectionCard(title = "Солнце") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatItem(
                            icon = "🌅",
                            label = "Восход",
                            value = today.sunrise.format(timeFormatter),
                        )
                        StatItem(
                            icon = "🌇",
                            label = "Закат",
                            value = today.sunset.format(timeFormatter),
                        )
                    }
                }
            }
        }

        item {
            FilledTonalButton(
                onClick = onOpenDistricts,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = "Погода по районам")
            }
        }
    }
}

/** Большая карточка с текущей погодой */
@Composable
private fun CurrentWeatherCard(
    city: City,
    current: CurrentWeather,
    units: UnitSettings,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = city.name,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            if (city.subtitle.isNotBlank()) {
                Text(
                    text = city.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = formatTemperature(current.temperature, units.temperature),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                WeatherEmoji(condition = current.condition, isDay = current.isDay, size = 52)
            }
            Text(
                text = current.condition.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                text = "Ощущается как ${formatTemperature(current.feelsLike, units.temperature)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            formatUpdatedAgo(current.updatedAt)?.let { ago ->
                Text(
                    text = "обновлено $ago",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
            }
        }
    }
}

/** Одна «плитка» почасового прогноза */
@Composable
private fun HourlyItem(hour: HourlyForecast, units: UnitSettings) {
    Column(
        // Фиксированные ширина и высота: все плитки в ряду выглядят одинаково
        modifier = Modifier
            .width(62.dp)
            .height(112.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = hour.time.format(timeFormatter), style = MaterialTheme.typography.labelSmall)
        // Простая эвристика дня/ночи для иконки: 6:00–20:59 считаем днём
        Text(text = hour.condition.icon(isDay = hour.time.hour in 6..20), fontSize = 20.sp)
        Text(
            text = formatTemperature(hour.temperature, units.temperature),
            style = MaterialTheme.typography.titleMedium,
        )
        // Строка осадков присутствует всегда, иначе плитки получаются разной высоты
        Text(
            text = hour.precipitationProbability?.takeIf { it > 0 }?.let { "$it%" } ?: "—",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Строка прогноза на один день: колонки фиксированной ширины, значения выровнены */
@Composable
private fun DailyRow(day: DailyForecast, units: UnitSettings) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = day.date.format(dayFormatter),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
            maxLines = 1,
        )
        Text(
            text = day.condition.icon(isDay = true),
            fontSize = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(28.dp),
        )
        Text(
            text = day.precipitationProbabilityMax?.takeIf { it > 0 }?.let { "$it%" } ?: "",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
            modifier = Modifier.width(38.dp),
            maxLines = 1,
        )
        Text(
            text = "${formatTemperature(day.temperatureMin, units.temperature)} … " +
                formatTemperature(day.temperatureMax, units.temperature),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.End,
            modifier = Modifier.width(108.dp),
            maxLines = 1,
        )
    }
}


