package com.example.weather.domain.repository

import com.example.weather.domain.model.TemperatureUnit
import com.example.weather.domain.model.UnitSettings
import com.example.weather.domain.model.WindSpeedUnit
import kotlinx.coroutines.flow.Flow

/**
 * Настройки пользователя (единицы измерения).
 * Хранятся в DataStore — это второй локальный источник данных в проекте.
 * UI подписывается на [units] и автоматически перерисовывается при изменении.
 */
interface SettingsRepository {
    val units: Flow<UnitSettings>
    suspend fun setTemperatureUnit(unit: TemperatureUnit)
    suspend fun setWindSpeedUnit(unit: WindSpeedUnit)
}
