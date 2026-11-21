package com.jadwalkuliahku.app.data.weather

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface WeatherCacheDao {
    @Upsert
    suspend fun upsertAll(entities: List<WeatherCacheEntity>)

    @Query("SELECT * FROM weather_cache WHERE timestampIso = :timestamp")
    suspend fun getByTimestamp(timestamp: String): WeatherCacheEntity?

    @Query("SELECT * FROM weather_cache WHERE timestampIso >= :startIso AND timestampIso <= :endIso ORDER BY timestampIso ASC")
    suspend fun getForecastBetween(startIso: String, endIso: String): List<WeatherCacheEntity>

    @Query("SELECT * FROM weather_cache ORDER BY timestampIso ASC")
    fun getAllForecastsFlow(): Flow<List<WeatherCacheEntity>>

    @Query("SELECT * FROM weather_cache ORDER BY timestampIso ASC")
    suspend fun getAllForecasts(): List<WeatherCacheEntity>

    @Query("SELECT MAX(fetchedAtEpochMillis) FROM weather_cache")
    suspend fun getLatestFetchedAt(): Long?

    @Query("DELETE FROM weather_cache WHERE timestampIso < :beforeIso")
    suspend fun deleteBefore(beforeIso: String)

    @Query("DELETE FROM weather_cache")
    suspend fun clearAll()

    @Upsert
    suspend fun upsertCurrentWeather(entity: CurrentWeatherEntity)

    @Query("SELECT * FROM current_weather_cache WHERE id = 1")
    fun getCurrentWeatherFlow(): Flow<CurrentWeatherEntity?>

    @Query("SELECT * FROM current_weather_cache WHERE id = 1")
    suspend fun getCurrentWeather(): CurrentWeatherEntity?

    @Query("DELETE FROM current_weather_cache")
    suspend fun clearCurrentWeather()
}
