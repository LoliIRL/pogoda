package com.example.weather.data.repository

import com.example.weather.data.local.CityDao
import com.example.weather.data.local.CityEntity
import com.example.weather.data.local.DistrictWeatherEntity
import com.example.weather.data.local.WeatherDao
import com.example.weather.data.mapper.toCache
import com.example.weather.data.mapper.toDomain
import com.example.weather.data.mapper.toEntity
import com.example.weather.data.remote.GeocodingApi
import com.example.weather.data.remote.OpenMeteoApi
import com.example.weather.data.remote.safeApiCall
import com.example.weather.domain.model.City
import com.example.weather.domain.model.CityWithWeather
import com.example.weather.domain.model.DistrictWeather
import com.example.weather.domain.model.WeatherDetails
import com.example.weather.domain.repository.WeatherRepository
import com.example.weather.domain.util.ApiResult
import com.example.weather.domain.util.ErrorKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * РЕАЛИЗАЦИЯ РЕПОЗИТОРИЯ — единственное место, где встречаются сеть и база.
 *
 * Главные принципы:
 *  1. UI читает данные из Room (Flow). Значит, после перезапуска приложения
 *     без интернета данные всё равно отобразятся — это и есть офлайн-режим.
 *  2. Сеть используется только для обновления кэша.
 *  3. Если сеть упала — кэш НЕ удаляется, пользователь видит старые данные + пометку «офлайн».
 *  4. Кэш живёт 15 минут (TTL): если данные свежие, в сеть не идём вовсе.
 *  5. Все обращения к базе и сети выполняются на Dispatchers.IO, не на главном потоке.
 */
class WeatherRepositoryImpl(
    private val forecastApi: OpenMeteoApi,
    private val geocodingApi: GeocodingApi,
    private val cityDao: CityDao,
    private val weatherDao: WeatherDao,
) : WeatherRepository {

    private val ioDispatcher = Dispatchers.IO

    override fun observeCities(): Flow<List<CityWithWeather>> =
        cityDao.observeCitiesWithWeather().map { rows -> rows.map { it.toDomain() } }

    /**
     * combine собирает 4 потока из Room в одно состояние экрана:
     * как только меняется любой из них, UI получает новое значение.
     */
    override fun observeDetails(cityId: Long): Flow<WeatherDetails?> = combine(
        cityDao.observeCity(cityId),
        weatherDao.observeCurrent(cityId),
        weatherDao.observeHourly(cityId),
        weatherDao.observeDaily(cityId),
    ) { city, current, hourly, daily ->
        if (city == null) {
            null
        } else {
            WeatherDetails(
                city = city.toDomain(),
                current = current?.toDomain(),
                hourly = hourly.map { it.toDomain() },
                daily = daily.map { it.toDomain() },
            )
        }
    }

    override fun observeDistricts(cityId: Long): Flow<List<DistrictWeather>> =
        weatherDao.observeDistricts(cityId).map { rows -> rows.map { it.toDomain() } }

    override suspend fun searchCities(query: String): ApiResult<List<City>> {
        val trimmed = query.trim()
        // Геокодер на 1 символ возвращает пустой список — такие запросы просто не отправляем
        if (trimmed.length < MIN_SEARCH_LENGTH) return ApiResult.Success(emptyList())

        return when (val result = safeApiCall { geocodingApi.search(trimmed) }) {
            is ApiResult.Success -> ApiResult.Success(result.data.results.orEmpty().map { it.toDomain() })
            is ApiResult.Failure -> result
        }
    }

    override suspend fun addCity(city: City): ApiResult<Unit> = withContext(ioDispatcher) {
        cityDao.upsert(city.toEntity())
        // Сразу загружаем погоду, чтобы экран деталей не был пустым
        refreshWeather(city.id, force = true)
    }

    override suspend fun removeCity(cityId: Long) = withContext(ioDispatcher) {
        // Благодаря CASCADE вместе с городом удалится и весь его кэш
        cityDao.deleteById(cityId)
    }

    override suspend fun refreshWeather(cityId: Long, force: Boolean): ApiResult<Unit> =
        withContext(ioDispatcher) {
            val city = cityDao.getCity(cityId) ?: return@withContext fail(ErrorKind.UNKNOWN)
            val cached = weatherDao.getCurrent(cityId)

            // ЛОГИКА TTL: данные свежие и обновление не принудительное — сеть не нужна
            if (!force && isCacheFresh(cached?.updatedAt)) {
                return@withContext ApiResult.Success(Unit)
            }

            val response = safeApiCall {
                forecastApi.getForecast(latitude = city.latitude, longitude = city.longitude)
            }

            when (response) {
                is ApiResult.Success -> {
                    // Время города нужно, чтобы отбросить уже прошедшие часы прогноза
                    val cityNow = LocalDateTime.now(cityZone(city))
                    val cachedForecast = response.data.toCache(cityId, cityNow, System.currentTimeMillis())
                    if (cachedForecast != null) {
                        // Сеть ответила — атомарно заменяем кэш
                        weatherDao.replaceForecast(
                            cityId = cityId,
                            current = cachedForecast.current,
                            hourly = cachedForecast.hourly,
                            daily = cachedForecast.daily,
                        )
                    }
                    ApiResult.Success(Unit)
                }
                // Ошибка сети: кэш остаётся нетронутым — именно поэтому работает офлайн
                is ApiResult.Failure -> response
            }
        }

    override suspend fun refreshAll(force: Boolean): ApiResult<Unit> = withContext(ioDispatcher) {
        val cities = cityDao.getAllCities()
        var firstFailure: ApiResult.Failure? = null

        // Обновляем все города последовательно; ошибка одного не мешает остальным
        for (city in cities) {
            val result = refreshWeather(city.id, force)
            if (result is ApiResult.Failure && firstFailure == null) firstFailure = result
        }
        firstFailure ?: ApiResult.Success(Unit)
    }

    /**
     * Погода по районам города.
     *
     * Картографический SDK не нужен: строим сетку 3x3 вокруг центра города
     * (шаг 0.03° ≈ 3 км), отправляем ВСЕ 9 точек ОДНИМ запросом
     * (координаты списком через запятую) и сохраняем температуры в Room.
     * Экран показывает список районов: «Северный», «Центр», «Юго-восточный»...
     */
    override suspend fun refreshDistricts(cityId: Long): ApiResult<Unit> = withContext(ioDispatcher) {
        val city = cityDao.getCity(cityId) ?: return@withContext fail(ErrorKind.UNKNOWN)
        val grid = buildGrid(city.latitude, city.longitude)
        val latitudes = grid.joinToString(separator = ",") { it.latitude.toString() }
        val longitudes = grid.joinToString(separator = ",") { it.longitude.toString() }

        val response = safeApiCall { forecastApi.getForecastForPoints(latitudes, longitudes) }

        when (response) {
            is ApiResult.Success -> {
                val fetchedAt = System.currentTimeMillis()
                // Ответ приходит в том же порядке, что и координаты в запросе
                val districts = response.data.mapIndexedNotNull { index, dto ->
                    val cell = grid.getOrNull(index) ?: return@mapIndexedNotNull null
                    val temperature = dto.current?.temperature ?: return@mapIndexedNotNull null
                    DistrictWeatherEntity(
                        cityId = cityId,
                        rowIndex = cell.row,
                        colIndex = cell.col,
                        latitude = cell.latitude,
                        longitude = cell.longitude,
                        temperature = temperature,
                        weatherCode = dto.current?.weatherCode ?: 0,
                        updatedAt = fetchedAt,
                    )
                }
                if (districts.isNotEmpty()) weatherDao.replaceDistricts(cityId, districts)
                ApiResult.Success(Unit)
            }
            is ApiResult.Failure -> response
        }
    }

    /** Свежесть кэша: моложе TTL — считаем актуальным */
    private fun isCacheFresh(updatedAt: Long?): Boolean =
        updatedAt != null && System.currentTimeMillis() - updatedAt < CACHE_TTL_MS

    /** Часовой пояс города. Если он пустой/битый — берём пояс устройства */
    private fun cityZone(city: CityEntity): ZoneId =
        runCatching { ZoneId.of(city.timezone.orEmpty()) }.getOrDefault(ZoneId.systemDefault())

    private fun fail(kind: ErrorKind): ApiResult.Failure = ApiResult.Failure(kind)

    private data class GridCell(
        val row: Int,
        val col: Int,
        val latitude: Double,
        val longitude: Double,
    )

    /** Сетка точек вокруг центра города */
    private fun buildGrid(centerLatitude: Double, centerLongitude: Double): List<GridCell> {
        val half = GRID_SIZE / 2
        return (0 until GRID_SIZE).flatMap { row ->
            (0 until GRID_SIZE).map { col ->
                GridCell(
                    row = row,
                    col = col,
                    latitude = centerLatitude + (row - half) * GRID_STEP,
                    longitude = centerLongitude + (col - half) * GRID_STEP,
                )
            }
        }
    }

    companion object {
        /** TTL кэша: 15 минут. Погода обновляется на сервере не чаще раза в час */
        const val CACHE_TTL_MS = 15 * 60 * 1000L

        /** Минимальная длина поискового запроса (ограничение геокодера) */
        private const val MIN_SEARCH_LENGTH = 2

        /** Размер сетки районов (3x3 = 9 районов: север/центр/юг × запад/центр/восток) */
        const val GRID_SIZE = 3

        /** Шаг сетки в градусах: 0.03° по широте ≈ 3.3 км */
        private const val GRID_STEP = 0.03
    }
}

