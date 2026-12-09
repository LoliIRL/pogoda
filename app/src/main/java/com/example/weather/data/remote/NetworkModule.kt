package com.example.weather.data.remote

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/**
 * Сборка сетевых клиентов. В учебном проекте DI сделан вручную (см. WeatherApplication),
 * поэтому здесь просто object с ленивыми клиентами — без Hilt.
 */
object NetworkModule {

    private const val FORECAST_BASE_URL = "https://api.open-meteo.com/"
    private const val GEOCODING_BASE_URL = "https://geocoding-api.open-meteo.com/"

    /**
     * ignoreUnknownKeys = true — если API добавит новое поле, приложение не упадёт.
     * coerceInputValues = true — если придёт null вместо значения, подставится значение по умолчанию.
     */
    private val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        isLenient = true
    }

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(
                // Логируем только метод, URL и код ответа: этого достаточно для отладки
                HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
            )
            .build()
    }

    private fun createRetrofit(baseUrl: String): Retrofit = Retrofit.Builder()
        .baseUrl(baseUrl)
        .client(httpClient)
        .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
        .build()

    val forecastApi: OpenMeteoApi by lazy { createRetrofit(FORECAST_BASE_URL).create(OpenMeteoApi::class.java) }

    val geocodingApi: GeocodingApi by lazy { createRetrofit(GEOCODING_BASE_URL).create(GeocodingApi::class.java) }
}
