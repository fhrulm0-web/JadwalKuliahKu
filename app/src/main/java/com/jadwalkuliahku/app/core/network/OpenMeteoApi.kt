package com.jadwalkuliahku.app.core.network

import com.jadwalkuliahku.app.data.weather.dto.ForecastResponseDto
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResponseDto
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Url

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun getHourlyForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = DEFAULT_CURRENT_PARAMS,
        @Query("hourly") hourly: String = DEFAULT_HOURLY_PARAMS,
        @Query("timezone") timezone: String = DEFAULT_TIMEZONE,
        @Query("forecast_days") forecastDays: Int = DEFAULT_FORECAST_DAYS,
        @Query("past_days") pastDays: Int = DEFAULT_PAST_DAYS
    ): ForecastResponseDto

    @GET
    suspend fun searchLocation(
        @Url url: String = GEOCODING_BASE_URL,
        @Query("name") query: String,
        @Query("count") count: Int = DEFAULT_SEARCH_COUNT,
        @Query("language") language: String = DEFAULT_SEARCH_LANGUAGE,
        @Query("format") format: String = DEFAULT_SEARCH_FORMAT
    ): GeocodingResponseDto

    companion object {
        const val BASE_URL = "https://api.open-meteo.com/"
        const val GEOCODING_BASE_URL = "https://geocoding-api.open-meteo.com/v1/search"
        const val DEFAULT_CURRENT_PARAMS = "temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m"
        const val DEFAULT_HOURLY_PARAMS = "temperature_2m,precipitation_probability,precipitation,weather_code,wind_speed_10m"
        const val DEFAULT_TIMEZONE = "auto"
        const val DEFAULT_FORECAST_DAYS = 3
        const val DEFAULT_PAST_DAYS = 1
        const val DEFAULT_SEARCH_COUNT = 5
        const val DEFAULT_SEARCH_LANGUAGE = "id"
        const val DEFAULT_SEARCH_FORMAT = "json"
    }
}
