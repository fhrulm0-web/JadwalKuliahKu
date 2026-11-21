package com.jadwalkuliahku.app.data.weather

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResultDto
import com.jadwalkuliahku.app.domain.model.CampusLocation
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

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
                    ?: throw IllegalStateException("Open-Meteo response contains no hourly forecast data")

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

                    // Evict stale forecasts older than 24 hours (fix W-R3)
                    val cutoffIso = String.format(
                        Locale.US,
                        "%sT00:00",
                        LocalDate.now().minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
                    )
                    weatherCacheDao.deleteBefore(cutoffIso)
                }
            }
        }

    override suspend fun searchCampusLocation(query: String): Result<List<CampusLocation>> =
        withContext(dispatchers.io) {
            runCatching {
                val trimmed = query.trim()
                if (trimmed.length < 2) return@runCatching emptyList()
                val response = openMeteoApi.searchLocation(query = trimmed)
                response.results?.map { it.toDomain() } ?: emptyList()
            }
        }

    override suspend fun getForecastForWindow(startIso: String, endIso: String): List<HourlyForecast> =
        withContext(dispatchers.io) {
            weatherCacheDao.getForecastBetween(startIso, endIso).map { it.toDomain() }
        }

    override fun getAllForecastsFlow(): Flow<List<HourlyForecast>> =
        weatherCacheDao.getAllForecastsFlow()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatchers.io)

    override suspend fun getAllForecasts(): List<HourlyForecast> =
        withContext(dispatchers.io) {
            weatherCacheDao.getAllForecasts().map { it.toDomain() }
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

fun WeatherCacheEntity.toDomain(): HourlyForecast = HourlyForecast(
    timestampIso = timestampIso,
    temperatureC = temperatureC,
    precipitationProb = precipitationProb,
    precipitationMm = precipitationMm,
    windSpeedKmh = windSpeedKmh,
    weatherCode = weatherCode,
    fetchedAtEpochMillis = fetchedAtEpochMillis
)

fun HourlyForecast.toEntity(): WeatherCacheEntity = WeatherCacheEntity(
    timestampIso = timestampIso,
    temperatureC = temperatureC,
    precipitationProb = precipitationProb,
    precipitationMm = precipitationMm,
    windSpeedKmh = windSpeedKmh,
    weatherCode = weatherCode,
    fetchedAtEpochMillis = fetchedAtEpochMillis
)

fun GeocodingResultDto.toDomain(): CampusLocation = CampusLocation(
    id = id,
    name = name,
    latitude = latitude,
    longitude = longitude,
    country = country,
    adminRegion = admin1 ?: admin2
)
