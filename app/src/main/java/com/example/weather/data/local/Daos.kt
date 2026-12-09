package com.example.weather.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/**
 * DAO — интерфейсы доступа к базе.
 *
 * Методы, возвращающие Flow, «живые»: Room сам пришлёт новый список,
 * когда таблица изменится. На этом построена реактивность UI.
 */

@Dao
interface CityDao {

    /** Города вместе с текущей погодой (для главного экрана) */
    @Transaction
    @Query("SELECT * FROM cities ORDER BY addedAt ASC")
    fun observeCitiesWithWeather(): Flow<List<CityWithCurrentWeather>>

    @Query("SELECT * FROM cities WHERE id = :cityId")
    fun observeCity(cityId: Long): Flow<CityEntity?>

    @Query("SELECT * FROM cities WHERE id = :cityId")
    suspend fun getCity(cityId: Long): CityEntity?

    @Query("SELECT * FROM cities ORDER BY addedAt ASC")
    suspend fun getAllCities(): List<CityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(city: CityEntity)

    @Query("DELETE FROM cities WHERE id = :cityId")
    suspend fun deleteById(cityId: Long)
}

@Dao
interface WeatherDao {

    @Query("SELECT * FROM current_weather WHERE cityId = :cityId")
    fun observeCurrent(cityId: Long): Flow<CurrentWeatherEntity?>

    @Query("SELECT * FROM current_weather WHERE cityId = :cityId")
    suspend fun getCurrent(cityId: Long): CurrentWeatherEntity?

    @Query("SELECT * FROM hourly_forecast WHERE cityId = :cityId ORDER BY time ASC LIMIT 24")
    fun observeHourly(cityId: Long): Flow<List<HourlyForecastEntity>>

    @Query("SELECT * FROM daily_forecast WHERE cityId = :cityId ORDER BY date ASC LIMIT 7")
    fun observeDaily(cityId: Long): Flow<List<DailyForecastEntity>>

    @Query("SELECT * FROM district_weather WHERE cityId = :cityId ORDER BY rowIndex ASC, colIndex ASC")
    fun observeDistricts(cityId: Long): Flow<List<DistrictWeatherEntity>>

    @Upsert
    suspend fun upsertCurrent(entity: CurrentWeatherEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHourly(items: List<HourlyForecastEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDaily(items: List<DailyForecastEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDistricts(items: List<DistrictWeatherEntity>)

    @Query("DELETE FROM hourly_forecast WHERE cityId = :cityId")
    suspend fun clearHourly(cityId: Long)

    @Query("DELETE FROM daily_forecast WHERE cityId = :cityId")
    suspend fun clearDaily(cityId: Long)

    @Query("DELETE FROM district_weather WHERE cityId = :cityId")
    suspend fun clearDistricts(cityId: Long)

    /**
     * Атомарная замена кэша прогноза.
     * @Transaction гарантирует: если запись упадёт на середине, база не останется
     * с «наполовину новыми» данными. Это и есть нетривиальное решение,
     * которое стоит показать на защите.
     */
    @Transaction
    suspend fun replaceForecast(
        cityId: Long,
        current: CurrentWeatherEntity,
        hourly: List<HourlyForecastEntity>,
        daily: List<DailyForecastEntity>,
    ) {
        upsertCurrent(current)
        clearHourly(cityId)
        insertHourly(hourly)
        clearDaily(cityId)
        insertDaily(daily)
    }

    @Transaction
    suspend fun replaceDistricts(cityId: Long, districts: List<DistrictWeatherEntity>) {
        clearDistricts(cityId)
        insertDistricts(districts)
    }
}
