package com.jadwalkuliahku.app.domain.repository

import com.jadwalkuliahku.app.data.weather.WeatherCacheEntity
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResultDto
import kotlinx.coroutines.flow.Flow

interface WeatherRepository {
    suspend fun fetchAndCacheForecast(latitude: Double, longitude: Double): Result<Unit>
    suspend fun searchCampusLocation(query: String): Result<List<GeocodingResultDto>>
    suspend fun getForecastForWindow(startIso: String, endIso: String): List<WeatherCacheEntity>
    fun getAllForecastsFlow(): Flow<List<WeatherCacheEntity>>
    suspend fun getAllForecasts(): List<WeatherCacheEntity>
    suspend fun getLastFetchedTime(): Long?
    suspend fun clearCache()
}
