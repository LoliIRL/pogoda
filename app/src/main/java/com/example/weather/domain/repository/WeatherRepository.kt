package com.example.weather.domain.repository

import com.example.weather.domain.model.City
import com.example.weather.domain.model.CityWithWeather
import com.example.weather.domain.model.DistrictWeather
import com.example.weather.domain.model.WeatherDetails
import com.example.weather.domain.util.ApiResult
import kotlinx.coroutines.flow.Flow

/**
 * ЕДИНСТВЕННЫЙ ИСТОЧНИК ПРАВДЫ для погоды.
 *
 * ViewModel вообще не знает про Retrofit и Room — она видит только этот интерфейс.
 * Внутри реализации (data/repository/WeatherRepositoryImpl) решается:
 * отдать данные из кэша, пойти в сеть или показать ошибку.
 *
 * Все «наблюдаемые» методы возвращают Flow: экран сам перерисуется,
 * когда в базе появятся новые данные (реактивный UI).
 */
interface WeatherRepository {

    /** Список сохранённых городов с последней известной температурой (из кэша Room) */
    fun observeCities(): Flow<List<CityWithWeather>>

    /** Погода конкретного города: текущая + почасовой + по дням */
    fun observeDetails(cityId: Long): Flow<WeatherDetails?>

    /** Погода по районам города (сетка точек вокруг центра) */
    fun observeDistricts(cityId: Long): Flow<List<DistrictWeather>>

    /** Поиск города через геокодер Open-Meteo (сеть) */
    suspend fun searchCities(query: String): ApiResult<List<City>>

    /** Добавить город в «Мои города» и сразу загрузить для него погоду */
    suspend fun addCity(city: City): ApiResult<Unit>

    /** Удалить город (каскадно удалится и его кэш) */
    suspend fun removeCity(cityId: Long)

    /**
     * Обновить погоду города из сети.
     * @param force true — игнорировать TTL кэша (pull-to-refresh, кнопка «Обновить»).
     */
    suspend fun refreshWeather(cityId: Long, force: Boolean = false): ApiResult<Unit>

    /** Обновить все города (pull-to-refresh на главном экране) */
    suspend fun refreshAll(force: Boolean = true): ApiResult<Unit>

    /** Загрузить погоду по районам для города */
    suspend fun refreshDistricts(cityId: Long): ApiResult<Unit>
}
