package com.jadwalkuliahku.app.domain.model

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
    val precipitationProb: Int
)
