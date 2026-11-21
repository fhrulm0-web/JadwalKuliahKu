package com.jadwalkuliahku.app.data.weather

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.data.weather.dto.CurrentWeatherDto
import com.jadwalkuliahku.app.data.weather.dto.ForecastResponseDto
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResponseDto
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResultDto
import com.jadwalkuliahku.app.data.weather.dto.HourlyForecastDto
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeatherRepositoryTest {

    private val openMeteoApi: OpenMeteoApi = mockk(relaxed = true)
    private val weatherCacheDao: WeatherCacheDao = mockk(relaxed = true)
    private val testDispatcher = StandardTestDispatcher()

    private val testDispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private lateinit var repository: WeatherRepositoryImpl

    @Before
    fun setup() {
        repository = WeatherRepositoryImpl(
            openMeteoApi = openMeteoApi,
            weatherCacheDao = weatherCacheDao,
            dispatchers = testDispatchers
        )
    }

    @Test
    fun roundCoordinate_roundsToTwoDecimalPlaces() {
        assertEquals(-6.89, WeatherRepositoryImpl.roundCoordinate(-6.8915), 0.0001)
        assertEquals(107.61, WeatherRepositoryImpl.roundCoordinate(107.6098), 0.0001)
        assertEquals(-6.21, WeatherRepositoryImpl.roundCoordinate(-6.21462), 0.0001)
        assertEquals(106.85, WeatherRepositoryImpl.roundCoordinate(106.84513), 0.0001)
    }

    @Test
    fun fetchAndCacheForecast_roundsCoordinatesAndPersistsToDao() = runTest(testDispatcher) {
        val latSlot = slot<Double>()
        val lonSlot = slot<Double>()

        coEvery {
            openMeteoApi.getHourlyForecast(
                latitude = capture(latSlot),
                longitude = capture(lonSlot),
                any(), any(), any(), any(), any()
            )
        } returns ForecastResponseDto(
            latitude = -6.89,
            longitude = 107.61,
            current = CurrentWeatherDto(
                time = "2026-11-20T08:00",
                temperature2m = 25.0,
                relativeHumidity2m = 70,
                apparentTemperature = 26.0,
                precipitation = 0.1,
                weatherCode = 2,
                windSpeed10m = 10.0
            ),
            hourly = HourlyForecastDto(
                time = listOf("2026-11-20T08:00"),
                temperature2m = listOf(24.5),
                precipitationProbability = listOf(30),
                precipitation = listOf(0.2),
                weatherCode = listOf(2),
                windSpeed10m = listOf(11.0)
            )
        )

        val result = repository.fetchAndCacheForecast(latitude = -6.8915, longitude = 107.6098)
        assertTrue(result.isSuccess)

        assertEquals(-6.89, latSlot.captured, 0.001)
        assertEquals(107.61, lonSlot.captured, 0.001)

        val currentSlot = slot<CurrentWeatherEntity>()
        coVerify { weatherCacheDao.upsertCurrentWeather(capture(currentSlot)) }
        assertEquals(1, currentSlot.captured.id)
        assertEquals("2026-11-20T08:00", currentSlot.captured.timestampIso)
        assertEquals(25.0, currentSlot.captured.temperatureC, 0.01)

        val cachedSlot = slot<List<WeatherCacheEntity>>()
        coVerify { weatherCacheDao.upsertAll(capture(cachedSlot)) }
        assertEquals(1, cachedSlot.captured.size)
        assertEquals("2026-11-20T08:00", cachedSlot.captured[0].timestampIso)

        // Verifies stale cache pruning call (fix W-R3)
        coVerify { weatherCacheDao.deleteBefore(any()) }
    }

    @Test
    fun fetchAndCacheForecast_whenHourlyIsNull_returnsFailure() = runTest(testDispatcher) {
        coEvery {
            openMeteoApi.getHourlyForecast(any(), any(), any(), any(), any(), any(), any())
        } returns ForecastResponseDto(
            latitude = -6.89,
            longitude = 107.61,
            current = null,
            hourly = null
        )

        val result = repository.fetchAndCacheForecast(latitude = -6.89, longitude = 107.61)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalStateException)
    }

    @Test
    fun fetchAndCacheForecast_whenApiThrows_returnsFailure() = runTest(testDispatcher) {
        coEvery {
            openMeteoApi.getHourlyForecast(any(), any(), any(), any(), any(), any(), any())
        } throws RuntimeException("Network timeout")

        val result = repository.fetchAndCacheForecast(latitude = -6.89, longitude = 107.61)
        assertTrue(result.isFailure)
    }

    @Test
    fun searchCampusLocation_mapsToCampusLocation() = runTest(testDispatcher) {
        coEvery { openMeteoApi.searchLocation(query = "Bandung") } returns GeocodingResponseDto(
            results = listOf(
                GeocodingResultDto(
                    id = 123L,
                    name = "Institut Teknologi Bandung",
                    latitude = -6.89,
                    longitude = 107.61,
                    country = "Indonesia",
                    admin1 = "Jawa Barat"
                )
            )
        )

        val result = repository.searchCampusLocation("Bandung")
        assertTrue(result.isSuccess)
        val list = result.getOrThrow()
        assertEquals(1, list.size)
        assertEquals(123L, list[0].id)
        assertEquals("Institut Teknologi Bandung", list[0].name)
        assertEquals("Indonesia", list[0].country)
        assertEquals("Jawa Barat", list[0].adminRegion)
    }

    @Test
    fun searchCampusLocation_shortQuery_returnsEmptyWithoutNetworkCall() = runTest(testDispatcher) {
        val result = repository.searchCampusLocation("a")
        assertTrue(result.isSuccess)
        assertEquals(0, result.getOrThrow().size)
        coVerify(exactly = 0) { openMeteoApi.searchLocation(any(), any(), any(), any(), any()) }
    }

    @Test
    fun getForecastForWindow_mapsToHourlyForecastDomainModels() = runTest(testDispatcher) {
        val entity = WeatherCacheEntity("2026-11-20T08:00", 24.5, 30, 0.2, 11.0, 2, 1000L)
        coEvery { weatherCacheDao.getForecastBetween("2026-11-20T08:00", "2026-11-20T10:00") } returns listOf(entity)

        val result = repository.getForecastForWindow("2026-11-20T08:00", "2026-11-20T10:00")
        assertEquals(1, result.size)
        assertEquals("2026-11-20T08:00", result[0].timestampIso)
        assertEquals(24.5, result[0].temperatureC, 0.01)
        assertEquals(30, result[0].precipitationProb)
    }

    @Test
    fun getAllForecastsFlow_emitsMappedHourlyForecasts() = runTest(testDispatcher) {
        val entity = WeatherCacheEntity("2026-11-20T08:00", 24.5, 30, 0.2, 11.0, 2, 1000L)
        every { weatherCacheDao.getAllForecastsFlow() } returns flowOf(listOf(entity))

        val result = repository.getAllForecastsFlow().first()
        assertEquals(1, result.size)
        assertEquals("2026-11-20T08:00", result[0].timestampIso)
    }

    @Test
    fun hasForecasts_delegatesToDao() = runTest(testDispatcher) {
        coEvery { weatherCacheDao.hasForecasts() } returns true
        val result = repository.hasForecasts()
        assertTrue(result)
        coVerify(exactly = 1) { weatherCacheDao.hasForecasts() }
    }

    @Test
    fun getCurrentWeatherFlow_delegatesToDao() = runTest(testDispatcher) {
        val expectedEntity = CurrentWeatherEntity(
            id = 1,
            timestampIso = "2026-11-20T08:00",
            temperatureC = 25.0,
            relativeHumidity = 70,
            apparentTemperatureC = 26.0,
            precipitationMm = 0.0,
            windSpeedKmh = 10.0,
            weatherCode = 1,
            fetchedAtEpochMillis = 1000L
        )

        every { weatherCacheDao.getCurrentWeatherFlow() } returns flowOf(expectedEntity)

        val result = repository.getCurrentWeatherFlow().first()
        assertNotNull(result)
        assertEquals(25.0, result?.temperatureC ?: 0.0, 0.01)
        assertEquals(70, result?.relativeHumidity)
    }

    @Test
    fun getCurrentWeather_delegatesToDao() = runTest(testDispatcher) {
        val expectedEntity = CurrentWeatherEntity(
            id = 1,
            timestampIso = "2026-11-20T08:00",
            temperatureC = 25.0,
            relativeHumidity = 70,
            apparentTemperatureC = 26.0,
            precipitationMm = 0.0,
            windSpeedKmh = 10.0,
            weatherCode = 1,
            fetchedAtEpochMillis = 1000L
        )

        coEvery { weatherCacheDao.getCurrentWeather() } returns expectedEntity

        val result = repository.getCurrentWeather()
        assertNotNull(result)
        assertEquals(25.0, result?.temperatureC ?: 0.0, 0.01)
        assertEquals(70, result?.relativeHumidity)
    }

    @Test
    fun clearCache_clearsBothForecastAndCurrentWeather() = runTest(testDispatcher) {
        repository.clearCache()

        coVerify { weatherCacheDao.clearAll() }
        coVerify { weatherCacheDao.clearCurrentWeather() }
    }

    @Test
    fun entityToDomain_preservesAllHourlyForecastFields() {
        val entity = WeatherCacheEntity(
            timestampIso = "2026-11-20T12:00",
            temperatureC = 28.5,
            precipitationProb = 60,
            precipitationMm = 3.2,
            windSpeedKmh = 14.5,
            weatherCode = 61,
            fetchedAtEpochMillis = 123456789L
        )

        val domain = entity.toDomain()
        assertEquals(entity.timestampIso, domain.timestampIso)
        assertEquals(entity.temperatureC, domain.temperatureC, 0.01)
        assertEquals(entity.precipitationProb, domain.precipitationProb)
        assertEquals(entity.precipitationMm, domain.precipitationMm, 0.01)
        assertEquals(entity.windSpeedKmh, domain.windSpeedKmh, 0.01)
        assertEquals(entity.weatherCode, domain.weatherCode)
        assertEquals(entity.fetchedAtEpochMillis, domain.fetchedAtEpochMillis)
    }
}
