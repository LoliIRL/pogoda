package com.example.weather.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.weather.domain.model.TemperatureUnit
import com.example.weather.domain.model.UnitSettings
import com.example.weather.domain.model.WindSpeedUnit
import com.example.weather.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Настройки на DataStore (второй локальный источник данных в проекте).
 * В отличие от Room здесь не таблицы, а key-value хранилище — для пары настроек этого достаточно.
 *
 * Делегат DataStore обязан быть объявлен на верхнем уровне файла — это требование библиотеки.
 */
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepositoryImpl(private val context: Context) : SettingsRepository {

    private object Keys {
        val TEMPERATURE_UNIT = stringPreferencesKey("temperature_unit")
        val WIND_SPEED_UNIT = stringPreferencesKey("wind_speed_unit")
    }

    override val units: Flow<UnitSettings> = context.settingsDataStore.data.map { preferences ->
        UnitSettings(
            // runCatching защищает от «мусора» в настройках: неизвестное значение -> значение по умолчанию
            temperature = preferences[Keys.TEMPERATURE_UNIT]
                ?.let { name -> runCatching { TemperatureUnit.valueOf(name) }.getOrNull() }
                ?: TemperatureUnit.CELSIUS,
            wind = preferences[Keys.WIND_SPEED_UNIT]
                ?.let { name -> runCatching { WindSpeedUnit.valueOf(name) }.getOrNull() }
                ?: WindSpeedUnit.METERS_PER_SECOND,
        )
    }

    override suspend fun setTemperatureUnit(unit: TemperatureUnit) {
        context.settingsDataStore.edit { preferences -> preferences[Keys.TEMPERATURE_UNIT] = unit.name }
    }

    override suspend fun setWindSpeedUnit(unit: WindSpeedUnit) {
        context.settingsDataStore.edit { preferences -> preferences[Keys.WIND_SPEED_UNIT] = unit.name }
    }
}
