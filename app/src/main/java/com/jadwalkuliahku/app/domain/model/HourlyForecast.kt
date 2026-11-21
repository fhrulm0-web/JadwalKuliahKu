package com.jadwalkuliahku.app.domain.model

data class HourlyForecast(
    val timestampIso: String,
    val temperatureC: Double,
    val precipitationProb: Int,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val fetchedAtEpochMillis: Long
)
