package com.jadwalkuliahku.app.domain.model

data class CurrentWeather(
    val timestampIso: String,
    val temperatureC: Double,
    val relativeHumidity: Int,
    val apparentTemperatureC: Double,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val fetchedAtEpochMillis: Long
)
