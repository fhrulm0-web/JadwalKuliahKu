package com.jadwalkuliahku.app.ui.settings

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.location.LocationSearchHelper
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.model.CampusLocation
import com.jadwalkuliahku.app.domain.model.CampusPreferences
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import com.jadwalkuliahku.app.domain.usecase.DeleteAllCoursesUseCase
import com.jadwalkuliahku.app.service.notification.NotificationHelper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val campusPreferencesRepository: CampusPreferencesRepository = mockk(relaxed = true)
    private val weatherRepository: WeatherRepository = mockk(relaxed = true)
    private val notificationHelper: NotificationHelper = mockk(relaxed = true)
    private val courseRepository: CourseRepository = mockk(relaxed = true)
    private val deleteAllCoursesUseCase: DeleteAllCoursesUseCase = mockk(relaxed = true)

    private val appDispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        every { campusPreferencesRepository.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "Universitas Gadjah Mada",
                latitude = -7.77,
                longitude = 110.38,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = 1000000L
            )
        )
        every { courseRepository.getAllCoursesFlow() } returns flowOf(emptyList())

        viewModel = SettingsViewModel(
            campusPreferencesRepository = campusPreferencesRepository,
            weatherRepository = weatherRepository,
            notificationHelper = notificationHelper,
            courseRepository = courseRepository,
            deleteAllCoursesUseCase = deleteAllCoursesUseCase,
            dispatchers = appDispatchers
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state loads campus preferences correctly`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Universitas Gadjah Mada", state.campusPreferences.campusName)
        assertEquals(30, state.campusPreferences.travelBufferMinutes)
        assertTrue(state.lastSyncFormatted.contains("Sinkronisasi Terakhir"))
    }

    @Test
    fun `updateTravelBuffer updates repository and sets feedback message`() = runTest(testDispatcher) {
        viewModel.updateTravelBuffer(45)
        advanceUntilIdle()

        coVerify { campusPreferencesRepository.updateTravelBuffer(45) }
        assertEquals("Estimasi perjalanan diubah menjadi 45 menit.", viewModel.uiState.value.feedbackMessage)
    }

    @Test
    fun `searchCampus debounces and populates results`() = runTest(testDispatcher) {
        val mockResults = listOf(
            CampusLocation(
                id = 1,
                name = "Institut Teknologi Bandung",
                latitude = -6.89,
                longitude = 107.61,
                country = "Indonesia",
                adminRegion = "Jawa Barat"
            )
        )
        coEvery { weatherRepository.searchCampusLocation(query = "ITB") } returns Result.success(mockResults)

        viewModel.onSearchQueryChanged("ITB")
        advanceTimeBy(500)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.searchResults.size)
        assertEquals("Institut Teknologi Bandung", state.searchResults.first().name)
    }

    @Test
    fun `selectNewCampus updates repository location and triggers sync`() = runTest(testDispatcher) {
        val selected = CampusLocation(
            id = 2,
            name = "Universitas Diponegoro",
            latitude = -7.0512,
            longitude = 110.4389,
            country = "Indonesia"
        )

        viewModel.selectNewCampus(selected)
        advanceUntilIdle()

        coVerify { campusPreferencesRepository.updateCampusLocation("Universitas Diponegoro", -7.05, 110.44) }
        coVerify { weatherRepository.fetchAndCacheForecast(-7.05, 110.44) }
        assertFalse(viewModel.uiState.value.isChangeLocationDialogVisible)
    }

    @Test
    fun `selectNewCampus with custom name persists custom campus name`() = runTest(testDispatcher) {
        val selected = CampusLocation(
            id = 2,
            name = "Polnes",
            latitude = -0.5350,
            longitude = 117.1240,
            country = "Indonesia"
        )

        viewModel.selectNewCampus(selected, "Politeknik Negeri Samarinda - Kampus Seberang")
        advanceUntilIdle()

        coVerify { campusPreferencesRepository.updateCampusLocation("Politeknik Negeri Samarinda - Kampus Seberang", -0.54, 117.12) }
        coVerify { weatherRepository.fetchAndCacheForecast(-0.54, 117.12) }
        assertEquals("Politeknik Negeri Samarinda - Kampus Seberang", viewModel.uiState.value.campusPreferences.campusName)
        assertFalse(viewModel.uiState.value.isChangeLocationDialogVisible)
    }

    @Test
    fun `detectCurrentLocation with deviceLocationProvider populates searchResults`() = runTest(testDispatcher) {
        val deviceLocationProvider: com.jadwalkuliahku.app.core.location.DeviceLocationProvider = mockk(relaxed = true)
        coEvery { deviceLocationProvider.getCurrentLocation() } returns Pair(-0.5350, 117.1240)

        val customVm = SettingsViewModel(
            campusPreferencesRepository = campusPreferencesRepository,
            weatherRepository = weatherRepository,
            notificationHelper = notificationHelper,
            deviceLocationProvider = deviceLocationProvider,
            dispatchers = appDispatchers
        )

        customVm.detectCurrentLocation()
        advanceUntilIdle()

        assertFalse(customVm.uiState.value.isDetectingLocation)
        assertEquals(1, customVm.uiState.value.searchResults.size)
        val result = customVm.uiState.value.searchResults.first()
        assertEquals("Kampus Saya", result.name)
        assertEquals(-0.5350, result.latitude, 0.0001)
        assertEquals(117.1240, result.longitude, 0.0001)
    }

    @Test
    fun `sendTestNotification invokes notificationHelper`() = runTest(testDispatcher) {
        viewModel.sendTestNotification()
        advanceUntilIdle()

        verify { notificationHelper.showTestNotification(any(), any()) }
        assertNotNull(viewModel.uiState.value.feedbackMessage)
    }

    @Test
    fun `searchCampus with locationSearchHelper uses helper and populates results`() = runTest(testDispatcher) {
        val locationSearchHelper: LocationSearchHelper = mockk(relaxed = true)
        val customVm = SettingsViewModel(
            campusPreferencesRepository = campusPreferencesRepository,
            weatherRepository = weatherRepository,
            notificationHelper = notificationHelper,
            locationSearchHelper = locationSearchHelper,
            dispatchers = appDispatchers
        )
        val mockResults = listOf(
            CampusLocation(
                name = "Koordinat Kustom",
                subLabel = "Lat: -0.535, Lon: 117.124",
                latitude = -0.535,
                longitude = 117.124
            )
        )
        coEvery { locationSearchHelper.search("-0.535, 117.124") } returns mockResults

        customVm.onSearchQueryChanged("-0.535, 117.124")
        advanceTimeBy(500L)
        advanceUntilIdle()

        assertEquals(1, customVm.uiState.value.searchResults.size)
        assertEquals("Koordinat Kustom", customVm.uiState.value.searchResults.first().name)
    }

    @Test
    fun `showDeleteAllDialog and dismissDeleteAllDialog toggle visibility`() = runTest(testDispatcher) {
        assertFalse(viewModel.uiState.value.isDeleteAllDialogVisible)

        viewModel.showDeleteAllDialog()
        assertTrue(viewModel.uiState.value.isDeleteAllDialogVisible)

        viewModel.dismissDeleteAllDialog()
        assertFalse(viewModel.uiState.value.isDeleteAllDialogVisible)
    }

    @Test
    fun `confirmDeleteAllCourses invokes useCase, closes dialog, and sets feedbackMessage`() = runTest(testDispatcher) {
        coEvery { deleteAllCoursesUseCase.invoke() } returns 5

        viewModel.showDeleteAllDialog()
        assertTrue(viewModel.uiState.value.isDeleteAllDialogVisible)

        viewModel.confirmDeleteAllCourses()
        advanceUntilIdle()

        coVerify(exactly = 1) { deleteAllCoursesUseCase.invoke() }
        assertFalse(viewModel.uiState.value.isDeleteAllDialogVisible)
        assertEquals("Semua mata kuliah (5) berhasil dihapus.", viewModel.uiState.value.feedbackMessage)
    }

    @Test
    fun `confirmDeleteAllCourses does nothing when useCase is null`() = runTest(testDispatcher) {
        val vmWithoutUseCase = SettingsViewModel(
            campusPreferencesRepository = campusPreferencesRepository,
            weatherRepository = weatherRepository,
            notificationHelper = notificationHelper,
            courseRepository = courseRepository,
            deleteAllCoursesUseCase = null,
            dispatchers = appDispatchers
        )

        vmWithoutUseCase.showDeleteAllDialog()
        vmWithoutUseCase.confirmDeleteAllCourses()
        advanceUntilIdle()

        assertTrue(vmWithoutUseCase.uiState.value.isDeleteAllDialogVisible)
    }

    @Test
    fun `detectCurrentLocation with locationSearchHelper populates reverse-geocoded location`() = runTest(testDispatcher) {
        val deviceLocationProvider: com.jadwalkuliahku.app.core.location.DeviceLocationProvider = mockk(relaxed = true)
        val locationSearchHelper: LocationSearchHelper = mockk(relaxed = true)
        coEvery { deviceLocationProvider.getCurrentLocation() } returns Pair(-0.5350, 117.1240)
        coEvery { locationSearchHelper.resolveLocationFromCoordinates(-0.5350, 117.1240) } returns CampusLocation(
            id = 555L,
            name = "Gunung Panjang, Samarinda",
            latitude = -0.5350,
            longitude = 117.1240
        )

        val customVm = SettingsViewModel(
            campusPreferencesRepository = campusPreferencesRepository,
            weatherRepository = weatherRepository,
            notificationHelper = notificationHelper,
            locationSearchHelper = locationSearchHelper,
            deviceLocationProvider = deviceLocationProvider,
            dispatchers = appDispatchers
        )

        customVm.detectCurrentLocation()
        advanceUntilIdle()

        assertFalse(customVm.uiState.value.isDetectingLocation)
        assertEquals(1, customVm.uiState.value.searchResults.size)
        assertEquals("Gunung Panjang, Samarinda", customVm.uiState.value.searchResults.first().name)
    }
}
