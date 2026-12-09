package com.example.weather.data.remote

import com.example.weather.data.remote.dto.ForecastResponseDto
import com.example.weather.data.remote.dto.GeoSearchResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Сетевой слой: описание API в виде Retrofit-интерфейсов.
 *
 * Open-Meteo работает без ключа (для некоммерческого использования),
 * поэтому в запросах нет ни api_key, ни Authorization-заголовка.
 *
 * @Query-параметры `current`, `hourly`, `daily` — это CSV-список нужных переменных.
 * Список вынесен в константы [ApiFields]: так его проще читать и менять.
 */
interface OpenMeteoApi {

    /** Прогноз для одной точки (обычный экран погоды) */
    @GET("v1/forecast")
    suspend fun getForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = ApiFields.CURRENT,
        @Query("hourly") hourly: String = ApiFields.HOURLY,
        @Query("daily") daily: String = ApiFields.DAILY,
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7,
        @Query("wind_speed_unit") windSpeedUnit: String = "ms",
    ): ForecastResponseDto

    /**
     * Прогноз сразу для набора точек — используется для «карты погоды по районам».
     * Open-Meteo принимает координаты списком через запятую, а в ответ возвращает JSON-МАССИВ
     * (это проверено запросом к API), поэтому тип возврата — List.
     * Ответ приходит в том же порядке, в котором переданы координаты.
     */
    @GET("v1/forecast")
    suspend fun getForecastForPoints(
        @Query("latitude") latitudes: String,
        @Query("longitude") longitudes: String,
        @Query("current") current: String = "temperature_2m,weather_code",
        @Query("timezone") timezone: String = "auto",
        @Query("wind_speed_unit") windSpeedUnit: String = "ms",
    ): List<ForecastResponseDto>
}

/** Геокодер: поиск города по названию (тоже без ключа) */
interface GeocodingApi {

    @GET("v1/search")
    suspend fun search(
        @Query("name") name: String,
        @Query("count") count: Int = 8,
        @Query("language") language: String = "ru",
        @Query("format") format: String = "json",
    ): GeoSearchResponseDto
}

/** Наборы переменных, которые запрашиваем у API */
object ApiFields {
    const val CURRENT =
        "temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,wind_speed_10m"
    const val HOURLY = "temperature_2m,weather_code,precipitation_probability"
    const val DAILY = "weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,precipitation_probability_max"
}
