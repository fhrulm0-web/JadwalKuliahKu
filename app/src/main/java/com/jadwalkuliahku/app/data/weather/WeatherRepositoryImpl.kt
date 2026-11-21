package com.jadwalkuliahku.app.data.weather

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResultDto
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.RoundingMode

class WeatherRepositoryImpl(
    private val openMeteoApi: OpenMeteoApi,
    private val weatherCacheDao: WeatherCacheDao,
    private val dispatchers: AppDispatchers
) : WeatherRepository {

    override suspend fun fetchAndCacheForecast(latitude: Double, longitude: Double): Result<Unit> =
        withContext(dispatchers.io) {
            runCatching {
                val roundedLat = roundCoordinate(latitude)
                val roundedLon = roundCoordinate(longitude)

                val response = openMeteoApi.getHourlyForecast(
                    latitude = roundedLat,
                    longitude = roundedLon
                )

                val nowMillis = System.currentTimeMillis()

                response.current?.let { currentDto ->
                    val currentEntity = CurrentWeatherEntity(
                        id = 1,
                        timestampIso = currentDto.time,
                        temperatureC = currentDto.temperature2m,
                        relativeHumidity = currentDto.relativeHumidity2m,
                        apparentTemperatureC = currentDto.apparentTemperature,
                        precipitationMm = currentDto.precipitation,
                        windSpeedKmh = currentDto.windSpeed10m,
                        weatherCode = currentDto.weatherCode,
                        fetchedAtEpochMillis = nowMillis
                    )
                    weatherCacheDao.upsertCurrentWeather(currentEntity)
                }

                val hourly = response.hourly
                if (hourly != null) {
                    val entities = hourly.time.mapIndexed { index, timeIso ->
                        WeatherCacheEntity(
                            timestampIso = timeIso,
                            temperatureC = hourly.temperature2m.getOrElse(index) { 0.0 },
                            precipitationProb = hourly.precipitationProbability.getOrElse(index) { 0 },
                            precipitationMm = hourly.precipitation.getOrElse(index) { 0.0 },
                            windSpeedKmh = hourly.windSpeed10m.getOrElse(index) { 0.0 },
                            weatherCode = hourly.weatherCode.getOrElse(index) { 0 },
                            fetchedAtEpochMillis = nowMillis
                        )
                    }

                    if (entities.isNotEmpty()) {
                        weatherCacheDao.upsertAll(entities)
                    }
                }
            }
        }

    override suspend fun searchCampusLocation(query: String): Result<List<GeocodingResultDto>> =
        withContext(dispatchers.io) {
            runCatching {
                val response = openMeteoApi.searchLocation(query = query)
                response.results ?: emptyList()
            }
        }

    override suspend fun getForecastForWindow(startIso: String, endIso: String): List<WeatherCacheEntity> =
        withContext(dispatchers.io) {
            weatherCacheDao.getForecastBetween(startIso, endIso)
        }

    override fun getAllForecastsFlow(): Flow<List<WeatherCacheEntity>> =
        weatherCacheDao.getAllForecastsFlow()

    override suspend fun getAllForecasts(): List<WeatherCacheEntity> =
        withContext(dispatchers.io) {
            weatherCacheDao.getAllForecasts()
        }

    override fun getCurrentWeatherFlow(): Flow<CurrentWeatherEntity?> =
        weatherCacheDao.getCurrentWeatherFlow()

    override suspend fun getCurrentWeather(): CurrentWeatherEntity? =
        withContext(dispatchers.io) {
            weatherCacheDao.getCurrentWeather()
        }

    override suspend fun getLastFetchedTime(): Long? =
        withContext(dispatchers.io) {
            weatherCacheDao.getLatestFetchedAt()
        }

    override suspend fun clearCache() =
        withContext(dispatchers.io) {
            weatherCacheDao.clearAll()
            weatherCacheDao.clearCurrentWeather()
        }

    companion object {
        fun roundCoordinate(coordinate: Double): Double {
            return BigDecimal.valueOf(coordinate)
                .setScale(2, RoundingMode.HALF_UP)
                .toDouble()
        }
    }
}
