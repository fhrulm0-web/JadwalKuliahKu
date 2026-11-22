package com.jadwalkuliahku.app.ui.onboarding

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.location.DeviceLocationProvider
import com.jadwalkuliahku.app.core.location.LocationSearchHelper
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.model.CampusLocation
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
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

    private val campusPreferencesRepository: CampusPreferencesRepository = mockk(relaxed = true)
    private val weatherRepository: WeatherRepository = mockk(relaxed = true)

    private lateinit var viewModel: LocationSetupViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = LocationSetupViewModel(
            weatherRepository = weatherRepository,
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
        val dummyResult = CampusLocation(
            id = 1L,
            name = "Universitas Indonesia",
            latitude = -6.36214,
            longitude = 106.82498,
            adminRegion = "Jawa Barat",
            country = "Indonesia"
        )
        coEvery { weatherRepository.searchCampusLocation(query = "Universitas") } returns Result.success(
            listOf(dummyResult)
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
        coEvery { weatherRepository.searchCampusLocation(query = "KampusXYZ123") } returns Result.success(
            emptyList()
        )

        viewModel.onQueryChanged("KampusXYZ123")
        advanceTimeBy(450L)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.searchResults.isEmpty())
        assertTrue(viewModel.uiState.value.hasSearched)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun `saveCampusLocation rounds coordinates to 2 decimals and updates DataStore`() = runTest(testDispatcher) {
        val dummyResult = CampusLocation(
            id = 10L,
            name = "Institut Teknologi Bandung",
            latitude = -6.89148,
            longitude = 107.61065,
            adminRegion = "Jawa Barat",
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
        coVerify {
            weatherRepository.fetchAndCacheForecast(-6.89, 107.61)
        }
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `search with locationSearchHelper uses hybrid helper and populates results`() = runTest(testDispatcher) {
        val locationSearchHelper: LocationSearchHelper = mockk(relaxed = true)
        val customVm = LocationSetupViewModel(
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            locationSearchHelper = locationSearchHelper,
            dispatchers = appDispatchers
        )
        val dummyResult = CampusLocation(
            id = 99L,
            name = "Polnes Samarinda",
            latitude = -0.5350,
            longitude = 117.1240,
            country = "Indonesia",
            adminRegion = "Kalimantan Timur"
        )
        coEvery { locationSearchHelper.search("Polnes") } returns listOf(dummyResult)

        customVm.onQueryChanged("Polnes")
        advanceTimeBy(450L)
        advanceUntilIdle()

        assertEquals(1, customVm.uiState.value.searchResults.size)
        assertEquals("Polnes Samarinda", customVm.uiState.value.searchResults.first().name)
        assertTrue(customVm.uiState.value.hasSearched)
    }

    @Test
    fun `coordinate search with locationSearchHelper parses custom coordinate location`() = runTest(testDispatcher) {
        val locationSearchHelper: LocationSearchHelper = mockk(relaxed = true)
        val customVm = LocationSetupViewModel(
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            locationSearchHelper = locationSearchHelper,
            dispatchers = appDispatchers
        )
        val coordResult = CampusLocation(
            name = "Koordinat Kustom",
            subLabel = "Lat: -0.535, Lon: 117.124",
            latitude = -0.535,
            longitude = 117.124
        )
        coEvery { locationSearchHelper.search("-0.535, 117.124") } returns listOf(coordResult)

        customVm.onQueryChanged("-0.535, 117.124")
        advanceTimeBy(450L)
        advanceUntilIdle()

        assertEquals(1, customVm.uiState.value.searchResults.size)
        assertEquals("Koordinat Kustom", customVm.uiState.value.searchResults.first().name)
    }

    @Test
    fun `detectCurrentLocation with deviceLocationProvider populates location and custom name`() = runTest(testDispatcher) {
        val deviceLocationProvider: DeviceLocationProvider = mockk(relaxed = true)
        coEvery { deviceLocationProvider.getCurrentLocation() } returns Pair(-0.5350, 117.1240)

        val vm = LocationSetupViewModel(
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            deviceLocationProvider = deviceLocationProvider,
            dispatchers = appDispatchers
        )

        vm.detectCurrentLocation()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isDetectingLocation)
        val selected = vm.uiState.value.selectedLocation
        assertEquals("Kampus Saya", selected?.name)
        assertEquals("Kampus Saya", vm.uiState.value.customCampusName)
        assertEquals(-0.5350, selected?.latitude ?: 0.0, 0.0001)
        assertEquals(117.1240, selected?.longitude ?: 0.0, 0.0001)
    }

    @Test
    fun `detectCurrentLocation with null coordinates sets error message`() = runTest(testDispatcher) {
        val deviceLocationProvider: DeviceLocationProvider = mockk(relaxed = true)
        coEvery { deviceLocationProvider.getCurrentLocation() } returns null

        val vm = LocationSetupViewModel(
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            deviceLocationProvider = deviceLocationProvider,
            dispatchers = appDispatchers
        )

        vm.detectCurrentLocation()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isDetectingLocation)
        assertTrue(vm.uiState.value.errorMessage?.contains("Tidak dapat mendeteksi lokasi") == true)
    }

    @Test
    fun `saveCampusLocation saves custom campus name when modified`() = runTest(testDispatcher) {
        val dummyResult = CampusLocation(
            id = 10L,
            name = "Polnes",
            latitude = -0.5350,
            longitude = 117.1240
        )

        viewModel.onLocationSelected(dummyResult)
        viewModel.onCustomCampusNameChanged("Politeknik Negeri Samarinda - Kampus Utama")
        viewModel.saveCampusLocation()
        advanceUntilIdle()

        coVerify {
            campusPreferencesRepository.updateCampusLocation(
                name = "Politeknik Negeri Samarinda - Kampus Utama",
                latitude = -0.54,
                longitude = 117.12
            )
        }
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `detectCurrentLocation with locationSearchHelper resolves address name`() = runTest(testDispatcher) {
        val deviceLocationProvider: DeviceLocationProvider = mockk(relaxed = true)
        val locationSearchHelper: LocationSearchHelper = mockk(relaxed = true)
        coEvery { deviceLocationProvider.getCurrentLocation() } returns Pair(-0.5350, 117.1240)
        coEvery { locationSearchHelper.resolveLocationFromCoordinates(-0.5350, 117.1240) } returns CampusLocation(
            id = 111L,
            name = "Gunung Kelua, Samarinda",
            latitude = -0.5350,
            longitude = 117.1240,
            subLabel = "Kalimantan Timur, Indonesia"
        )

        val vm = LocationSetupViewModel(
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            locationSearchHelper = locationSearchHelper,
            deviceLocationProvider = deviceLocationProvider,
            dispatchers = appDispatchers
        )

        vm.detectCurrentLocation()
        advanceUntilIdle()

        assertFalse(vm.uiState.value.isDetectingLocation)
        val selected = vm.uiState.value.selectedLocation
        assertEquals("Gunung Kelua, Samarinda", selected?.name)
        assertEquals("Gunung Kelua, Samarinda", vm.uiState.value.customCampusName)
    }

    @Test
    fun `search after GPS detection yields new results and allows selection`() = runTest(testDispatcher) {
        val deviceLocationProvider: DeviceLocationProvider = mockk(relaxed = true)
        val locationSearchHelper: LocationSearchHelper = mockk(relaxed = true)
        coEvery { deviceLocationProvider.getCurrentLocation() } returns Pair(-0.5350, 117.1240)
        val searchResult = CampusLocation(
            id = 222L,
            name = "Politeknik Negeri Samarinda",
            latitude = -0.5342,
            longitude = 117.1245
        )
        coEvery { locationSearchHelper.search("Polnes") } returns listOf(searchResult)
        coEvery { locationSearchHelper.resolveLocationFromCoordinates(any(), any()) } returns CampusLocation(
            id = 999L,
            name = "Lokasi Terdeteksi",
            latitude = -0.5350,
            longitude = 117.1240
        )

        val vm = LocationSetupViewModel(
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            locationSearchHelper = locationSearchHelper,
            deviceLocationProvider = deviceLocationProvider,
            dispatchers = appDispatchers
        )

        // 1. Detect GPS first
        vm.detectCurrentLocation()
        advanceUntilIdle()
        assertEquals("Lokasi Terdeteksi", vm.uiState.value.selectedLocation?.name)

        // 2. Type search query after GPS
        vm.onQueryChanged("Polnes")
        advanceTimeBy(450L)
        advanceUntilIdle()

        assertEquals(1, vm.uiState.value.searchResults.size)
        assertEquals("Politeknik Negeri Samarinda", vm.uiState.value.searchResults.first().name)

        // 3. Select searched campus overrides GPS
        vm.onLocationSelected(searchResult)
        assertEquals("Politeknik Negeri Samarinda", vm.uiState.value.selectedLocation?.name)
        assertEquals("Politeknik Negeri Samarinda", vm.uiState.value.customCampusName)
    }
}
