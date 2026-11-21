package com.jadwalkuliahku.app.domain.repository

import com.jadwalkuliahku.app.domain.model.CampusLocation
import com.jadwalkuliahku.app.domain.model.CurrentWeather
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import kotlinx.coroutines.flow.Flow

interface WeatherRepository {
    suspend fun fetchAndCacheForecast(latitude: Double, longitude: Double): Result<Unit>
    suspend fun searchCampusLocation(query: String): Result<List<CampusLocation>>
    suspend fun getForecastForWindow(startIso: String, endIso: String): List<HourlyForecast>
    fun getAllForecastsFlow(): Flow<List<HourlyForecast>>
    suspend fun getAllForecasts(): List<HourlyForecast>
    suspend fun hasForecasts(): Boolean
    fun getCurrentWeatherFlow(): Flow<CurrentWeather?>
    suspend fun getCurrentWeather(): CurrentWeather?
    suspend fun clearCache()
}
