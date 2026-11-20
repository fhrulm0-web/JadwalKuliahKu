package com.jadwalkuliahku.app.domain.usecase

import com.jadwalkuliahku.app.data.weather.WeatherCacheEntity
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class EvaluateWeatherAlertUseCaseTest {

    private lateinit var useCase: EvaluateWeatherAlertUseCase
    private val baseEpoch = 1700000000000L

    @Before
    fun setup() {
        useCase = EvaluateWeatherAlertUseCase()
    }

    @Test
    fun invoke_withEmptyForecastList_returnsUnknownOfflineFallback() {
        val alert = useCase(
            cachedForecasts = emptyList(),
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.UNKNOWN, alert.level)
        assertEquals("Prakiraan cuaca tidak tersedia (mode offline).", alert.summaryText)
        assertEquals(0.0, alert.temperatureC, 0.001)
        assertEquals(0, alert.precipitationProb)
    }

    @Test
    fun invoke_withStaleForecastOver12Hours_returnsUnknownOfflineFallback() {
        val staleTime = baseEpoch - (13 * 60 * 60 * 1000L) // 13 hours ago
        val forecasts = listOf(
            WeatherCacheEntity(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 25.0,
                precipitationProb = 80,
                precipitationMm = 3.0,
                windSpeedKmh = 10.0,
                weatherCode = 65,
                fetchedAtEpochMillis = staleTime
            )
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.UNKNOWN, alert.level)
        assertEquals("Prakiraan cuaca tidak tersedia (mode offline).", alert.summaryText)
        assertEquals(0.0, alert.temperatureC, 0.001)
        assertEquals(0, alert.precipitationProb)
    }

    @Test
    fun invoke_level2ByPrecipitationProb70Percent_offlineClass() {
        val forecasts = listOf(
            WeatherCacheEntity(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 24.0,
                precipitationProb = 70,
                precipitationMm = 0.5,
                windSpeedKmh = 12.0,
                weatherCode = 1,
                fetchedAtEpochMillis = baseEpoch
            )
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_2, alert.level)
        assertEquals(
            "[Peringatan] Potensi hujan lebat/petir (70%, 24C) saat kuliah. Siapkan jas hujan dan berangkat lebih awal.",
            alert.summaryText
        )
        assertEquals(24.0, alert.temperatureC, 0.001)
        assertEquals(70, alert.precipitationProb)
    }

    @Test
    fun invoke_level2ByPrecipitationAmount2Mm_offlineClass() {
        val forecasts = listOf(
            WeatherCacheEntity(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 23.0,
                precipitationProb = 30,
                precipitationMm = 2.0,
                windSpeedKmh = 10.0,
                weatherCode = 1,
                fetchedAtEpochMillis = baseEpoch
            )
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_2, alert.level)
        assertEquals(
            "[Peringatan] Potensi hujan lebat/petir (30%, 23C) saat kuliah. Siapkan jas hujan dan berangkat lebih awal.",
            alert.summaryText
        )
    }

    @Test
    fun invoke_level2ByWeatherCode95Thunderstorm_offlineClass() {
        val forecasts = listOf(
            WeatherCacheEntity(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 22.0,
                precipitationProb = 20,
                precipitationMm = 0.0,
                windSpeedKmh = 15.0,
                weatherCode = 95,
                fetchedAtEpochMillis = baseEpoch
            )
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_2, alert.level)
        assertEquals(
            "[Peringatan] Potensi hujan lebat/petir (20%, 22C) saat kuliah. Siapkan jas hujan dan berangkat lebih awal.",
            alert.summaryText
        )
    }

    @Test
    fun invoke_level1ByPrecipitationProbInRange40To69_offlineClass() {
        val forecasts = listOf(
            WeatherCacheEntity(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 26.0,
                precipitationProb = 45,
                precipitationMm = 0.2,
                windSpeedKmh = 10.0,
                weatherCode = 1,
                fetchedAtEpochMillis = baseEpoch
            )
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_1, alert.level)
        assertEquals(
            "[Waspada] Potensi gerimis/berangin (45%, 26C) selama jam kuliah. Bawa payung.",
            alert.summaryText
        )
    }

    @Test
    fun invoke_level1ByWindSpeed30Kmh_offlineClass() {
        val forecasts = listOf(
            WeatherCacheEntity(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 27.0,
                precipitationProb = 20,
                precipitationMm = 0.0,
                windSpeedKmh = 30.0,
                weatherCode = 1,
                fetchedAtEpochMillis = baseEpoch
            )
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_1, alert.level)
        assertEquals(
            "[Waspada] Potensi gerimis/berangin (20%, 27C) selama jam kuliah. Bawa payung.",
            alert.summaryText
        )
    }

    @Test
    fun invoke_level1ByWeatherCode51Drizzle_offlineClass() {
        val forecasts = listOf(
            WeatherCacheEntity(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 25.0,
                precipitationProb = 15,
                precipitationMm = 0.1,
                windSpeedKmh = 8.0,
                weatherCode = 51,
                fetchedAtEpochMillis = baseEpoch
            )
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_1, alert.level)
        assertEquals(
            "[Waspada] Potensi gerimis/berangin (15%, 25C) selama jam kuliah. Bawa payung.",
            alert.summaryText
        )
    }

    @Test
    fun invoke_level0SafeWeather_offlineClass() {
        val forecasts = listOf(
            WeatherCacheEntity(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 28.0,
                precipitationProb = 10,
                precipitationMm = 0.0,
                windSpeedKmh = 12.0,
                weatherCode = 0,
                fetchedAtEpochMillis = baseEpoch
            )
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_0, alert.level)
        assertEquals(
            "[Aman] Cuaca kondusif (28C, peluang hujan 10%) selama jam kuliah.",
            alert.summaryText
        )
    }

    @Test
    fun invoke_onlineClass_returnsOnlineFormatString() {
        val forecasts = listOf(
            WeatherCacheEntity(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 23.0,
                precipitationProb = 85,
                precipitationMm = 4.0,
                windSpeedKmh = 15.0,
                weatherCode = 65,
                fetchedAtEpochMillis = baseEpoch
            )
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = false,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_2, alert.level)
        assertEquals(
            "Kelas Daring - Cuaca luar saat ini 23C (85% hujan).",
            alert.summaryText
        )
    }

    @Test
    fun invoke_worstCaseSelectionAcrossMultipleIntervalSlots() {
        val forecasts = listOf(
            WeatherCacheEntity("2026-11-20T08:00", 25.0, 10, 0.0, 10.0, 0, baseEpoch),
            WeatherCacheEntity("2026-11-20T09:00", 24.0, 45, 0.5, 15.0, 51, baseEpoch), // Level 1
            WeatherCacheEntity("2026-11-20T10:00", 22.0, 80, 3.0, 25.0, 65, baseEpoch)  // Level 2
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_2, alert.level)
        assertEquals(22.0, alert.temperatureC, 0.001)
        assertEquals(80, alert.precipitationProb)
        assertEquals(
            "[Peringatan] Potensi hujan lebat/petir (80%, 22C) saat kuliah. Siapkan jas hujan dan berangkat lebih awal.",
            alert.summaryText
        )
    }
}
