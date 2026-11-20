package com.jadwalkuliahku.app.data.weather

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "weather_cache")
data class WeatherCacheEntity(
    @PrimaryKey val timestampIso: String,
    val temperatureC: Double,
    val precipitationProb: Int,
    val precipitationMm: Double,
    val windSpeedKmh: Double,
    val weatherCode: Int,
    val fetchedAtEpochMillis: Long
)
