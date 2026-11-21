package com.jadwalkuliahku.app.data.weather

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.jadwalkuliahku.app.domain.model.CurrentWeather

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

fun CurrentWeatherEntity.toDomain(): CurrentWeather = CurrentWeather(
    timestampIso = timestampIso,
    temperatureC = temperatureC,
    relativeHumidity = relativeHumidity,
    apparentTemperatureC = apparentTemperatureC,
    precipitationMm = precipitationMm,
    windSpeedKmh = windSpeedKmh,
    weatherCode = weatherCode,
    fetchedAtEpochMillis = fetchedAtEpochMillis
)
