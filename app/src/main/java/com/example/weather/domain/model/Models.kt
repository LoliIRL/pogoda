package com.example.weather.domain.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/**
 * ДОМЕННЫЙ СЛОЙ.
 *
 * Здесь лежат модели, которыми пользуются ViewModel и UI.
 * В этих моделях нет ни DTO из Retrofit, ни Entity из Room — слои не «протекают» друг в друга.
 * Благодаря этому можно поменять API или базу, не трогая экраны.
 */

/**
 * Состояние погоды по коду WMO (Open-Meteo возвращает просто число).
 * Иконки сделаны эмодзи — так проект не тянет лишних зависимостей и картинок.
 */
enum class WeatherCondition(
    val label: String,
    private val dayIcon: String,
    private val nightIcon: String,
) {
    // Эмодзи взяты из самого распространённого набора: редкие символы
    // на части устройств рисуются квадратиком, поэтому набор сокращён.
    CLEAR("Ясно", "☀️", "🌙"),
    MAINLY_CLEAR("Преимущественно ясно", "🌤️", "🌙"),
    PARTLY_CLOUDY("Переменная облачность", "⛅", "☁️"),
    OVERCAST("Пасмурно", "☁️", "☁️"),
    FOG("Туман", "🌫️", "🌫️"),
    DRIZZLE("Морось", "🌧️", "🌧️"),
    FREEZING_DRIZZLE("Ледяная морось", "🌧️", "🌧️"),
    RAIN("Дождь", "🌧️", "🌧️"),
    FREEZING_RAIN("Ледяной дождь", "🌧️", "🌧️"),
    SNOW("Снег", "❄️", "❄️"),
    SNOW_GRAINS("Снежная крупа", "❄️", "❄️"),
    RAIN_SHOWERS("Ливень", "🌧️", "🌧️"),
    SNOW_SHOWERS("Снегопад", "❄️", "❄️"),
    THUNDERSTORM("Гроза", "⛈️", "⛈️"),
    THUNDERSTORM_HAIL("Гроза с градом", "⛈️", "⛈️"),
    UNKNOWN("Неизвестно", "❓", "❓");

    /** Днём и ночью показываем разные иконки */
    fun icon(isDay: Boolean): String = if (isDay) dayIcon else nightIcon

    companion object {
        /**
         * Нетривиальное решение, которое часто спрашивают на защите:
         * неизвестный код не должен ронять приложение — отдаём UNKNOWN.
         */
        fun fromCode(code: Int): WeatherCondition = when (code) {
            0 -> CLEAR
            1 -> MAINLY_CLEAR
            2 -> PARTLY_CLOUDY
            3 -> OVERCAST
            45, 48 -> FOG
            51, 53, 55 -> DRIZZLE
            56, 57 -> FREEZING_DRIZZLE
            61, 63, 65 -> RAIN
            66, 67 -> FREEZING_RAIN
            71, 73, 75 -> SNOW
            77 -> SNOW_GRAINS
            80, 81, 82 -> RAIN_SHOWERS
            85, 86 -> SNOW_SHOWERS
            95 -> THUNDERSTORM
            96, 99 -> THUNDERSTORM_HAIL
            else -> UNKNOWN
        }
    }
}

/** Единицы температуры, переключаются в настройках (DataStore) */
enum class TemperatureUnit(val symbol: String) {
    CELSIUS("°C"),
    FAHRENHEIT("°F");

    fun fromCelsius(celsius: Double): Double = when (this) {
        CELSIUS -> celsius
        FAHRENHEIT -> celsius * 9 / 5 + 32
    }
}

/** Единицы скорости ветра. В кэше всегда храним м/с, а показываем то, что выбрал пользователь */
enum class WindSpeedUnit(val symbol: String) {
    METERS_PER_SECOND("м/с"),
    KILOMETERS_PER_HOUR("км/ч");

    fun fromMetersPerSecond(value: Double): Double = when (this) {
        METERS_PER_SECOND -> value
        KILOMETERS_PER_HOUR -> value * 3.6
    }
}

/** Настройки единиц измерения одного экрана */
data class UnitSettings(
    val temperature: TemperatureUnit = TemperatureUnit.CELSIUS,
    val wind: WindSpeedUnit = WindSpeedUnit.METERS_PER_SECOND,
)

/** Город, сохранённый пользователем */
data class City(
    val id: Long,               // id из геокодера Open-Meteo (GeoNames), он же первичный ключ в Room
    val name: String,
    val country: String?,
    val region: String?,
    val latitude: Double,
    val longitude: Double,
    val timezone: String?,
) {
    /** Подпись под названием: «Россия, Москва» */
    val subtitle: String
        get() = listOfNotNull(country, region)
            .distinct()
            .joinToString(", ")
}

/** Текущая погода */
data class CurrentWeather(
    val temperature: Double,        // всегда в °C
    val feelsLike: Double,          // всегда в °C
    val humidity: Int,              // %
    val windSpeed: Double,          // всегда в м/с
    val precipitation: Double,      // мм
    val condition: WeatherCondition,
    val isDay: Boolean,
    val updatedAt: Long,            // время загрузки (System.currentTimeMillis) — нужно для TTL кэша
)

/** Почасовой прогноз */
data class HourlyForecast(
    val time: LocalDateTime,
    val temperature: Double,
    val condition: WeatherCondition,
    val precipitationProbability: Int?,
)

/** Прогноз по дням */
data class DailyForecast(
    val date: LocalDate,
    val temperatureMax: Double,
    val temperatureMin: Double,
    val condition: WeatherCondition,
    val sunrise: LocalTime?,
    val sunset: LocalTime?,
    val precipitationProbabilityMax: Int?,
)

/** Всё, что нужно экрану деталей: город + текущая погода + прогнозы */
data class WeatherDetails(
    val city: City,
    val current: CurrentWeather?,
    val hourly: List<HourlyForecast>,
    val daily: List<DailyForecast>,
)

/** Город в списке «Мои города» вместе с последней известной температурой (из кэша) */
data class CityWithWeather(
    val city: City,
    val temperature: Double?,
    val condition: WeatherCondition?,
    val updatedAt: Long?,
)

/**
 * Погода в одном районе города.
 * Районы — это узлы сетки 3×3 вокруг центра города (см. WeatherRepositoryImpl).
 */
data class DistrictWeather(
    val row: Int,
    val col: Int,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val temperature: Double,
    val condition: WeatherCondition,
)

/**
 * Человекочитаемое название района по координатам в сетке 3×3:
 * строки — север/центр/юг, столбцы — запад/центр/восток.
 * Для других размеров сетки возвращается порядковый номер.
 */
fun districtName(row: Int, col: Int, gridSize: Int = 3): String {
    val names = mapOf(
        (0 to 0) to "Северо-западный",
        (0 to 1) to "Северный",
        (0 to 2) to "Северо-восточный",
        (1 to 0) to "Западный",
        (1 to 1) to "Центр",
        (1 to 2) to "Восточный",
        (2 to 0) to "Юго-западный",
        (2 to 1) to "Южный",
        (2 to 2) to "Юго-восточный",
    )
    return if (gridSize == 3) {
        names[row to col] ?: "Район ${row * gridSize + col + 1}"
    } else {
        "Район ${row * gridSize + col + 1}"
    }
}
