package com.jadwalkuliahku.app.data.weather

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.data.weather.dto.ForecastResponseDto
import com.jadwalkuliahku.app.data.weather.dto.HourlyForecastDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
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
                any(), any(), any()
            )
        } returns ForecastResponseDto(
            latitude = -6.89,
            longitude = 107.61,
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

        val cachedSlot = slot<List<WeatherCacheEntity>>()
        coVerify { weatherCacheDao.upsertAll(capture(cachedSlot)) }
        assertEquals(1, cachedSlot.captured.size)
        assertEquals("2026-11-20T08:00", cachedSlot.captured[0].timestampIso)
        assertEquals(24.5, cachedSlot.captured[0].temperatureC, 0.01)
    }

    @Test
    fun fetchAndCacheForecast_whenApiThrows_returnsFailure() = runTest(testDispatcher) {
        coEvery {
            openMeteoApi.getHourlyForecast(any(), any(), any(), any(), any())
        } throws RuntimeException("Network timeout")

        val result = repository.fetchAndCacheForecast(latitude = -6.89, longitude = 107.61)
        assertTrue(result.isFailure)
    }
}
