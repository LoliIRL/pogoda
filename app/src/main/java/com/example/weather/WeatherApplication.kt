package com.example.weather

import android.app.Application
import android.content.Context
import com.example.weather.data.local.AppDatabase
import com.example.weather.data.local.SettingsRepositoryImpl
import com.example.weather.data.remote.NetworkModule
import com.example.weather.data.repository.WeatherRepositoryImpl
import com.example.weather.domain.repository.SettingsRepository
import com.example.weather.domain.repository.WeatherRepository

/**
 * Точка входа приложения.
 *
 * Здесь собран «контейнер зависимостей» — простая ручная реализация DI (без Hilt):
 * база, сетевые клиенты и репозитории создаются один раз на всё приложение,
 * а ViewModel получают их через фабрики (см. companion object во ViewModel-ях).
 */
class WeatherApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

/** Ручной DI-контейнер: в одном месте видно, из чего состоит приложение */
class AppContainer(context: Context) {

    private val database = AppDatabase.getInstance(context)

    val weatherRepository: WeatherRepository = WeatherRepositoryImpl(
        forecastApi = NetworkModule.forecastApi,
        geocodingApi = NetworkModule.geocodingApi,
        cityDao = database.cityDao(),
        weatherDao = database.weatherDao(),
    )

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(context)
}
