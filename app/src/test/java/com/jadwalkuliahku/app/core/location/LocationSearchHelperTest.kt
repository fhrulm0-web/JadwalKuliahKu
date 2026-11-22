package com.jadwalkuliahku.app.core.location

import android.content.Context
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResponseDto
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResultDto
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

    private lateinit var helper: LocationSearchHelper

    @Before
    fun setUp() {
        helper = LocationSearchHelper(
            context = context,
            openMeteoApi = openMeteoApi,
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
    fun `stage 1 coordinate parser rejects out of bounds coordinates and falls through`() = runTest(testDispatcher) {
        coEvery { openMeteoApi.searchLocation(any(), any(), any(), any(), any()) } returns GeocodingResponseDto(null)

        val outOfBoundsLat = helper.search("91.0, 100.0")
        assertTrue(outOfBoundsLat.none { it.name == "Koordinat Kustom" })

        val outOfBoundsLon = helper.search("0.0, 185.0")
        assertTrue(outOfBoundsLon.none { it.name == "Koordinat Kustom" })
    }

    @Test
    fun `stage 2 matches local presets for polnes and unmul`() = runTest(testDispatcher) {
        coEvery { openMeteoApi.searchLocation(any(), any(), any(), any(), any()) } returns GeocodingResponseDto(null)

        val polnesResults = helper.search("polnes")
        assertTrue(polnesResults.any { it.name.contains("Polnes Samarinda") && it.latitude == -0.5350 && it.longitude == 117.1240 })

        val unmulResults = helper.search("unmul")
        assertTrue(unmulResults.any { it.name.contains("Unmul Samarinda") && it.latitude == -0.4682 && it.longitude == 117.1558 })

        val samarindaResults = helper.search("samarinda")
        assertTrue(samarindaResults.any { it.name.contains("Polnes") })
        assertTrue(samarindaResults.any { it.name.contains("Unmul") })
    }

    @Test
    fun `stage 2 combines presets with open-meteo results`() = runTest(testDispatcher) {
        val apiItem = GeocodingResultDto(
            id = 555L,
            name = "Samarinda Seberang",
            latitude = -0.5200,
            longitude = 117.1400,
            country = "Indonesia",
            admin1 = "Kalimantan Timur"
        )
        coEvery { openMeteoApi.searchLocation(query = "Samarinda") } returns GeocodingResponseDto(listOf(apiItem))

        val results = helper.search("Samarinda")
        assertTrue(results.any { it.name == "Polnes Samarinda" })
        assertTrue(results.any { it.name == "Unmul Samarinda" })
        assertTrue(results.any { it.name == "Samarinda Seberang" })
    }

    @Test
    fun `stage 2 deduplicates results by latitude and longitude`() = runTest(testDispatcher) {
        val duplicatePolnes = GeocodingResultDto(
            id = 999L,
            name = "Politeknik Negeri Samarinda Kampus",
            latitude = -0.5350,
            longitude = 117.1240,
            country = "Indonesia",
            admin1 = "Kalimantan Timur"
        )
        coEvery { openMeteoApi.searchLocation(query = "polnes") } returns GeocodingResponseDto(listOf(duplicatePolnes))

        val results = helper.search("polnes")
        val polnesCoords = results.filter { it.latitude == -0.5350 && it.longitude == 117.1240 }
        assertEquals(1, polnesCoords.size)
    }

    @Test
    fun `stage 2 gracefully continues if open-meteo throws network exception`() = runTest(testDispatcher) {
        coEvery { openMeteoApi.searchLocation(any(), any(), any(), any(), any()) } throws IOException("No internet")

        val results = helper.search("polnes")
        assertFalse(results.isEmpty())
        assertTrue(results.any { it.name == "Polnes Samarinda" })
    }

    @Test
    fun `stage 3 fallback geocoder triggered when presets and open-meteo are empty`() = runTest(testDispatcher) {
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
