package com.jadwalkuliahku.app.data.weather

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "current_weather_cache")
data class CurrentWeatherEntity(
    @PrimaryKey val id: Int = 1,
    val timestampIso: String,
    val temperatureC: Double,
    val relativeHumidity: Int,
    val apparentTemperatureC: Double,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val fetchedAtEpochMillis: Long
)
