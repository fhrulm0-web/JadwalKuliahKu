package com.jadwalkuliahku.app.core.location

import android.content.Context
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.core.network.PhotonGeocodingApi
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResponseDto
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResultDto
import com.jadwalkuliahku.app.data.weather.dto.PhotonFeatureDto
import com.jadwalkuliahku.app.data.weather.dto.PhotonGeometryDto
import com.jadwalkuliahku.app.data.weather.dto.PhotonPropertiesDto
import com.jadwalkuliahku.app.data.weather.dto.PhotonResponseDto
import com.jadwalkuliahku.app.domain.model.CampusLocation
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class LocationSearchHelperTest {

    private val testDispatcher = StandardTestDispatcher()
    private val appDispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private val context: Context = mockk(relaxed = true)
    private val openMeteoApi: OpenMeteoApi = mockk(relaxed = true)
    private val photonGeocodingApi: PhotonGeocodingApi = mockk(relaxed = true)

    private lateinit var helper: LocationSearchHelper

    @Before
    fun setUp() {
        helper = LocationSearchHelper(
            context = context,
            openMeteoApi = openMeteoApi,
            photonGeocodingApi = photonGeocodingApi,
            dispatchers = appDispatchers
        )
    }

    @Test
    fun `stage 1 coordinate parser returns custom location for valid coordinates`() = runTest(testDispatcher) {
        val result = helper.search("-0.5350, 117.1240")
        assertEquals(1, result.size)
        val location = result.first()
        assertEquals("Koordinat Kustom", location.name)
        assertEquals("Lat: -0.535, Lon: 117.124", location.subLabel)
        assertEquals(-0.5350, location.latitude, 0.0001)
        assertEquals(117.1240, location.longitude, 0.0001)
    }

    @Test
    fun `stage 1 coordinate parser handles leading and trailing whitespaces`() = runTest(testDispatcher) {
        val result = helper.search("   -7.77  ,   110.38   ")
        assertEquals(1, result.size)
        val location = result.first()
        assertEquals("Koordinat Kustom", location.name)
        assertEquals(-7.77, location.latitude, 0.001)
        assertEquals(110.38, location.longitude, 0.001)
    }

    @Test
    fun `stage 1 coordinate parser boundaries -90 to 90 and -180 to 180`() = runTest(testDispatcher) {
        val minResult = helper.search("-90.0, -180.0")
        assertEquals(1, minResult.size)
        assertEquals(-90.0, minResult.first().latitude, 0.001)
        assertEquals(-180.0, minResult.first().longitude, 0.001)

        val maxResult = helper.search("90.0, 180.0")
        assertEquals(1, maxResult.size)
        assertEquals(90.0, maxResult.first().latitude, 0.001)
        assertEquals(180.0, maxResult.first().longitude, 0.001)
    }

    @Test
    fun `stage 1 google maps url with query param q extracts coordinates`() = runTest(testDispatcher) {
        val url = "https://www.google.com/maps?q=-0.533999,117.124946"
        val result = helper.search(url)
        assertEquals(1, result.size)
        val location = result.first()
        assertEquals("Koordinat Kustom", location.name)
        assertEquals(-0.533999, location.latitude, 0.0001)
        assertEquals(117.124946, location.longitude, 0.0001)
    }

    @Test
    fun `stage 1 google maps url with at sign extracts coordinates`() = runTest(testDispatcher) {
        val url = "https://www.google.com/maps/place/Polnes/@-0.5350,117.1240,17z/data=..."
        val result = helper.search(url)
        assertEquals(1, result.size)
        val location = result.first()
        assertEquals(-0.5350, location.latitude, 0.0001)
        assertEquals(117.1240, location.longitude, 0.0001)
    }

    @Test
    fun `stage 1 space separated coordinates extract correctly`() = runTest(testDispatcher) {
        val result = helper.search("-0.5350 117.1240")
        assertEquals(1, result.size)
        val location = result.first()
        assertEquals(-0.5350, location.latitude, 0.0001)
        assertEquals(117.1240, location.longitude, 0.0001)
    }

    @Test
    fun `stage 1 geo uri extracts coordinates`() = runTest(testDispatcher) {
        val result = helper.search("geo:-0.5350,117.1240")
        assertEquals(1, result.size)
        val location = result.first()
        assertEquals(-0.5350, location.latitude, 0.0001)
        assertEquals(117.1240, location.longitude, 0.0001)
    }

    @Test
    fun `stage 1 dms coordinates extract decimal latitude and longitude`() = runTest(testDispatcher) {
        // 0 deg 32 min 03.1 sec S = -(0 + 32/60 + 3.1/3600) = -0.534194
        // 117 deg 07 min 28.2 sec E = 117 + 7/60 + 28.2/3600 = 117.1245
        val result = helper.search("""0°32'03.1"S 117°07'28.2"E""")
        assertEquals(1, result.size)
        val location = result.first()
        assertEquals(-0.5342, location.latitude, 0.001)
        assertEquals(117.1245, location.longitude, 0.001)
    }

    @Test
    fun `stage 1 shortened maps app goo gl url resolves via redirect`() = runTest(testDispatcher) {
        helper.redirectResolver = { shortUrl ->
            if (shortUrl.contains("maps.app.goo.gl")) {
                "https://www.google.com/maps/place/Polnes/@-0.5350,117.1240,17z"
            } else null
        }
        val result = helper.search("https://maps.app.goo.gl/XYZ12345")
        assertEquals(1, result.size)
        val location = result.first()
        assertEquals(-0.5350, location.latitude, 0.0001)
        assertEquals(117.1240, location.longitude, 0.0001)
    }

    @Test
    fun `resolveLocationFromCoordinates uses custom reverse geocoder when available`() = runTest(testDispatcher) {
        helper.reverseGeocoderLookup = { lat, lon ->
            CampusLocation(
                id = 123L,
                name = "Gunung Panjang, Samarinda",
                latitude = lat,
                longitude = lon,
                subLabel = "Kalimantan Timur, Indonesia"
            )
        }
        val location = helper.resolveLocationFromCoordinates(-0.5342, 117.1245)
        assertEquals("Gunung Panjang, Samarinda", location.name)
        assertEquals(-0.5342, location.latitude, 0.0001)
        assertEquals(117.1245, location.longitude, 0.0001)
    }

    @Test
    fun `resolveLocationFromCoordinates falls back to photon reverse when geocoder unavailable`() = runTest(testDispatcher) {
        val photonReverse = PhotonResponseDto(
            features = listOf(
                PhotonFeatureDto(
                    geometry = PhotonGeometryDto(coordinates = listOf(117.1245, -0.5342)),
                    properties = PhotonPropertiesDto(
                        osmId = 999L,
                        name = "Samarinda Seberang",
                        city = "Samarinda",
                        state = "Kalimantan Timur",
                        country = "Indonesia"
                    )
                )
            )
        )
        coEvery { photonGeocodingApi.reverseGeocode(-0.5342, 117.1245, any()) } returns photonReverse

        val location = helper.resolveLocationFromCoordinates(-0.5342, 117.1245)
        assertEquals("Samarinda Seberang", location.name)
        assertEquals(-0.5342, location.latitude, 0.0001)
        assertEquals(117.1245, location.longitude, 0.0001)
    }

    @Test
    fun `resolveLocationFromCoordinates falls back gracefully to default coordinate label on network failure`() = runTest(testDispatcher) {
        coEvery { photonGeocodingApi.reverseGeocode(any(), any(), any()) } throws IOException("Network unreachable")

        val location = helper.resolveLocationFromCoordinates(-0.5342, 117.1245)
        assertEquals("Lokasi GPS", location.name)
        assertEquals(-0.5342, location.latitude, 0.0001)
        assertEquals(117.1245, location.longitude, 0.0001)
        assertTrue(location.subLabel?.contains("GPS:") == true)
    }

    @Test
    fun `stage 2 photon poi search returns campus locations`() = runTest(testDispatcher) {
        val photonResponse = PhotonResponseDto(
            features = listOf(
                PhotonFeatureDto(
                    geometry = PhotonGeometryDto(coordinates = listOf(117.1249, -0.5339)),
                    properties = PhotonPropertiesDto(
                        osmId = 303288204L,
                        name = "Politeknik Negeri Samarinda",
                        street = "Cipto Mangun Kusumo",
                        district = "Gunung Panjang",
                        city = "Samarinda",
                        state = "Kalimantan Timur",
                        country = "Indonesia"
                    )
                )
            )
        )
        coEvery { photonGeocodingApi.search(query = "polnes", limit = any(), lang = any()) } returns photonResponse
        coEvery { openMeteoApi.searchLocation(any(), any(), any(), any(), any()) } returns GeocodingResponseDto(null)

        val results = helper.search("polnes")
        assertFalse(results.isEmpty())
        val first = results.first()
        assertEquals("Politeknik Negeri Samarinda", first.name)
        assertEquals(-0.5339, first.latitude, 0.0001)
        assertEquals(117.1249, first.longitude, 0.0001)
        assertEquals("Kalimantan Timur", first.adminRegion)
    }

    @Test
    fun `stage 3 combines photon results with open-meteo results when photon count is low`() = runTest(testDispatcher) {
        val photonResponse = PhotonResponseDto(
            features = listOf(
                PhotonFeatureDto(
                    geometry = PhotonGeometryDto(coordinates = listOf(117.1249, -0.5339)),
                    properties = PhotonPropertiesDto(
                        osmId = 1L,
                        name = "Polnes",
                        city = "Samarinda",
                        state = "Kalimantan Timur",
                        country = "Indonesia"
                    )
                )
            )
        )
        val openMeteoItem = GeocodingResultDto(
            id = 555L,
            name = "Samarinda Seberang",
            latitude = -0.5200,
            longitude = 117.1400,
            country = "Indonesia",
            admin1 = "Kalimantan Timur"
        )
        coEvery { photonGeocodingApi.search(any(), any(), any()) } returns photonResponse
        coEvery { openMeteoApi.searchLocation(query = "polnes") } returns GeocodingResponseDto(listOf(openMeteoItem))

        val results = helper.search("polnes")
        assertTrue(results.any { it.name == "Polnes" })
        assertTrue(results.any { it.name == "Samarinda Seberang" })
    }

    @Test
    fun `stage 3 deduplicates results by latitude and longitude`() = runTest(testDispatcher) {
        val photonResponse = PhotonResponseDto(
            features = listOf(
                PhotonFeatureDto(
                    geometry = PhotonGeometryDto(coordinates = listOf(117.1240, -0.5350)),
                    properties = PhotonPropertiesDto(
                        osmId = 1L,
                        name = "Polnes Samarinda",
                        city = "Samarinda",
                        state = "Kalimantan Timur",
                        country = "Indonesia"
                    )
                )
            )
        )
        val duplicateItem = GeocodingResultDto(
            id = 999L,
            name = "Politeknik Negeri Samarinda Kampus",
            latitude = -0.5350,
            longitude = 117.1240,
            country = "Indonesia",
            admin1 = "Kalimantan Timur"
        )
        coEvery { photonGeocodingApi.search(any(), any(), any()) } returns photonResponse
        coEvery { openMeteoApi.searchLocation(query = "polnes") } returns GeocodingResponseDto(listOf(duplicateItem))

        val results = helper.search("polnes")
        val polnesCoords = results.filter { it.latitude == -0.5350 && it.longitude == 117.1240 }
        assertEquals(1, polnesCoords.size)
    }

    @Test
    fun `stage 2 gracefully continues if photon throws network exception and falls back to open-meteo`() = runTest(testDispatcher) {
        coEvery { photonGeocodingApi.search(any(), any(), any()) } throws IOException("Photon down")
        val fallbackItem = GeocodingResultDto(
            id = 123L,
            name = "Samarinda",
            latitude = -0.5000,
            longitude = 117.1500,
            country = "Indonesia",
            admin1 = "Kalimantan Timur"
        )
        coEvery { openMeteoApi.searchLocation(any(), any(), any(), any(), any()) } returns GeocodingResponseDto(listOf(fallbackItem))

        val results = helper.search("samarinda")
        assertFalse(results.isEmpty())
        assertEquals("Samarinda", results.first().name)
    }

    @Test
    fun `stage 4 fallback geocoder triggered when photon and open-meteo are empty`() = runTest(testDispatcher) {
        coEvery { photonGeocodingApi.search(any(), any(), any()) } returns PhotonResponseDto(features = emptyList())
        coEvery { openMeteoApi.searchLocation(any(), any(), any(), any(), any()) } returns GeocodingResponseDto(null)

        val geocodedLocation = CampusLocation(
            id = 12L,
            name = "Kampus C Samarinda",
            latitude = -0.4900,
            longitude = 117.1300,
            country = "Indonesia",
            adminRegion = "Kalimantan Timur"
        )
        helper.geocoderLookup = { query ->
            if (query == "Kampus C") listOf(geocodedLocation) else emptyList()
        }

        val results = helper.search("Kampus C")
        assertEquals(1, results.size)
        assertEquals("Kampus C Samarinda", results.first().name)
    }

    @Test
    fun `query shorter than 2 chars returns empty without api call`() = runTest(testDispatcher) {
        val emptyResult = helper.search("")
        val singleCharResult = helper.search("x")

        assertTrue(emptyResult.isEmpty())
        assertTrue(singleCharResult.isEmpty())
    }
}
