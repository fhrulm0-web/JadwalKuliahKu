package com.jadwalkuliahku.app.data.weather.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PhotonResponseDto(
    @SerialName("type")
    val type: String? = null,
    @SerialName("features")
    val features: List<PhotonFeatureDto> = emptyList()
)

@Serializable
data class PhotonFeatureDto(
    @SerialName("type")
    val type: String? = null,
    @SerialName("geometry")
    val geometry: PhotonGeometryDto? = null,
    @SerialName("properties")
    val properties: PhotonPropertiesDto? = null
)

@Serializable
data class PhotonGeometryDto(
    @SerialName("type")
    val type: String? = null,
    @SerialName("coordinates")
    val coordinates: List<Double> = emptyList()
) {
    val longitude: Double?
        get() = coordinates.getOrNull(0)
    val latitude: Double?
        get() = coordinates.getOrNull(1)
}

@Serializable
data class PhotonPropertiesDto(
    @SerialName("osm_id")
    val osmId: Long? = null,
    @SerialName("osm_type")
    val osmType: String? = null,
    @SerialName("osm_key")
    val osmKey: String? = null,
    @SerialName("osm_value")
    val osmValue: String? = null,
    @SerialName("name")
    val name: String? = null,
    @SerialName("street")
    val street: String? = null,
    @SerialName("district")
    val district: String? = null,
    @SerialName("city")
    val city: String? = null,
    @SerialName("state")
    val state: String? = null,
    @SerialName("country")
    val country: String? = null,
    @SerialName("postcode")
    val postcode: String? = null,
    @SerialName("countrycode")
    val countryCode: String? = null
)
