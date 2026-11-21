package com.jadwalkuliahku.app.domain.model

import com.jadwalkuliahku.app.data.weather.WeatherCacheEntity

enum class WeatherAlertLevel {
    LEVEL_0,
    LEVEL_1,
    LEVEL_2,
    UNKNOWN
}

data class WeatherAlert(
    val level: WeatherAlertLevel,
    val summaryText: String,
    val temperatureC: Double,
    val precipitationProb: Int,
    val hourlyForecasts: List<WeatherCacheEntity> = emptyList(),
    val weatherCode: Int = 0,
    val windSpeedKmh: Double = 0.0,
    val precipitationMm: Double = 0.0
)
