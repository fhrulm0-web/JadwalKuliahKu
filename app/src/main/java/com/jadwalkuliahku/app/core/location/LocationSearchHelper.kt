package com.jadwalkuliahku.app.core.location

import android.content.Context
import android.location.Geocoder
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.core.network.NetworkClient
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.core.network.PhotonGeocodingApi
import com.jadwalkuliahku.app.domain.model.CampusLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.util.Locale

class LocationSearchHelper(
    private val context: Context,
    private val openMeteoApi: OpenMeteoApi,
    private val photonGeocodingApi: PhotonGeocodingApi? = null,
    private val dispatchers: AppDispatchers = DefaultAppDispatchers()
) {
    internal var geocoderLookup: (suspend (String) -> List<CampusLocation>)? = null
    internal var redirectResolver: (suspend (String) -> String?)? = null
    internal var reverseGeocoderLookup: (suspend (Double, Double) -> CampusLocation?)? = null

    suspend fun resolveLocationFromCoordinates(latitude: Double, longitude: Double): CampusLocation {
        val custom = reverseGeocoderLookup
        if (custom != null) {
            val res = custom(latitude, longitude)
            if (res != null) return res
        }

        // 1. Android Geocoder
        val isGeocoderAvailable = try {
            Geocoder.isPresent()
        } catch (_: Throwable) {
            false
        }

        if (isGeocoderAvailable) {
            try {
                val address = withContext(dispatchers.io) {
                    val geocoder = Geocoder(context, Locale("id", "ID"))
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
                }
                if (address != null) {
                    val area = address.subLocality ?: address.locality ?: address.subAdminArea
                    val city = address.locality ?: address.subAdminArea
                    val admin = address.adminArea
                    val name = listOfNotNull(area, city).distinct().joinToString(", ").ifEmpty {
                        address.featureName ?: "Lokasi GPS"
                    }
                    val subLabel = listOfNotNull(address.getAddressLine(0), admin, address.countryName)
                        .distinct()
                        .joinToString(", ")
                        .ifEmpty { String.format(Locale.US, "GPS: %.4f, %.4f", latitude, longitude) }

                    return CampusLocation(
                        id = System.currentTimeMillis(),
                        name = name,
                        latitude = latitude,
                        longitude = longitude,
                        adminRegion = admin,
                        country = address.countryName,
                        subLabel = subLabel
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            }
        }

        // 2. Photon Reverse Geocoding
        if (photonGeocodingApi != null) {
            try {
                val response = photonGeocodingApi.reverseGeocode(latitude = latitude, longitude = longitude)
                val feature = response.features.firstOrNull()
                if (feature != null) {
                    val props = feature.properties
                    val name = props?.name ?: props?.district ?: props?.city ?: "Lokasi GPS"
                    val districtOrCity = props?.city ?: props?.district
                    val region = listOfNotNull(districtOrCity, props?.state).joinToString(", ")
                    val subLabel = listOfNotNull(props?.street, region, props?.country).joinToString(", ").ifEmpty {
                        String.format(Locale.US, "GPS: %.4f, %.4f", latitude, longitude)
                    }
                    return CampusLocation(
                        id = props?.osmId ?: System.currentTimeMillis(),
                        name = name,
                        latitude = latitude,
                        longitude = longitude,
                        country = props?.country,
                        adminRegion = props?.state ?: props?.city,
                        subLabel = subLabel
                    )
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
            }
        }

        // 3. Fallback
        return CampusLocation(
            id = System.currentTimeMillis(),
            name = "Lokasi GPS",
            latitude = latitude,
            longitude = longitude,
            subLabel = String.format(Locale.US, "GPS: %.4f, %.4f", latitude, longitude)
        )
    }

    suspend fun search(query: String): List<CampusLocation> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        // Stage 1: Check if input is direct coordinates, DMS, geo: URI, or Google Maps URL
        var parsedCoords = parseCoordinatesOrMapsUrl(trimmed)
        if (parsedCoords == null && isShortMapsUrl(trimmed)) {
            val resolvedUrl = resolveShortUrl(trimmed)
            if (resolvedUrl != null) {
                parsedCoords = parseCoordinatesOrMapsUrl(resolvedUrl)
            }
        }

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

    private suspend fun resolveShortUrl(url: String): String? {
        val custom = redirectResolver
        if (custom != null) return custom(url)

        return withContext(dispatchers.io) {
            try {
                val client = NetworkClient.createGeocodingOkHttpClient().newBuilder()
                    .followRedirects(false)
                    .followSslRedirects(false)
                    .build()
                val request = Request.Builder()
                    .url(url)
                    .head()
                    .build()
                client.newCall(request).execute().use { response ->
                    val locationHeader = response.header("Location") ?: response.header("location")
                    locationHeader
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    companion object {
        val COORDINATE_COMMA_REGEX = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?)\s*$""")
        val COORDINATE_SPACE_REGEX = Regex("""^\s*(-?\d+(?:\.\d+)?)\s+([+-]?\d+(?:\.\d+)?)\s*$""")
        val GEO_URI_REGEX = Regex("""^geo:(?:0,0\?q=)?(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?).*$""", RegexOption.IGNORE_CASE)
        val GOOGLE_MAPS_URL_REGEX = Regex("""(?:maps\.google\.[a-z.]+|google\.[a-z.]+/maps|maps\.app\.goo\.gl|goo\.gl/maps).*?(?:[?&]q=|@|loc:)(-?\d+(?:\.\d+)?)[,\s]+(-?\d+(?:\.\d+)?)""")
        val SHORT_MAPS_URL_REGEX = Regex("""https?://(?:maps\.app\.goo\.gl|goo\.gl/maps)/[a-zA-Z0-9_-]+""", RegexOption.IGNORE_CASE)
        val DMS_TOKEN_REGEX = Regex("""(\d+(?:\.\d+)?)[°\s]+(\d+(?:\.\d+)?)[′'\s]+(\d+(?:\.\d+)?)[″"]?\s*([NSEWnsew])""")

        fun isShortMapsUrl(input: String): Boolean = SHORT_MAPS_URL_REGEX.containsMatchIn(input.trim())

        fun parseCoordinatesOrMapsUrl(input: String): Pair<Double, Double>? {
            val trimmed = input.trim()

            // 1. Standard comma separated: -0.534, 117.124
            val commaMatch = COORDINATE_COMMA_REGEX.matchEntire(trimmed)
            if (commaMatch != null) {
                val lat = commaMatch.groupValues[1].toDoubleOrNull()
                val lon = commaMatch.groupValues[2].toDoubleOrNull()
                if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                    return Pair(lat, lon)
                }
            }

            // 2. Space separated: -0.534 117.124
            val spaceMatch = COORDINATE_SPACE_REGEX.matchEntire(trimmed)
            if (spaceMatch != null) {
                val lat = spaceMatch.groupValues[1].toDoubleOrNull()
                val lon = spaceMatch.groupValues[2].toDoubleOrNull()
                if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                    return Pair(lat, lon)
                }
            }

            // 3. geo: URI: geo:-0.534,117.124
            val geoMatch = GEO_URI_REGEX.matchEntire(trimmed)
            if (geoMatch != null) {
                val lat = geoMatch.groupValues[1].toDoubleOrNull()
                val lon = geoMatch.groupValues[2].toDoubleOrNull()
                if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                    return Pair(lat, lon)
                }
            }

            // 4. DMS coordinates: e.g. 0°32'03.1"S 117°07'28.2"E
            val dmsTokens = DMS_TOKEN_REGEX.findAll(trimmed).toList()
            if (dmsTokens.size >= 2) {
                fun toDecimal(m: MatchResult): Pair<Double, Char>? {
                    val deg = m.groupValues[1].toDoubleOrNull() ?: return null
                    val min = m.groupValues[2].toDoubleOrNull() ?: return null
                    val sec = m.groupValues[3].toDoubleOrNull() ?: return null
                    val dir = m.groupValues[4].trim().uppercase().firstOrNull() ?: return null
                    var dec = deg + (min / 60.0) + (sec / 3600.0)
                    if (dir == 'S' || dir == 'W') dec = -dec
                    return Pair(dec, dir)
                }
                val first = toDecimal(dmsTokens[0])
                val second = toDecimal(dmsTokens[1])
                if (first != null && second != null) {
                    val lat = if (first.second == 'N' || first.second == 'S') first.first else if (second.second == 'N' || second.second == 'S') second.first else null
                    val lon = if (first.second == 'E' || first.second == 'W') first.first else if (second.second == 'E' || second.second == 'W') second.first else null
                    if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
                        return Pair(lat, lon)
                    }
                }
            }

            // 5. Standard Google Maps URL containing @lat,lon or ?q=lat,lon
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
