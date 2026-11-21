package com.jadwalkuliahku.app.domain.usecase

import com.jadwalkuliahku.app.data.weather.CurrentWeatherEntity
import com.jadwalkuliahku.app.data.weather.WeatherCacheEntity
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel

class EvaluateWeatherAlertUseCase {

    private val level2WeatherCodes = setOf(61, 63, 65, 66, 67, 81, 82, 95, 96, 99)
    private val level1WeatherCodes = setOf(45, 48, 51, 53, 55, 80)

    operator fun invoke(
        cachedForecasts: List<WeatherCacheEntity>,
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
            compareBy<WeatherCacheEntity> { entry ->
                when {
                    entry.weatherCode in level2WeatherCodes || entry.precipitationProb >= 70 || entry.precipitationMm >= 2.0 -> 2
                    entry.weatherCode in level1WeatherCodes || entry.precipitationProb in 40..69 || entry.windSpeedKmh >= 30.0 -> 1
                    else -> 0
                }
            }.thenBy { it.precipitationProb }
                .thenBy { it.precipitationMm }
                .thenBy { it.windSpeedKmh }
        ) ?: cachedForecasts.first()

        val highestLevel = when {
            worstEntry.weatherCode in level2WeatherCodes || worstEntry.precipitationProb >= 70 || worstEntry.precipitationMm >= 2.0 -> {
                WeatherAlertLevel.LEVEL_2
            }
            worstEntry.weatherCode in level1WeatherCodes || worstEntry.precipitationProb in 40..69 || worstEntry.windSpeedKmh >= 30.0 -> {
                WeatherAlertLevel.LEVEL_1
            }
            else -> {
                WeatherAlertLevel.LEVEL_0
            }
        }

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
        currentWeather: CurrentWeatherEntity?,
        currentTimeMillis: Long = System.currentTimeMillis(),
        hourlyForecasts: List<WeatherCacheEntity> = emptyList()
    ): WeatherAlert = evaluateCurrentWeather(currentWeather, currentTimeMillis, hourlyForecasts)

    fun evaluateCurrentWeather(
        currentWeather: CurrentWeatherEntity?,
        currentTimeMillis: Long = System.currentTimeMillis(),
        hourlyForecasts: List<WeatherCacheEntity> = emptyList()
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
            currentWeather.precipitationMm >= 2.0 -> 80
            currentWeather.precipitationMm > 0.0 -> 50
            else -> 0
        }

        val level = when {
            currentWeather.weatherCode in level2WeatherCodes || currentWeather.precipitationMm >= 2.0 || precipProb >= 70 -> {
                WeatherAlertLevel.LEVEL_2
            }
            currentWeather.weatherCode in level1WeatherCodes || currentWeather.precipitationMm > 0.0 || currentWeather.windSpeedKmh >= 30.0 || precipProb in 40..69 -> {
                WeatherAlertLevel.LEVEL_1
            }
            else -> {
                WeatherAlertLevel.LEVEL_0
            }
        }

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
}
