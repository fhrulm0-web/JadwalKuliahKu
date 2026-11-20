package com.jadwalkuliahku.app.ui.onboarding

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.datastore.CampusPreferencesRepository
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResponseDto
import com.jadwalkuliahku.app.data.weather.dto.GeocodingResultDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LocationSetupViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val appDispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private val openMeteoApi: OpenMeteoApi = mockk()
    private val campusPreferencesRepository: CampusPreferencesRepository = mockk(relaxed = true)

    private lateinit var viewModel: LocationSetupViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = LocationSetupViewModel(
            openMeteoApi = openMeteoApi,
            campusPreferencesRepository = campusPreferencesRepository,
            dispatchers = appDispatchers
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `query changed debounces and fetches locations`() = runTest(testDispatcher) {
        val dummyResult = GeocodingResultDto(
            id = 1L,
            name = "Universitas Indonesia",
            latitude = -6.36214,
            longitude = 106.82498,
            admin1 = "Jawa Barat",
            country = "Indonesia"
        )
        coEvery { openMeteoApi.searchLocation(query = "Universitas") } returns GeocodingResponseDto(
            results = listOf(dummyResult)
        )

        viewModel.onQueryChanged("Universitas")
        advanceTimeBy(399L)
        assertTrue(viewModel.uiState.value.searchResults.isEmpty())

        advanceTimeBy(50L)
        advanceUntilIdle()

        assertEquals(1, viewModel.uiState.value.searchResults.size)
        assertEquals("Universitas Indonesia", viewModel.uiState.value.searchResults.first().name)
        assertTrue(viewModel.uiState.value.hasSearched)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `empty search result displays empty state correctly`() = runTest(testDispatcher) {
        coEvery { openMeteoApi.searchLocation(query = "KampusXYZ123") } returns GeocodingResponseDto(
            results = emptyList()
        )

        viewModel.searchImmediately("KampusXYZ123")
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.searchResults.isEmpty())
        assertTrue(viewModel.uiState.value.hasSearched)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `saveCampusLocation rounds coordinates to 2 decimals and updates DataStore`() = runTest(testDispatcher) {
        val dummyResult = GeocodingResultDto(
            id = 10L,
            name = "Institut Teknologi Bandung",
            latitude = -6.89148,
            longitude = 107.61065,
            admin1 = "Jawa Barat",
            country = "Indonesia"
        )

        viewModel.onLocationSelected(dummyResult)
        viewModel.onTravelBufferChanged(45)
        viewModel.saveCampusLocation()
        advanceUntilIdle()

        // Lat -6.89148 rounded to -6.89, Lon 107.61065 rounded to 107.61
        coVerify {
            campusPreferencesRepository.updateCampusLocation(
                name = "Institut Teknologi Bandung",
                latitude = -6.89,
                longitude = 107.61
            )
        }
        coVerify {
            campusPreferencesRepository.updateTravelBuffer(45)
        }
        assertTrue(viewModel.uiState.value.isSaved)
    }
}
