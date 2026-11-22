package com.jadwalkuliahku.app.domain.usecase

import com.jadwalkuliahku.app.domain.model.CurrentWeather
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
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
            HourlyForecast(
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
            HourlyForecast(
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
    fun invoke_level2ByPrecipitationAmount5Mm_offlineClass() {
        val forecasts = listOf(
            HourlyForecast(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 23.0,
                precipitationProb = 30,
                precipitationMm = 5.0,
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
    fun invoke_level1ByPrecipitationAmount2Mm_offlineClass() {
        val forecasts = listOf(
            HourlyForecast(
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

        assertEquals(WeatherAlertLevel.LEVEL_1, alert.level)
        assertEquals(
            "[Waspada] Potensi gerimis/berangin (30%, 23C) selama jam kuliah. Bawa payung.",
            alert.summaryText
        )
    }

    @Test
    fun invoke_level2ByWeatherCode95Thunderstorm_offlineClass() {
        val forecasts = listOf(
            HourlyForecast(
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
            HourlyForecast(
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
            HourlyForecast(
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
    fun invoke_level1ByWeatherCode51DrizzleWithSufficientProb_offlineClass() {
        val forecasts = listOf(
            HourlyForecast(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 25.0,
                precipitationProb = 45,
                precipitationMm = 0.5,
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
            "[Waspada] Potensi gerimis/berangin (45%, 25C) selama jam kuliah. Bawa payung.",
            alert.summaryText
        )
    }

    @Test
    fun invoke_level0ByWeatherCode51DrizzleWithLowProb_offlineClass() {
        val forecasts = listOf(
            HourlyForecast(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 25.0,
                precipitationProb = 24,
                precipitationMm = 0.0,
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

        assertEquals(WeatherAlertLevel.LEVEL_0, alert.level)
        assertEquals(
            "[Aman] Cuaca kondusif (25C, peluang hujan 24%) selama jam kuliah.",
            alert.summaryText
        )
    }

    @Test
    fun invoke_level0SafeWeather_offlineClass() {
        val forecasts = listOf(
            HourlyForecast(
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
            HourlyForecast(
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
            HourlyForecast("2026-11-20T08:00", 25.0, 10, 0.0, 10.0, 0, baseEpoch),
            HourlyForecast("2026-11-20T09:00", 24.0, 45, 0.5, 15.0, 51, baseEpoch), // Level 1
            HourlyForecast("2026-11-20T10:00", 22.0, 80, 3.0, 25.0, 65, baseEpoch)  // Level 2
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

    @Test
    fun evaluateCurrentWeather_withNullCurrentWeather_returnsUnknownFallback() {
        val alert = useCase.evaluateCurrentWeather(
            currentWeather = null,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.UNKNOWN, alert.level)
        assertEquals(EvaluateWeatherAlertUseCase.FALLBACK_OFFLINE_TEXT, alert.summaryText)
        assertEquals(0.0, alert.temperatureC, 0.001)
        assertEquals(0, alert.precipitationProb)
    }

    @Test
    fun evaluateCurrentWeather_withStaleCurrentWeather_returnsUnknownFallback() {
        val staleTime = baseEpoch - (13 * 60 * 60 * 1000L)
        val currentWeather = CurrentWeather(
            timestampIso = "2026-11-20T08:00",
            temperatureC = 25.0,
            relativeHumidity = 80,
            apparentTemperatureC = 26.0,
            precipitationMm = 0.0,
            windSpeedKmh = 10.0,
            weatherCode = 1,
            fetchedAtEpochMillis = staleTime
        )

        val alert = useCase.evaluateCurrentWeather(
            currentWeather = currentWeather,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.UNKNOWN, alert.level)
        assertEquals(EvaluateWeatherAlertUseCase.FALLBACK_OFFLINE_TEXT, alert.summaryText)
    }

    @Test
    fun evaluateCurrentWeather_level2Thunderstorm_returnsLevel2RealtimeSummary() {
        val currentWeather = CurrentWeather(
            timestampIso = "2026-11-20T08:00",
            temperatureC = 22.0,
            relativeHumidity = 90,
            apparentTemperatureC = 23.0,
            precipitationMm = 3.5,
            windSpeedKmh = 25.0,
            weatherCode = 95,
            fetchedAtEpochMillis = baseEpoch
        )

        val alert = useCase.evaluateCurrentWeather(
            currentWeather = currentWeather,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_2, alert.level)
        assertEquals(22.0, alert.temperatureC, 0.001)
        assertTrue(alert.summaryText.contains("Hujan lebat/badai") || alert.summaryText.contains("Cuaca saat ini"))
    }

    @Test
    fun evaluateCurrentWeather_level1DrizzleOrWind_returnsLevel1RealtimeSummary() {
        val currentWeather = CurrentWeather(
            timestampIso = "2026-11-20T08:00",
            temperatureC = 24.0,
            relativeHumidity = 85,
            apparentTemperatureC = 25.0,
            precipitationMm = 0.5,
            windSpeedKmh = 12.0,
            weatherCode = 51,
            fetchedAtEpochMillis = baseEpoch
        )

        val alert = useCase.evaluateCurrentWeather(
            currentWeather = currentWeather,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_1, alert.level)
        assertTrue(alert.summaryText.contains("gerimis") || alert.summaryText.contains("Waspada"))
    }

    @Test
    fun evaluateCurrentWeather_level0ClearWeather_returnsLevel0RealtimeSummary() {
        val currentWeather = CurrentWeather(
            timestampIso = "2026-11-20T08:00",
            temperatureC = 28.0,
            relativeHumidity = 65,
            apparentTemperatureC = 29.0,
            precipitationMm = 0.0,
            windSpeedKmh = 10.0,
            weatherCode = 0,
            fetchedAtEpochMillis = baseEpoch
        )

        val alert = useCase.evaluateCurrentWeather(
            currentWeather = currentWeather,
            currentTimeMillis = baseEpoch
        )

        assertEquals(WeatherAlertLevel.LEVEL_0, alert.level)
        assertTrue(alert.summaryText.contains("kondusif") || alert.summaryText.contains("Aman"))
    }

    @Test
    fun evaluateCurrentWeather_withHourlyForecasts_usesMatchingHourPrecipProbAndAttachesForecasts() {
        val currentWeather = CurrentWeather(
            timestampIso = "2026-11-20T08:15",
            temperatureC = 26.0,
            relativeHumidity = 70,
            apparentTemperatureC = 27.0,
            precipitationMm = 0.0,
            windSpeedKmh = 12.0,
            weatherCode = 1,
            fetchedAtEpochMillis = baseEpoch
        )
        val hourly = listOf(
            HourlyForecast("2026-11-20T08:00", 26.0, 45, 0.0, 12.0, 1, baseEpoch),
            HourlyForecast("2026-11-20T09:00", 27.0, 50, 0.1, 14.0, 1, baseEpoch)
        )

        val alert = useCase.evaluateCurrentWeather(
            currentWeather = currentWeather,
            currentTimeMillis = baseEpoch,
            hourlyForecasts = hourly
        )

        assertEquals(WeatherAlertLevel.LEVEL_1, alert.level)
        assertEquals(45, alert.precipitationProb)
        assertEquals(2, alert.hourlyForecasts.size)
    }

    @Test
    fun invoke_withCachedForecasts_attachesHourlyForecastsToAlert() {
        val forecasts = listOf(
            HourlyForecast("2026-11-20T08:00", 28.0, 10, 0.0, 10.0, 0, baseEpoch)
        )

        val alert = useCase(
            cachedForecasts = forecasts,
            isOfflineClass = true,
            currentTimeMillis = baseEpoch
        )

        assertEquals(1, alert.hourlyForecasts.size)
        assertEquals("2026-11-20T08:00", alert.hourlyForecasts[0].timestampIso)
    }

    @Test
    fun calculateAlertLevel_returnsExpectedLevelsConsistently() {
        assertEquals(
            WeatherAlertLevel.LEVEL_2,
            useCase.calculateAlertLevel(weatherCode = 95, precipitationMm = 0.0, precipitationProb = 10, windSpeedKmh = 10.0)
        )
        assertEquals(
            WeatherAlertLevel.LEVEL_2,
            useCase.calculateAlertLevel(weatherCode = 0, precipitationMm = 5.0, precipitationProb = 10, windSpeedKmh = 10.0)
        )
        assertEquals(
            WeatherAlertLevel.LEVEL_2,
            useCase.calculateAlertLevel(weatherCode = 0, precipitationMm = 0.0, precipitationProb = 75, windSpeedKmh = 10.0)
        )
        assertEquals(
            WeatherAlertLevel.LEVEL_2,
            useCase.calculateAlertLevel(weatherCode = 0, precipitationMm = 0.0, precipitationProb = 10, windSpeedKmh = 40.0)
        )
        assertEquals(
            WeatherAlertLevel.LEVEL_1,
            useCase.calculateAlertLevel(weatherCode = 51, precipitationMm = 0.5, precipitationProb = 10, windSpeedKmh = 10.0)
        )
        assertEquals(
            WeatherAlertLevel.LEVEL_1,
            useCase.calculateAlertLevel(weatherCode = 0, precipitationMm = 0.5, precipitationProb = 10, windSpeedKmh = 10.0)
        )
        assertEquals(
            WeatherAlertLevel.LEVEL_1,
            useCase.calculateAlertLevel(weatherCode = 0, precipitationMm = 0.0, precipitationProb = 45, windSpeedKmh = 10.0)
        )
        assertEquals(
            WeatherAlertLevel.LEVEL_1,
            useCase.calculateAlertLevel(weatherCode = 0, precipitationMm = 0.0, precipitationProb = 10, windSpeedKmh = 35.0)
        )
        assertEquals(
            WeatherAlertLevel.LEVEL_0,
            useCase.calculateAlertLevel(weatherCode = 51, precipitationMm = 0.0, precipitationProb = 24, windSpeedKmh = 10.0)
        )
        assertEquals(
            WeatherAlertLevel.LEVEL_0,
            useCase.calculateAlertLevel(weatherCode = 0, precipitationMm = 0.0, precipitationProb = 10, windSpeedKmh = 10.0)
        )
    }

    @Test
    fun evaluateAssessment_integratesWithWeatherEvaluator() {
        val current = CurrentWeather(
            timestampIso = "2026-11-20T10:00",
            temperatureC = 25.0,
            relativeHumidity = 70,
            apparentTemperatureC = 26.0,
            precipitationMm = 0.5,
            windSpeedKmh = 12.0,
            weatherCode = 61,
            fetchedAtEpochMillis = baseEpoch
        )
        val assessment = useCase.evaluateAssessment(current)
        assertEquals(com.jadwalkuliahku.app.domain.model.AlertLevel.WASPADA, assessment.level)

        val hourly = HourlyForecast(
            timestampIso = "2026-11-20T10:00",
            temperatureC = 22.0,
            precipitationProb = 80,
            precipitationMm = 3.0,
            windSpeedKmh = 15.0,
            weatherCode = 65,
            fetchedAtEpochMillis = baseEpoch
        )
        val hourlyAssessment = useCase.evaluateAssessment(hourly)
        assertEquals(com.jadwalkuliahku.app.domain.model.AlertLevel.BAHAYA, hourlyAssessment.level)
    }

    @Test
    fun alertLevelMappingExtensions_convertCorrectly() {
        assertEquals(WeatherAlertLevel.LEVEL_0, com.jadwalkuliahku.app.domain.model.AlertLevel.AMAN.toWeatherAlertLevel())
        assertEquals(WeatherAlertLevel.LEVEL_1, com.jadwalkuliahku.app.domain.model.AlertLevel.WASPADA.toWeatherAlertLevel())
        assertEquals(WeatherAlertLevel.LEVEL_2, com.jadwalkuliahku.app.domain.model.AlertLevel.BAHAYA.toWeatherAlertLevel())

        assertEquals(com.jadwalkuliahku.app.domain.model.AlertLevel.AMAN, WeatherAlertLevel.LEVEL_0.toAlertLevel())
        assertEquals(com.jadwalkuliahku.app.domain.model.AlertLevel.WASPADA, WeatherAlertLevel.LEVEL_1.toAlertLevel())
        assertEquals(com.jadwalkuliahku.app.domain.model.AlertLevel.BAHAYA, WeatherAlertLevel.LEVEL_2.toAlertLevel())
        assertEquals(com.jadwalkuliahku.app.domain.model.AlertLevel.AMAN, WeatherAlertLevel.UNKNOWN.toAlertLevel())
    }

    @Test
    fun evaluateCurrentWeather_highRainProbCalmWind_omitsBeranginFromSummaryText() {
        val currentWeather = CurrentWeather(
            timestampIso = "2026-11-20T20:00",
            temperatureC = 25.0,
            relativeHumidity = 75,
            apparentTemperatureC = 25.0,
            precipitationMm = 0.0,
            windSpeedKmh = 1.0,
            weatherCode = 0,
            fetchedAtEpochMillis = baseEpoch
        )
        val hourly = listOf(
            HourlyForecast("2026-11-20T20:00", 25.0, 59, 0.0, 1.0, 0, baseEpoch)
        )

        val alert = useCase.evaluateCurrentWeather(
            currentWeather = currentWeather,
            currentTimeMillis = baseEpoch,
            hourlyForecasts = hourly
        )

        assertEquals(WeatherAlertLevel.LEVEL_1, alert.level)
        assertTrue(alert.summaryText.contains("Waspada"))
        assertTrue(alert.summaryText.contains("gerimis/hujan ringan"))
        assertTrue(!alert.summaryText.contains("berangin"))
    }
}
