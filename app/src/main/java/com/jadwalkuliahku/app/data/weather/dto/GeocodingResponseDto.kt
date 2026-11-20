package com.jadwalkuliahku.app.data.weather.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GeocodingResponseDto(
    @SerialName("results") val results: List<GeocodingResultDto>? = null,
    @SerialName("generationtime_ms") val generationTimeMs: Double? = null
)

@Serializable
data class GeocodingResultDto(
    @SerialName("id") val id: Long,
    @SerialName("name") val name: String,
    @SerialName("latitude") val latitude: Double,
    @SerialName("longitude") val longitude: Double,
    @SerialName("elevation") val elevation: Double? = null,
    @SerialName("feature_code") val featureCode: String? = null,
    @SerialName("country_code") val countryCode: String? = null,
    @SerialName("country") val country: String? = null,
    @SerialName("admin1") val admin1: String? = null,
    @SerialName("admin2") val admin2: String? = null,
    @SerialName("admin3") val admin3: String? = null,
    @SerialName("admin4") val admin4: String? = null,
    @SerialName("timezone") val timezone: String? = null,
    @SerialName("population") val population: Long? = null
)
