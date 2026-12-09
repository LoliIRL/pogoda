package com.example.weather.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.weather.domain.model.TemperatureUnit
import com.example.weather.domain.model.WindSpeedUnit
import com.example.weather.ui.components.SectionCard

/**
 * Экран настроек.
 * Единицы измерения хранятся в DataStore, поэтому выбор сохраняется
 * между запусками приложения (это второй локальный источник данных).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Настройки") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Назад")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionCard(title = "Температура") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TemperatureUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = state.units.temperature == unit,
                            onClick = {
                                viewModel.onEvent(SettingsEvent.TemperatureUnitChanged(unit))
                            },
                            label = { Text(text = unit.symbol) },
                        )
                    }
                }
            }

            SectionCard(title = "Скорость ветра") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WindSpeedUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = state.units.wind == unit,
                            onClick = { viewModel.onEvent(SettingsEvent.WindUnitChanged(unit)) },
                            label = { Text(text = unit.symbol) },
                        )
                    }
                }
            }

            SectionCard(title = "О приложении") {
                Text(
                    text = "Данные: Open-Meteo (бесплатно, без API-ключа). " +
                        "Погода кэшируется в локальной базе на 15 минут, поэтому " +
                        "приложение работает и без интернета — показываются последние загруженные данные.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Погода по районам — список из девяти районов " +
                        "вокруг центра города: название и текущая температура.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
