package com.example.weather.data.mapper

import com.example.weather.data.local.CityEntity
import com.example.weather.data.local.CityWithCurrentWeather
import com.example.weather.data.local.CurrentWeatherEntity
import com.example.weather.data.local.DailyForecastEntity
import com.example.weather.data.local.DistrictWeatherEntity
import com.example.weather.data.local.HourlyForecastEntity
import com.example.weather.data.remote.dto.DailyDto
import com.example.weather.data.remote.dto.ForecastResponseDto
import com.example.weather.data.remote.dto.GeoLocationDto
import com.example.weather.data.remote.dto.HourlyDto
import com.example.weather.domain.model.City
import com.example.weather.domain.model.CityWithWeather
import com.example.weather.domain.model.CurrentWeather
import com.example.weather.domain.model.DailyForecast
import com.example.weather.domain.model.DistrictWeather
import com.example.weather.domain.model.HourlyForecast
import com.example.weather.domain.model.WeatherCondition
import com.example.weather.domain.model.districtName
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * МАППЕРЫ — то, что соединяет три модели данных:
 * DTO (JSON) -> Entity (Room) -> Domain (модели для UI).
 *
 * Отдельный файл нужен, чтобы конвертация не расползалась по репозиторию.
 */

/** Готовый к записи в базу прогноз (три таблицы сразу) */
data class CachedForecast(
    val current: CurrentWeatherEntity,
    val hourly: List<HourlyForecastEntity>,
    val daily: List<DailyForecastEntity>,
)

// ---------- DTO -> Entity ----------

/**
 * Превращает ответ API в сущности для Room.
 * @param now текущее локальное время города: прошедшие часы в кэш не пишем.
 * @param fetchedAt метка времени загрузки — по ней работает TTL кэша.
 * @return null, если в ответе нет блока current (тогда кэшировать нечего).
 */
fun ForecastResponseDto.toCache(cityId: Long, now: LocalDateTime, fetchedAt: Long): CachedForecast? {
    val currentDto = current ?: return null

    val currentEntity = CurrentWeatherEntity(
        cityId = cityId,
        temperature = currentDto.temperature ?: 0.0,
        feelsLike = currentDto.apparentTemperature ?: currentDto.temperature ?: 0.0,
        humidity = currentDto.humidity ?: 0,
        windSpeed = currentDto.windSpeed ?: 0.0,
        precipitation = currentDto.precipitation ?: 0.0,
        weatherCode = currentDto.weatherCode ?: 0,
        isDay = (currentDto.isDay ?: 1) == 1,
        updatedAt = fetchedAt,
    )

    return CachedForecast(
        current = currentEntity,
        hourly = hourly.toEntities(cityId, now),
        daily = daily.toEntities(cityId),
    )
}

/**
 * Почасовой прогноз. Массивы time/temperature/weather_code идут параллельно,
 * поэтому берём значения по одному индексу (частая ошибка — перепутать порядок).
 */
private fun HourlyDto?.toEntities(cityId: Long, now: LocalDateTime): List<HourlyForecastEntity> {
    val times = this?.time.orEmpty()
    return times.indices.mapNotNull { index ->
        val temperature = this?.temperature?.getOrNull(index) ?: return@mapNotNull null
        val time = runCatching { LocalDateTime.parse(times[index]) }.getOrNull() ?: return@mapNotNull null
        if (time.isBefore(now)) return@mapNotNull null    // прошедшие часы не нужны
        HourlyForecastEntity(
            cityId = cityId,
            time = time.toString(),
            temperature = temperature,
            weatherCode = this?.weatherCode?.getOrNull(index) ?: 0,
            precipitationProbability = this?.precipitationProbability?.getOrNull(index),
        )
    }.take(24)
}

/** Прогноз по дням — та же логика «параллельных массивов» */
private fun DailyDto?.toEntities(cityId: Long): List<DailyForecastEntity> {
    val dates = this?.time.orEmpty()
    return dates.indices.mapNotNull { index ->
        val max = this?.temperatureMax?.getOrNull(index) ?: return@mapNotNull null
        DailyForecastEntity(
            cityId = cityId,
            date = dates[index],
            temperatureMax = max,
            temperatureMin = this?.temperatureMin?.getOrNull(index) ?: max,
            weatherCode = this?.weatherCode?.getOrNull(index) ?: 0,
            sunrise = this?.sunrise?.getOrNull(index),
            sunset = this?.sunset?.getOrNull(index),
            precipitationProbabilityMax = this?.precipitationProbabilityMax?.getOrNull(index),
        )
    }.take(7)
}

// ---------- DTO -> Domain ----------

fun GeoLocationDto.toDomain(): City = City(
    id = id,
    name = name,
    country = country,
    region = admin1,
    latitude = latitude,
    longitude = longitude,
    timezone = timezone,
)

// ---------- Domain <-> Entity ----------

fun City.toEntity(): CityEntity = CityEntity(
    id = id,
    name = name,
    country = country,
    region = region,
    latitude = latitude,
    longitude = longitude,
    timezone = timezone,
    addedAt = System.currentTimeMillis(),
)

fun CityEntity.toDomain(): City = City(
    id = id,
    name = name,
    country = country,
    region = region,
    latitude = latitude,
    longitude = longitude,
    timezone = timezone,
)

// ---------- Entity -> Domain ----------

fun CurrentWeatherEntity.toDomain(): CurrentWeather = CurrentWeather(
    temperature = temperature,
    feelsLike = feelsLike,
    humidity = humidity,
    windSpeed = windSpeed,
    precipitation = precipitation,
    condition = WeatherCondition.fromCode(weatherCode),
    isDay = isDay,
    updatedAt = updatedAt,
)

fun HourlyForecastEntity.toDomain(): HourlyForecast = HourlyForecast(
    // В базе хранится локальное время города без часового пояса — парсим как LocalDateTime
    time = runCatching { LocalDateTime.parse(time) }.getOrDefault(LocalDateTime.MIN),
    temperature = temperature,
    condition = WeatherCondition.fromCode(weatherCode),
    precipitationProbability = precipitationProbability,
)

fun DailyForecastEntity.toDomain(): DailyForecast = DailyForecast(
    date = runCatching { LocalDate.parse(date) }.getOrDefault(LocalDate.MIN),
    temperatureMax = temperatureMax,
    temperatureMin = temperatureMin,
    condition = WeatherCondition.fromCode(weatherCode),
    sunrise = sunrise?.let { value -> runCatching { LocalTime.parse(value) }.getOrNull() },
    sunset = sunset?.let { value -> runCatching { LocalTime.parse(value) }.getOrNull() },
    precipitationProbabilityMax = precipitationProbabilityMax,
)

fun CityWithCurrentWeather.toDomain(): CityWithWeather = CityWithWeather(
    city = city.toDomain(),
    temperature = current?.temperature,
    condition = current?.let { WeatherCondition.fromCode(it.weatherCode) },
    updatedAt = current?.updatedAt,
)

fun DistrictWeatherEntity.toDomain(): DistrictWeather = DistrictWeather(
    row = rowIndex,
    col = colIndex,
    // Название района вычисляем из позиции в сетке: «Северный», «Центр», «Юго-восточный»...
    name = districtName(row = rowIndex, col = colIndex),
    latitude = latitude,
    longitude = longitude,
    temperature = temperature,
    condition = WeatherCondition.fromCode(weatherCode),
)
