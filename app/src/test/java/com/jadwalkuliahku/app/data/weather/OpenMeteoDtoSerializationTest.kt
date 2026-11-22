package com.jadwalkuliahku.app.data.weather

import com.jadwalkuliahku.app.core.network.NetworkClient
import com.jadwalkuliahku.app.data.weather.dto.ForecastResponseDto
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenMeteoDtoSerializationTest {

    private val json = NetworkClient.json

    @Test
    fun parseForecastResponse_withValidPayload_deserializesCorrectly() {
        val payload = """
            {
                "latitude": -6.9147,
                "longitude": 107.6098,
                "generationtime_ms": 0.045,
                "utc_offset_seconds": 25200,
                "timezone": "Asia/Jakarta",
                "timezone_abbreviation": "WIB",
                "elevation": 725.0,
                "current": {
                    "time": "2026-11-20T10:00",
                    "interval": 900,
                    "temperature_2m": 25.5,
                    "relative_humidity_2m": 72,
                    "apparent_temperature": 26.8,
                    "precipitation": 0.5,
                    "weather_code": 61,
                    "wind_speed_10m": 12.3
                },
                "hourly_units": {
                    "time": "iso8601",
                    "temperature_2m": "°C",
                    "precipitation_probability": "%",
                    "precipitation": "mm",
                    "weather_code": "wmo code",
                    "wind_speed_10m": "km/h"
                },
                "hourly": {
                    "time": [
                        "2026-11-20T00:00",
                        "2026-11-20T01:00",
                        "2026-11-20T02:00"
                    ],
                    "temperature_2m": [22.4, 21.8, 21.2],
                    "precipitation_probability": [15, 65, 80],
                    "precipitation": [0.0, 1.2, 3.5],
                    "weather_code": [1, 51, 65],
                    "wind_speed_10m": [8.2, 12.0, 25.4]
                },
                "extra_unknown_field_123": "ignore_me"
            }
        """.trimIndent()

        val response = json.decodeFromString<ForecastResponseDto>(payload)

        assertEquals(-6.9147, response.latitude ?: 0.0, 0.0001)
        assertEquals(107.6098, response.longitude ?: 0.0, 0.0001)
        assertEquals("Asia/Jakarta", response.timezone)

        assertNotNull(response.current)
        val current = response.current!!
        assertEquals("2026-11-20T10:00", current.time)
        assertEquals(900, current.interval)
        assertEquals(25.5, current.temperature2m, 0.01)
        assertEquals(72, current.relativeHumidity2m)
        assertEquals(26.8, current.apparentTemperature, 0.01)
        assertEquals(0.5, current.precipitation, 0.01)
        assertEquals(61, current.weatherCode)
        assertEquals(12.3, current.windSpeed10m, 0.01)

        assertNotNull(response.hourly)
        val hourly = response.hourly!!
        assertEquals(3, hourly.time.size)
        assertEquals("2026-11-20T00:00", hourly.time[0])
        assertEquals(22.4, hourly.temperature2m[0], 0.01)
        assertEquals(15, hourly.precipitationProbability[0])
        assertEquals(0.0, hourly.precipitation[0], 0.01)
        assertEquals(1, hourly.weatherCode[0])
        assertEquals(8.2, hourly.windSpeed10m[0], 0.01)

        assertEquals(65, hourly.precipitationProbability[1])
        assertEquals(65, hourly.weatherCode[2])
    }

    @Test
    fun parseGeocodingResponse_withValidPayload_deserializesCorrectly() {
        val payload = """
            {
                "results": [
                    {
                        "id": 1642911,
                        "name": "Institut Teknologi Bandung",
                        "latitude": -6.8915,
                        "longitude": 107.6107,
                        "elevation": 768.0,
                        "feature_code": "SCH",
                        "country_code": "ID",
                        "admin1_id": 1643084,
                        "country": "Indonesia",
                        "admin1": "Jawa Barat",
                        "admin2": "Kota Bandung",
                        "timezone": "Asia/Jakarta"
                    }
                ],
                "generationtime_ms": 0.25,
                "some_future_api_field": 42
            }
        """.trimIndent()

        val response = json.decodeFromString<GeocodingResponseDto>(payload)

        assertNotNull(response.results)
        assertEquals(1, response.results?.size)

        val first = response.results!!.first()
        assertEquals(1642911L, first.id)
        assertEquals("Institut Teknologi Bandung", first.name)
        assertEquals(-6.8915, first.latitude, 0.0001)
        assertEquals(107.6107, first.longitude, 0.0001)
        assertEquals("Indonesia", first.country)
        assertEquals("Jawa Barat", first.admin1)
        assertEquals("Kota Bandung", first.admin2)
    }

    @Test
    fun parseGeocodingResponse_withEmptyResults_handlesGracefully() {
        val payload = """
            {
                "generationtime_ms": 0.12
            }
        """.trimIndent()

        val response = json.decodeFromString<GeocodingResponseDto>(payload)
        assertTrue(response.results.isNullOrEmpty())
    }

    @Test
    fun parseForecastResponse_withStreamlinedParams_deserializesWithDefaults() {
        val payload = """
            {
                "latitude": -6.9147,
                "longitude": 107.6098,
                "timezone": "auto",
                "current": {
                    "time": "2026-11-20T10:00",
                    "temperature_2m": 25.5,
                    "precipitation": 0.5,
                    "weather_code": 61,
                    "wind_speed_10m": 12.3
                },
                "hourly": {
                    "time": ["2026-11-20T10:00"],
                    "temperature_2m": [25.5],
                    "precipitation_probability": [40],
                    "weather_code": [61],
                    "wind_speed_10m": [12.3]
                }
            }
        """.trimIndent()

        val response = json.decodeFromString<ForecastResponseDto>(payload)
        assertNotNull(response.current)
        assertEquals(25.5, response.current!!.temperature2m, 0.01)
        assertEquals(0.5, response.current!!.precipitation, 0.01)
        assertEquals(61, response.current!!.weatherCode)
        assertEquals(12.3, response.current!!.windSpeed10m, 0.01)
        assertEquals(0, response.current!!.relativeHumidity2m)
        assertEquals(0.0, response.current!!.apparentTemperature, 0.01)

        assertNotNull(response.hourly)
        assertEquals(listOf(40), response.hourly!!.precipitationProbability)
        assertTrue(response.hourly!!.precipitation.isEmpty())
    }

    @Test
    fun openMeteoApi_defaultConstantsMatchSpec() {
        assertEquals(
            "temperature_2m,precipitation,weather_code,wind_speed_10m",
            com.jadwalkuliahku.app.core.network.OpenMeteoApi.DEFAULT_CURRENT_PARAMS
        )
        assertEquals(
            "temperature_2m,precipitation_probability,weather_code,wind_speed_10m",
            com.jadwalkuliahku.app.core.network.OpenMeteoApi.DEFAULT_HOURLY_PARAMS
        )
        assertEquals("auto", com.jadwalkuliahku.app.core.network.OpenMeteoApi.DEFAULT_TIMEZONE)
        assertEquals(2, com.jadwalkuliahku.app.core.network.OpenMeteoApi.DEFAULT_FORECAST_DAYS)
    }
}
