package com.jadwalkuliahku.app.core.location

import android.content.Context
import android.location.Geocoder
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.domain.model.CampusLocation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withContext
import java.util.Locale

class LocationSearchHelper(
    private val context: Context,
    private val openMeteoApi: OpenMeteoApi,
    private val dispatchers: AppDispatchers = DefaultAppDispatchers()
) {
    internal var geocoderLookup: (suspend (String) -> List<CampusLocation>)? = null

    suspend fun search(query: String): List<CampusLocation> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return emptyList()

        // Stage 1: Regex coordinate parser
        val coordinateMatch = COORDINATE_REGEX.matchEntire(trimmed)
        if (coordinateMatch != null) {
            val lat = coordinateMatch.groupValues[1].toDoubleOrNull()
            val lon = coordinateMatch.groupValues[2].toDoubleOrNull()
            if (lat != null && lon != null && lat in -90.0..90.0 && lon in -180.0..180.0) {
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
        }

        if (trimmed.length < 2) return emptyList()

        val results = mutableListOf<CampusLocation>()

        // Stage 2: Match local presets
        val lowerQuery = trimmed.lowercase(Locale.ROOT)
        val matchedPresets = PRESET_CAMPUSES.filter { preset ->
            preset.location.name.lowercase(Locale.ROOT).contains(lowerQuery) ||
                preset.location.adminRegion?.lowercase(Locale.ROOT)?.contains(lowerQuery) == true ||
                preset.aliases.any { alias -> alias.contains(lowerQuery) || lowerQuery.contains(alias) }
        }.map { it.location }
        results.addAll(matchedPresets)

        // Stage 2 (cont): Call Open-Meteo Geocoding API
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
            // Gracefully handle network errors so presets and geocoder fallbacks remain accessible
        }

        // Stage 3: If results empty, fallback to Android Geocoder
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

        // Return distinct locations by "latitude,longitude"
        return results.distinctBy { "${it.latitude},${it.longitude}" }
    }

    suspend fun searchLocations(query: String): List<CampusLocation> = search(query)

    companion object {
        val COORDINATE_REGEX = Regex("""^\s*(-?\d+(?:\.\d+)?)\s*,\s*(-?\d+(?:\.\d+)?)\s*$""")

        private data class PresetCampus(
            val location: CampusLocation,
            val aliases: List<String> = emptyList()
        )

        private val PRESET_CAMPUSES = listOf(
            PresetCampus(
                location = CampusLocation(
                    id = 1001L,
                    name = "Polnes Samarinda",
                    latitude = -0.5350,
                    longitude = 117.1240,
                    country = "Indonesia",
                    adminRegion = "Kalimantan Timur",
                    subLabel = "Kalimantan Timur, Indonesia"
                ),
                aliases = listOf("polnes", "politeknik negeri samarinda", "samarinda")
            ),
            PresetCampus(
                location = CampusLocation(
                    id = 1002L,
                    name = "Unmul Samarinda",
                    latitude = -0.4682,
                    longitude = 117.1558,
                    country = "Indonesia",
                    adminRegion = "Kalimantan Timur",
                    subLabel = "Kalimantan Timur, Indonesia"
                ),
                aliases = listOf("unmul", "universitas mulawarman", "samarinda")
            ),
            PresetCampus(
                location = CampusLocation(
                    id = 1003L,
                    name = "Institut Teknologi Bandung",
                    latitude = -6.8915,
                    longitude = 107.6107,
                    country = "Indonesia",
                    adminRegion = "Jawa Barat",
                    subLabel = "Jawa Barat, Indonesia"
                ),
                aliases = listOf("itb", "bandung", "institut teknologi bandung")
            ),
            PresetCampus(
                location = CampusLocation(
                    id = 1004L,
                    name = "Universitas Indonesia",
                    latitude = -6.3621,
                    longitude = 106.8250,
                    country = "Indonesia",
                    adminRegion = "Jawa Barat",
                    subLabel = "Jawa Barat, Indonesia"
                ),
                aliases = listOf("ui", "depok", "jakarta", "universitas indonesia")
            ),
            PresetCampus(
                location = CampusLocation(
                    id = 1005L,
                    name = "Universitas Gadjah Mada",
                    latitude = -7.7709,
                    longitude = 110.3776,
                    country = "Indonesia",
                    adminRegion = "D.I. Yogyakarta",
                    subLabel = "D.I. Yogyakarta, Indonesia"
                ),
                aliases = listOf("ugm", "jogja", "yogyakarta", "universitas gadjah mada")
            ),
            PresetCampus(
                location = CampusLocation(
                    id = 1006L,
                    name = "Universitas Diponegoro",
                    latitude = -7.0512,
                    longitude = 110.4389,
                    country = "Indonesia",
                    adminRegion = "Jawa Tengah",
                    subLabel = "Jawa Tengah, Indonesia"
                ),
                aliases = listOf("undip", "semarang", "universitas diponegoro")
            ),
            PresetCampus(
                location = CampusLocation(
                    id = 1007L,
                    name = "Institut Teknologi Sepuluh Nopember",
                    latitude = -7.2824,
                    longitude = 112.7949,
                    country = "Indonesia",
                    adminRegion = "Jawa Timur",
                    subLabel = "Jawa Timur, Indonesia"
                ),
                aliases = listOf("its", "surabaya", "institut teknologi sepuluh nopember")
            ),
            PresetCampus(
                location = CampusLocation(
                    id = 1008L,
                    name = "Universitas Airlangga",
                    latitude = -7.2683,
                    longitude = 112.7583,
                    country = "Indonesia",
                    adminRegion = "Jawa Timur",
                    subLabel = "Jawa Timur, Indonesia"
                ),
                aliases = listOf("unair", "surabaya", "universitas airlangga")
            )
        )
    }
}
