package com.jadwalkuliahku.app.domain.repository

import com.jadwalkuliahku.app.data.weather.CurrentWeatherEntity
import com.jadwalkuliahku.app.domain.model.CampusLocation
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import kotlinx.coroutines.flow.Flow

interface WeatherRepository {
    suspend fun fetchAndCacheForecast(latitude: Double, longitude: Double): Result<Unit>
    suspend fun searchCampusLocation(query: String): Result<List<CampusLocation>>
    suspend fun getForecastForWindow(startIso: String, endIso: String): List<HourlyForecast>
    fun getAllForecastsFlow(): Flow<List<HourlyForecast>>
    suspend fun getAllForecasts(): List<HourlyForecast>
    fun getCurrentWeatherFlow(): Flow<CurrentWeatherEntity?>
    suspend fun getCurrentWeather(): CurrentWeatherEntity?
    suspend fun getLastFetchedTime(): Long?
    suspend fun clearCache()
}
