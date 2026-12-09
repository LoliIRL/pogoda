package com.example.weather.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * Слой локальных данных (Room).
 *
 * Схема специально нормализована, а не «одна таблица с JSON»:
 *  - города хранятся отдельно (пользователь ими управляет);
 *  - для каждого города — одна строка текущей погоды, до 24 строк почасовой и 7 строк по дням;
 *  - точки карты погоды — отдельная таблица.
 *
 * Благодаря FK с onDelete = CASCADE удаление города автоматически чистит весь его кэш.
 */

@Entity(tableName = "cities")
data class CityEntity(
    @PrimaryKey val id: Long,          // id геокодера (GeoNames)
    val name: String,
    val country: String?,
    val region: String?,
    val latitude: Double,
    val longitude: Double,
    val timezone: String?,
    val addedAt: Long,
)

@Entity(
    tableName = "current_weather",
    foreignKeys = [
        ForeignKey(
            entity = CityEntity::class,
            parentColumns = ["id"],
            childColumns = ["cityId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("cityId")],
)
data class CurrentWeatherEntity(
    @PrimaryKey val cityId: Long,
    val temperature: Double,
    val feelsLike: Double,
    val humidity: Int,
    val windSpeed: Double,          // м/с
    val precipitation: Double,      // мм
    val weatherCode: Int,
    val isDay: Boolean,
    /**
     * Время загрузки данных. По нему считается «свежесть» кэша (TTL):
     * именно это поле обеспечивает логику «сначала кэш, потом сеть».
     */
    val updatedAt: Long,
)

@Entity(
    tableName = "hourly_forecast",
    primaryKeys = ["cityId", "time"],
    foreignKeys = [ForeignKey(entity = CityEntity::class, parentColumns = ["id"], childColumns = ["cityId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("cityId")],
)
data class HourlyForecastEntity(
    val cityId: Long,
    val time: String,               // ISO-локальное время города: "2026-12-09T18:00"
    val temperature: Double,
    val weatherCode: Int,
    val precipitationProbability: Int?,
)

@Entity(
    tableName = "daily_forecast",
    primaryKeys = ["cityId", "date"],
    foreignKeys = [ForeignKey(entity = CityEntity::class, parentColumns = ["id"], childColumns = ["cityId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("cityId")],
)
data class DailyForecastEntity(
    val cityId: Long,
    val date: String,               // "2026-12-09"
    val temperatureMax: Double,
    val temperatureMin: Double,
    val weatherCode: Int,
    val sunrise: String?,
    val sunset: String?,
    val precipitationProbabilityMax: Int?,
)

@Entity(
    tableName = "district_weather",
    primaryKeys = ["cityId", "rowIndex", "colIndex"],
    foreignKeys = [ForeignKey(entity = CityEntity::class, parentColumns = ["id"], childColumns = ["cityId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("cityId")],
)
data class DistrictWeatherEntity(
    val cityId: Long,
    val rowIndex: Int,
    val colIndex: Int,
    val latitude: Double,
    val longitude: Double,
    val temperature: Double,
    val weatherCode: Int,
    val updatedAt: Long,
)

/**
 * Город вместе с его текущей погодой — результат запроса с @Relation.
 * Нужен главному экрану: список городов с температурой одним запросом.
 */
data class CityWithCurrentWeather(
    @Embedded val city: CityEntity,
    @Relation(parentColumn = "id", entityColumn = "cityId")
    val current: CurrentWeatherEntity?,
)
