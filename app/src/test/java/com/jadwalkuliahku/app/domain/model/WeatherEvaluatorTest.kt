package com.jadwalkuliahku.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherEvaluatorTest {

    @Test
    fun evaluateCurrent_clearAndMildWeather_returnsAman() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 28.0,
            weatherCode = 0,
            windKmh = 10.0,
            precipitationMm = 0.0
        )

        assertEquals(AlertLevel.AMAN, assessment.level)
        assertEquals("Cuaca Kondusif", assessment.title)
        assertEquals("Cerah/berawan (28°C, angin 10 km/j).", assessment.description)
        assertEquals("AMAN", assessment.badgeText)
    }

    @Test
    fun evaluateCurrent_zeroWind_omitsWindText() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 25.0,
            weatherCode = 0,
            windKmh = 0.0,
            precipitationMm = 0.0
        )

        assertEquals(AlertLevel.AMAN, assessment.level)
        assertEquals("Cerah/berawan (25°C).", assessment.description)
    }

    @Test
    fun evaluateCurrent_calmWeatherZeroPrecipitation_returnsAman() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 26.0,
            weatherCode = 51,
            windKmh = 3.0,
            precipitationMm = 0.0
        )

        assertEquals(AlertLevel.AMAN, assessment.level)
        assertEquals("Cuaca Kondusif", assessment.title)
        assertEquals("Cerah/berawan (26°C, angin 3 km/j).", assessment.description)
        assertEquals("AMAN", assessment.badgeText)
    }

    @Test
    fun evaluateCurrent_drizzleOrLightRain_returnsWaspadaWithAdvice() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 24.0,
            weatherCode = 51,
            windKmh = 10.0,
            precipitationMm = 0.5
        )

        assertEquals(AlertLevel.WASPADA, assessment.level)
        assertEquals("Waspada Cuaca Hari Ini", assessment.title)
        assertTrue(assessment.description.contains("gerimis/hujan ringan"))
        assertTrue(assessment.description.contains("Siapkan payung/jas hujan."))
        assertEquals("WASPADA", assessment.badgeText)
    }

    @Test
    fun evaluateCurrent_rainByPrecipitationMm_returnsWaspada() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 23.0,
            weatherCode = 1,
            windKmh = 15.0,
            precipitationMm = 1.5
        )

        assertEquals(AlertLevel.WASPADA, assessment.level)
        assertTrue(assessment.description.contains("gerimis/hujan ringan"))
    }

    @Test
    fun evaluateCurrent_windyOnly_returnsWaspadaWithoutRainAdvice() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 27.0,
            weatherCode = 0,
            windKmh = 26.0,
            precipitationMm = 0.0
        )

        assertEquals(AlertLevel.WASPADA, assessment.level)
        assertTrue(assessment.description.contains("Berpotensi berangin"))
        assertTrue(!assessment.description.contains("Siapkan payung/jas hujan."))
    }

    @Test
    fun evaluateCurrent_rainAndWindy_joinsTriggers() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 24.0,
            weatherCode = 61,
            windKmh = 28.0,
            precipitationMm = 0.5
        )

        assertEquals(AlertLevel.WASPADA, assessment.level)
        assertTrue(assessment.description.contains("Berpotensi gerimis/hujan ringan & berangin"))
    }

    @Test
    fun evaluateCurrent_heavyRainMm_returnsBahaya() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 21.0,
            weatherCode = 1,
            windKmh = 10.0,
            precipitationMm = 5.0
        )

        assertEquals(AlertLevel.BAHAYA, assessment.level)
        assertEquals("Peringatan Cuaca Ekstrem", assessment.title)
        assertTrue(assessment.description.contains("hujan lebat/badai"))
        assertTrue(assessment.description.contains("Siapkan payung/jas hujan."))
        assertEquals("BAHAYA", assessment.badgeText)
    }

    @Test
    fun evaluateCurrent_thunderstormWeatherCode_returnsBahaya() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 22.0,
            weatherCode = 95,
            windKmh = 12.0,
            precipitationMm = 0.0
        )

        assertEquals(AlertLevel.BAHAYA, assessment.level)
        assertEquals("Peringatan Cuaca Ekstrem", assessment.title)
        assertTrue(assessment.description.contains("hujan lebat/badai"))
    }

    @Test
    fun evaluateCurrent_extremeWind_returnsBahaya() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 26.0,
            weatherCode = 0,
            windKmh = 40.0,
            precipitationMm = 0.0
        )

        assertEquals(AlertLevel.BAHAYA, assessment.level)
        assertEquals("Peringatan Cuaca Ekstrem", assessment.title)
        assertTrue(assessment.description.contains("berangin"))
    }

    @Test
    fun evaluateHourlyClass_amanConditions_returnsAman() {
        val assessment = WeatherEvaluator.evaluateHourlyClass(
            tempC = 26.0,
            precipProb = 20,
            weatherCode = 0,
            windKmh = 10.0
        )

        assertEquals(AlertLevel.AMAN, assessment.level)
        assertEquals("Aman", assessment.title)
        assertEquals("26°C • 20% Hujan", assessment.description)
        assertEquals("Aman • 26°C • 20% Hujan", assessment.badgeText)
    }

    @Test
    fun evaluateHourlyClass_lowPrecipProbWithRainCode_returnsAman() {
        val assessment = WeatherEvaluator.evaluateHourlyClass(
            tempC = 25.0,
            precipProb = 24,
            weatherCode = 61,
            windKmh = 15.0
        )

        assertEquals(AlertLevel.AMAN, assessment.level)
        assertEquals("Aman", assessment.title)
        assertEquals("25°C • 24% Hujan", assessment.description)
        assertEquals("Aman • 25°C • 24% Hujan", assessment.badgeText)
    }

    @Test
    fun evaluateHourlyClass_waspadaByPrecipProb_returnsWaspada() {
        val assessment = WeatherEvaluator.evaluateHourlyClass(
            tempC = 25.0,
            precipProb = 45,
            weatherCode = 0,
            windKmh = 12.0
        )

        assertEquals(AlertLevel.WASPADA, assessment.level)
        assertEquals("Waspada", assessment.title)
        assertEquals("25°C • 45% Hujan", assessment.description)
        assertEquals("Waspada • 25°C • 45% Hujan", assessment.badgeText)
    }

    @Test
    fun evaluateHourlyClass_waspadaByPrecipProbWithRainCode_returnsWaspada() {
        val assessment = WeatherEvaluator.evaluateHourlyClass(
            tempC = 26.0,
            precipProb = 43,
            weatherCode = 61,
            windKmh = 15.0
        )

        assertEquals(AlertLevel.WASPADA, assessment.level)
        assertEquals("Waspada", assessment.title)
        assertEquals("26°C • 43% Hujan", assessment.description)
        assertEquals("Waspada • 26°C • 43% Hujan", assessment.badgeText)
    }

    @Test
    fun evaluateHourlyClass_waspadaByWindSpeed_returnsWaspada() {
        val assessment = WeatherEvaluator.evaluateHourlyClass(
            tempC = 27.0,
            precipProb = 10,
            weatherCode = 0,
            windKmh = 25.0
        )

        assertEquals(AlertLevel.WASPADA, assessment.level)
        assertEquals("Waspada", assessment.title)
    }

    @Test
    fun evaluateHourlyClass_bahayaByHighPrecipProb_returnsBahaya() {
        val assessment = WeatherEvaluator.evaluateHourlyClass(
            tempC = 22.0,
            precipProb = 75,
            weatherCode = 0,
            windKmh = 15.0
        )

        assertEquals(AlertLevel.BAHAYA, assessment.level)
        assertEquals("Bahaya", assessment.title)
        assertEquals("22°C • 75% Hujan", assessment.description)
        assertEquals("Bahaya • 22°C • 75% Hujan", assessment.badgeText)
    }

    @Test
    fun evaluateHourlyClass_bahayaByWeatherCode_returnsBahaya() {
        val assessment = WeatherEvaluator.evaluateHourlyClass(
            tempC = 21.0,
            precipProb = 30,
            weatherCode = 95,
            windKmh = 10.0
        )

        assertEquals(AlertLevel.BAHAYA, assessment.level)
        assertEquals("Bahaya", assessment.title)
    }

    @Test
    fun evaluateHourlyClass_bahayaBySevereWind_returnsBahaya() {
        val assessment = WeatherEvaluator.evaluateHourlyClass(
            tempC = 23.0,
            precipProb = 20,
            weatherCode = 0,
            windKmh = 40.0
        )

        assertEquals(AlertLevel.BAHAYA, assessment.level)
        assertEquals("Bahaya", assessment.title)
    }

    @Test
    fun evaluateCurrent_highRainProbabilityWithZeroPrecipMm_returnsWaspada() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 25.0,
            weatherCode = 0,
            windKmh = 1.0,
            precipitationMm = 0.0,
            precipitationProb = 59
        )

        assertEquals(AlertLevel.WASPADA, assessment.level)
        assertEquals("Waspada Cuaca Hari Ini", assessment.title)
        assertTrue(assessment.description.contains("gerimis/hujan ringan"))
        assertTrue(assessment.description.contains("Siapkan payung/jas hujan."))
        assertTrue(!assessment.description.contains("berangin"))
    }

    @Test
    fun evaluateCurrent_severeRainProbability_returnsBahaya() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 24.0,
            weatherCode = 0,
            windKmh = 5.0,
            precipitationMm = 0.0,
            precipitationProb = 75
        )

        assertEquals(AlertLevel.BAHAYA, assessment.level)
        assertEquals("Peringatan Cuaca Ekstrem", assessment.title)
        assertTrue(assessment.description.contains("hujan lebat/badai"))
        assertTrue(assessment.description.contains("Siapkan payung/jas hujan."))
    }

    @Test
    fun evaluateCurrent_lowRainProbability_returnsAman() {
        val assessment = WeatherEvaluator.evaluateCurrent(
            tempC = 25.0,
            weatherCode = 0,
            windKmh = 1.0,
            precipitationMm = 0.0,
            precipitationProb = 25
        )

        assertEquals(AlertLevel.AMAN, assessment.level)
        assertEquals("Cuaca Kondusif", assessment.title)
        assertTrue(!assessment.description.contains("berangin"))
    }
}
