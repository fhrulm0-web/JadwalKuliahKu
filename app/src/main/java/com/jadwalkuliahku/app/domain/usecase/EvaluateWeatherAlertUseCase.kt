package com.jadwalkuliahku.app.domain.usecase

import com.jadwalkuliahku.app.domain.model.AlertLevel
import com.jadwalkuliahku.app.domain.model.CurrentWeather
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel
import com.jadwalkuliahku.app.domain.model.WeatherAssessment
import com.jadwalkuliahku.app.domain.model.WeatherEvaluator

class EvaluateWeatherAlertUseCase {

    private val level2WeatherCodes = WeatherEvaluator.SEVERE_WEATHER_CODES
    private val level1WeatherCodes = WeatherEvaluator.RAIN_WEATHER_CODES

    fun calculateAlertLevel(
        weatherCode: Int,
        precipitationMm: Double,
        precipitationProb: Int,
        windSpeedKmh: Double
    ): WeatherAlertLevel {
        val isLevel2 = weatherCode in level2WeatherCodes ||
            precipitationProb >= WeatherEvaluator.PRECIP_PROB_BAHAYA ||
            precipitationMm >= WeatherEvaluator.PRECIP_MM_BAHAYA ||
            windSpeedKmh >= WeatherEvaluator.WIND_KMH_BAHAYA

        val isLevel1 = precipitationProb in WeatherEvaluator.PRECIP_PROB_WASPADA..<WeatherEvaluator.PRECIP_PROB_BAHAYA ||
            precipitationMm in WeatherEvaluator.PRECIP_MM_WASPADA..<WeatherEvaluator.PRECIP_MM_BAHAYA ||
            windSpeedKmh in WeatherEvaluator.WIND_KMH_WASPADA..<WeatherEvaluator.WIND_KMH_BAHAYA ||
            (weatherCode in level1WeatherCodes && (precipitationProb >= WeatherEvaluator.PRECIP_PROB_WASPADA || precipitationMm >= WeatherEvaluator.PRECIP_MM_WASPADA))

        return when {
            isLevel2 -> WeatherAlertLevel.LEVEL_2
            isLevel1 -> WeatherAlertLevel.LEVEL_1
            else -> WeatherAlertLevel.LEVEL_0
        }
    }

    operator fun invoke(
        cachedForecasts: List<HourlyForecast>,
        isOfflineClass: Boolean,
        currentTimeMillis: Long = System.currentTimeMillis()
    ): WeatherAlert {
        if (cachedForecasts.isEmpty()) {
            return WeatherAlert(
                level = WeatherAlertLevel.UNKNOWN,
                summaryText = FALLBACK_OFFLINE_TEXT,
                temperatureC = 0.0,
                precipitationProb = 0,
                hourlyForecasts = cachedForecasts
            )
        }

        val latestFetch = cachedForecasts.maxOfOrNull { it.fetchedAtEpochMillis } ?: 0L
        if ((currentTimeMillis - latestFetch) > STALENESS_THRESHOLD_MILLIS) {
            return WeatherAlert(
                level = WeatherAlertLevel.UNKNOWN,
                summaryText = FALLBACK_OFFLINE_TEXT,
                temperatureC = 0.0,
                precipitationProb = 0,
                hourlyForecasts = cachedForecasts
            )
        }

        val worstEntry = cachedForecasts.maxWithOrNull(
            compareBy<HourlyForecast> { entry ->
                when (calculateAlertLevel(entry.weatherCode, entry.precipitationMm, entry.precipitationProb, entry.windSpeedKmh)) {
                    WeatherAlertLevel.LEVEL_2 -> 2
                    WeatherAlertLevel.LEVEL_1 -> 1
                    else -> 0
                }
            }.thenBy { it.precipitationProb }
                .thenBy { it.precipitationMm }
                .thenBy { it.windSpeedKmh }
        ) ?: cachedForecasts.first()

        val highestLevel = calculateAlertLevel(
            weatherCode = worstEntry.weatherCode,
            precipitationMm = worstEntry.precipitationMm,
            precipitationProb = worstEntry.precipitationProb,
            windSpeedKmh = worstEntry.windSpeedKmh
        )

        val summaryText = if (!isOfflineClass) {
            "Kelas Daring - Cuaca luar saat ini ${worstEntry.temperatureC.toInt()}C (${worstEntry.precipitationProb}% hujan)."
        } else {
            when (highestLevel) {
                WeatherAlertLevel.LEVEL_2 -> {
                    "[Peringatan] Potensi hujan lebat/petir (${worstEntry.precipitationProb}%, ${worstEntry.temperatureC.toInt()}C) saat kuliah. Siapkan jas hujan dan berangkat lebih awal."
                }
                WeatherAlertLevel.LEVEL_1 -> {
                    "[Waspada] Potensi gerimis/berangin (${worstEntry.precipitationProb}%, ${worstEntry.temperatureC.toInt()}C) selama jam kuliah. Bawa payung."
                }
                WeatherAlertLevel.LEVEL_0 -> {
                    "[Aman] Cuaca kondusif (${worstEntry.temperatureC.toInt()}C, peluang hujan ${worstEntry.precipitationProb}%) selama jam kuliah."
                }
                WeatherAlertLevel.UNKNOWN -> {
                    FALLBACK_OFFLINE_TEXT
                }
            }
        }

        return WeatherAlert(
            level = highestLevel,
            summaryText = summaryText,
            temperatureC = worstEntry.temperatureC,
            precipitationProb = worstEntry.precipitationProb,
            hourlyForecasts = cachedForecasts,
            weatherCode = worstEntry.weatherCode,
            windSpeedKmh = worstEntry.windSpeedKmh,
            precipitationMm = worstEntry.precipitationMm
        )
    }

    operator fun invoke(
        currentWeather: CurrentWeather?,
        currentTimeMillis: Long = System.currentTimeMillis(),
        hourlyForecasts: List<HourlyForecast> = emptyList()
    ): WeatherAlert = evaluateCurrentWeather(currentWeather, currentTimeMillis, hourlyForecasts)

    fun evaluateCurrentWeather(
        currentWeather: CurrentWeather?,
        currentTimeMillis: Long = System.currentTimeMillis(),
        hourlyForecasts: List<HourlyForecast> = emptyList()
    ): WeatherAlert {
        if (currentWeather == null) {
            return WeatherAlert(
                level = WeatherAlertLevel.UNKNOWN,
                summaryText = FALLBACK_OFFLINE_TEXT,
                temperatureC = 0.0,
                precipitationProb = 0,
                hourlyForecasts = hourlyForecasts
            )
        }

        if ((currentTimeMillis - currentWeather.fetchedAtEpochMillis) > STALENESS_THRESHOLD_MILLIS) {
            return WeatherAlert(
                level = WeatherAlertLevel.UNKNOWN,
                summaryText = FALLBACK_OFFLINE_TEXT,
                temperatureC = 0.0,
                precipitationProb = 0,
                hourlyForecasts = hourlyForecasts
            )
        }

        val matchingHour = hourlyForecasts.find {
            it.timestampIso.take(13) == currentWeather.timestampIso.take(13)
        }
        val precipProb = matchingHour?.precipitationProb ?: when {
            currentWeather.precipitationMm >= WeatherEvaluator.PRECIP_MM_BAHAYA -> 80
            currentWeather.precipitationMm >= WeatherEvaluator.PRECIP_MM_WASPADA -> 50
            else -> 0
        }

        val level = calculateAlertLevel(
            weatherCode = currentWeather.weatherCode,
            precipitationMm = currentWeather.precipitationMm,
            precipitationProb = precipProb,
            windSpeedKmh = currentWeather.windSpeedKmh
        )

        val summaryText = when (level) {
            WeatherAlertLevel.LEVEL_2 -> {
                "[Peringatan] Cuaca saat ini: Hujan lebat/badai (${currentWeather.temperatureC.toInt()}C). Siapkan perlengkapan hujan."
            }
            WeatherAlertLevel.LEVEL_1 -> {
                "[Waspada] Cuaca saat ini: Berpotensi gerimis/berangin (${currentWeather.temperatureC.toInt()}C, angin ${currentWeather.windSpeedKmh.toInt()} km/j). Siapkan payung."
            }
            WeatherAlertLevel.LEVEL_0 -> {
                "[Aman] Cuaca saat ini kondusif (${currentWeather.temperatureC.toInt()}C, angin ${currentWeather.windSpeedKmh.toInt()} km/j). Nyaman untuk beraktivitas."
            }
            WeatherAlertLevel.UNKNOWN -> {
                FALLBACK_OFFLINE_TEXT
            }
        }

        return WeatherAlert(
            level = level,
            summaryText = summaryText,
            temperatureC = currentWeather.temperatureC,
            precipitationProb = precipProb,
            hourlyForecasts = hourlyForecasts,
            weatherCode = currentWeather.weatherCode,
            windSpeedKmh = currentWeather.windSpeedKmh,
            precipitationMm = currentWeather.precipitationMm
        )
    }

    companion object {
        const val STALENESS_THRESHOLD_MILLIS = 12 * 60 * 60 * 1000L // 12 hours
        const val FALLBACK_OFFLINE_TEXT = "Prakiraan cuaca tidak tersedia (mode offline)."
    }

    fun evaluateAssessment(currentWeather: CurrentWeather): WeatherAssessment {
        return WeatherEvaluator.evaluateCurrent(
            tempC = currentWeather.temperatureC,
            weatherCode = currentWeather.weatherCode,
            windKmh = currentWeather.windSpeedKmh,
            precipitationMm = currentWeather.precipitationMm
        )
    }

    fun evaluateAssessment(hourlyForecast: HourlyForecast): WeatherAssessment {
        return WeatherEvaluator.evaluateHourlyClass(
            tempC = hourlyForecast.temperatureC,
            precipProb = hourlyForecast.precipitationProb,
            weatherCode = hourlyForecast.weatherCode,
            windKmh = hourlyForecast.windSpeedKmh
        )
    }
}

fun AlertLevel.toWeatherAlertLevel(): WeatherAlertLevel = when (this) {
    AlertLevel.AMAN -> WeatherAlertLevel.LEVEL_0
    AlertLevel.WASPADA -> WeatherAlertLevel.LEVEL_1
    AlertLevel.BAHAYA -> WeatherAlertLevel.LEVEL_2
}

fun WeatherAlertLevel.toAlertLevel(): AlertLevel = when (this) {
    WeatherAlertLevel.LEVEL_0 -> AlertLevel.AMAN
    WeatherAlertLevel.LEVEL_1 -> AlertLevel.WASPADA
    WeatherAlertLevel.LEVEL_2 -> AlertLevel.BAHAYA
    WeatherAlertLevel.UNKNOWN -> AlertLevel.AMAN
}
