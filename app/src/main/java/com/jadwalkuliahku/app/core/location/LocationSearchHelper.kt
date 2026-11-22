package com.jadwalkuliahku.app.core.location

import android.content.Context
import android.location.Geocoder
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.core.network.PhotonGeocodingApi
import com.jadwalkuliahku.app.domain.model.CampusLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.util.Locale

class LocationSearchHelper(
    private val context: Context,
    private val openMeteoApi: OpenMeteoApi,
    private val photonGeocodingApi: PhotonGeocodingApi? = null,
    private val dispatchers: AppDispatchers = DefaultAppDispatchers()
) {
    internal var geocoderLookup: (suspend (String) -> List<CampusLocation>)? = null

    suspend fun search(query: String): List<CampusLocation> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        // Stage 1: Check if input is direct coordinates or Google Maps URL
        val parsedCoords = parseCoordinatesOrMapsUrl(trimmed)
        if (parsedCoords != null) {
            val (lat, lon) = parsedCoords
            return listOf(
                CampusLocation(
                    id = 0L,
                    name = "Koordinat Kustom",
                    subLabel = "Lat: $lat, Lon: $lon",
                    latitude = lat,
                    longitude = lon,
                    adminRegion = "Lat: $lat, Lon: $lon"
                )
            )
        }

        if (trimmed.length < 2) return emptyList()

        val results = mutableListOf<CampusLocation>()

        // Stage 2: POI Search via Photon API (OpenStreetMap universities & colleges)
        if (photonGeocodingApi != null) {
            try {
                val photonResponse = photonGeocodingApi.search(query = trimmed, limit = 8)
                val photonLocations = photonResponse.features.mapNotNull { feature ->
                    val lat = feature.geometry?.latitude
                    val lon = feature.geometry?.longitude
                    val props = feature.properties
                    val name = props?.name
                    if (lat != null && lon != null && !name.isNullOrBlank()) {
                        val districtOrCity = props.city ?: props.district
                        val region = listOfNotNull(districtOrCity, props.state).joinToString(", ")
                        CampusLocation(
                            id = props.osmId ?: 0L,
                            name = name,
                            latitude = lat,
                            longitude = lon,
                            country = props.country,
                            adminRegion = props.state ?: props.city,
                            subLabel = listOfNotNull(props.street, region, props.country).joinToString(", ").ifEmpty { "$lat, $lon" }
                        )
                    } else null
                }
                results.addAll(photonLocations)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            }
        }

        // Stage 3: Fallback / complement with Open-Meteo Geocoding API
        if (results.size < 3) {
            try {
                val apiResponse = openMeteoApi.searchLocation(query = trimmed)
                val apiLocations = apiResponse.results?.map { dto ->
                    val region = dto.admin1 ?: dto.admin2
                    CampusLocation(
                        id = dto.id,
                        name = dto.name,
                        latitude = dto.latitude,
                        longitude = dto.longitude,
                        country = dto.country,
                        adminRegion = region,
                        subLabel = listOfNotNull(region, dto.country).joinToString(", ")
                    )
                } ?: emptyList()
                results.addAll(apiLocations)
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            }
        }

        // Stage 4: If results still empty, fallback to Android Geocoder
        val customGeocoder = geocoderLookup
        if (results.isEmpty()) {
            if (customGeocoder != null) {
                try {
                    results.addAll(customGeocoder(trimmed))
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                }
            } else {
                val isAvailable = try {
                    Geocoder.isPresent()
                } catch (_: Throwable) {
                    false
                }
                if (isAvailable) {
                    try {
                        val geocoderResults = withContext(dispatchers.io) {
                            val geocoder = Geocoder(context, Locale("id", "ID"))
                            @Suppress("DEPRECATION")
                            geocoder.getFromLocationName(trimmed, 5)
                        }?.mapIndexed { index, address ->
                            val admin = address.adminArea ?: address.subAdminArea
                            val country = address.countryName
                            val name = address.featureName ?: address.locality ?: address.subAdminArea ?: trimmed
                            CampusLocation(
                                id = index.toLong(),
                                name = name,
                                latitude = address.latitude,
                                longitude = address.longitude,
                                country = country,
                                adminRegion = admin,
                                subLabel = listOfNotNull(admin, country).joinToString(", ").ifEmpty {
                                    address.getAddressLine(0) ?: "Lat: ${address.latitude}, Lon: ${address.longitude}"
                                }
                            )
                        } ?: emptyList()
                        results.addAll(geocoderResults)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                    }
                }
            }
        }

        // Deduplicate distinct locations by latitude,longitude
        return results.distinctBy { "${it.latitude},${it.longitude}" }
    }

    suspend fun searchLocations(query: String): List<CampusLocation> = search(query)

    companion object {
        val COORDINATE_REGEX = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?)\s*$""")
        val GOOGLE_MAPS_URL_REGEX = Regex("""(?:maps\.google\.[a-z.]+|google\.[a-z.]+/maps|maps\.app\.goo\.gl|goo\.gl/maps).*?(?:[?&]q=|@|loc:)(-?\d+(?:\.\d+)?)[,\s]+(-?\d+(?:\.\d+)?)""")

        fun parseCoordinatesOrMapsUrl(input: String): Pair<Double, Double>? {
            val trimmed = input.trim()
            val coordMatch = COORDINATE_REGEX.matchEntire(trimmed)
            if (coordMatch != null) {
                val lat = coordMatch.groupValues[1].toDoubleOrNull()
                val lon = coordMatch.groupValues[2].toDoubleOrNull()
                if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                    return Pair(lat, lon)
                }
            }
            val urlMatch = GOOGLE_MAPS_URL_REGEX.find(trimmed)
            if (urlMatch != null) {
                val lat = urlMatch.groupValues[1].toDoubleOrNull()
                val lon = urlMatch.groupValues[2].toDoubleOrNull()
                if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                    return Pair(lat, lon)
                }
            }
            return null
        }
    }
}
