package com.jadwalkuliahku.app.ui.today

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.datastore.CampusPreferencesRepository
import com.jadwalkuliahku.app.data.weather.CurrentWeatherEntity
import com.jadwalkuliahku.app.domain.model.CampusPreferences
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import com.jadwalkuliahku.app.domain.usecase.EvaluateWeatherAlertUseCase
import com.jadwalkuliahku.app.service.worker.SyncScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class TodayViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val appDispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private val courseRepository: CourseRepository = mockk()
    private val weatherRepository: WeatherRepository = mockk(relaxed = true)
    private val campusPreferencesRepository: CampusPreferencesRepository = mockk(relaxed = true)
    private val evaluateWeatherAlertUseCase: EvaluateWeatherAlertUseCase = mockk()
    private val syncScheduler: SyncScheduler = mockk(relaxed = true)

    // Fixed Monday 2026-11-23 08:00
    private val fixedZonedDateTime = ZonedDateTime.of(2026, 11, 23, 8, 0, 0, 0, ZoneId.of("Asia/Jakarta"))

    private lateinit var viewModel: TodayViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        every { campusPreferencesRepository.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "Universitas Indonesia",
                latitude = -6.36,
                longitude = 106.82,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = System.currentTimeMillis()
            )
        )
        every { weatherRepository.getCurrentWeatherFlow() } returns flowOf(null)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loads today courses sorted chronologically with weather evaluation`() = runTest(testDispatcher) {
        val course1 = Course(
            id = 1,
            courseName = "Pemrograman Web",
            dayOfWeek = 1, // Monday
            startTimeMinutes = 600, // 10:00
            endTimeMinutes = 720
        )
        val course2 = Course(
            id = 2,
            courseName = "Kalkulus",
            dayOfWeek = 1, // Monday
            startTimeMinutes = 480, // 08:00
            endTimeMinutes = 580
        )

        every { courseRepository.getCoursesByDayFlow(1) } returns flowOf(listOf(course1, course2))
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(
            listOf(
                HourlyForecast(
                    timestampIso = "2026-11-23T08:00",
                    temperatureC = 27.0,
                    precipitationProb = 20,
                    precipitationMm = 0.0,
                    windSpeedKmh = 10.0,
                    weatherCode = 1,
                    fetchedAtEpochMillis = System.currentTimeMillis()
                )
            )
        )

        val safeAlert = WeatherAlert(
            level = WeatherAlertLevel.LEVEL_0,
            summaryText = "[Aman] Cuaca kondusif.",
            temperatureC = 27.0,
            precipitationProb = 20
        )
        every { evaluateWeatherAlertUseCase.invoke(any<List<HourlyForecast>>(), any<Boolean>(), any<Long>()) } returns safeAlert
        every { evaluateWeatherAlertUseCase.evaluateCurrentWeather(any(), any(), any()) } returns safeAlert

        viewModel = TodayViewModel(
            courseRepository = courseRepository,
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            evaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            syncScheduler = syncScheduler,
            dispatchers = appDispatchers,
            clock = { fixedZonedDateTime }
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Universitas Indonesia", state.campusName)
        assertEquals(2, state.courses.size)
        // First course must be Kalkulus (08:00 before 10:00)
        assertEquals("Kalkulus", state.courses[0].course.courseName)
        assertEquals("Pemrograman Web", state.courses[1].course.courseName)
        assertNotNull(state.overallAlert)
        assertEquals(WeatherAlertLevel.LEVEL_0, state.overallAlert?.level)
    }

    @Test
    fun `empty courses displays empty state correctly`() = runTest(testDispatcher) {
        every { courseRepository.getCoursesByDayFlow(1) } returns flowOf(emptyList())
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(emptyList())

        val offlineAlert = WeatherAlert(
            level = WeatherAlertLevel.UNKNOWN,
            summaryText = "Prakiraan cuaca tidak tersedia (mode offline).",
            temperatureC = 0.0,
            precipitationProb = 0
        )
        every { evaluateWeatherAlertUseCase.invoke(any<List<HourlyForecast>>(), any<Boolean>(), any<Long>()) } returns offlineAlert
        every { evaluateWeatherAlertUseCase.evaluateCurrentWeather(any(), any(), any()) } returns offlineAlert

        viewModel = TodayViewModel(
            courseRepository = courseRepository,
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            evaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            syncScheduler = syncScheduler,
            dispatchers = appDispatchers,
            clock = { fixedZonedDateTime }
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.courses.isEmpty())
        assertNotNull(state.overallAlert)
    }

    @Test
    fun `refreshWeather enforces cooldown and updates UI state`() = runTest(testDispatcher) {
        // When cooldown is active (last sync was 1 minute ago)
        val recentCooldownPrefs = CampusPreferences(
            campusName = "Universitas Indonesia",
            latitude = -6.36,
            longitude = 106.82,
            travelBufferMinutes = 30,
            lastManualRefreshMillis = System.currentTimeMillis() - 60_000L
        )
        every { campusPreferencesRepository.campusPreferencesFlow } returns flowOf(recentCooldownPrefs)
        every { courseRepository.getCoursesByDayFlow(1) } returns flowOf(emptyList())
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(emptyList())
        val dummyAlert = WeatherAlert(
            level = WeatherAlertLevel.LEVEL_0,
            summaryText = "Aman",
            temperatureC = 25.0,
            precipitationProb = 10
        )
        every { evaluateWeatherAlertUseCase.invoke(any<List<HourlyForecast>>(), any<Boolean>(), any<Long>()) } returns dummyAlert
        every { evaluateWeatherAlertUseCase.evaluateCurrentWeather(any(), any(), any()) } returns dummyAlert

        viewModel = TodayViewModel(
            courseRepository = courseRepository,
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            evaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            dispatchers = appDispatchers,
            clock = { fixedZonedDateTime }
        )
        advanceUntilIdle()

        viewModel.refreshWeather()
        advanceUntilIdle()

        assertEquals("Pembaruan cuaca dibatasi tiap 5 menit.", viewModel.uiState.value.refreshFeedbackMessage)

        // When cooldown passes (last sync was 10 minutes ago)
        val expiredCooldownPrefs = CampusPreferences(
            campusName = "Universitas Indonesia",
            latitude = -6.36,
            longitude = 106.82,
            travelBufferMinutes = 30,
            lastManualRefreshMillis = System.currentTimeMillis() - 600_000L
        )
        every { campusPreferencesRepository.campusPreferencesFlow } returns flowOf(expiredCooldownPrefs)
        coEvery { weatherRepository.fetchAndCacheForecast(any(), any()) } returns Result.success(Unit)

        viewModel.refreshWeather()
        advanceUntilIdle()

        coVerify { weatherRepository.fetchAndCacheForecast(-6.36, 106.82) }
        coVerify { campusPreferencesRepository.updateLastManualRefresh(any()) }
        assertEquals("Prakiraan cuaca berhasil diperbarui.", viewModel.uiState.value.refreshFeedbackMessage)
    }

    @Test
    fun `observes current weather from repository for real-time hero banner while preserving course window for courses`() = runTest(testDispatcher) {
        val eveningCourse = Course(
            id = 1,
            courseName = "Sistem Operasi",
            dayOfWeek = 1,
            startTimeMinutes = 960, // 16:00
            endTimeMinutes = 1080 // 18:00
        )

        val currentRealTimeWeather = CurrentWeatherEntity(
            id = 1,
            timestampIso = "2026-11-23T08:00",
            temperatureC = 27.0,
            relativeHumidity = 70,
            apparentTemperatureC = 28.0,
            precipitationMm = 0.0,
            windSpeedKmh = 10.0,
            weatherCode = 1,
            fetchedAtEpochMillis = System.currentTimeMillis()
        )

        val eveningForecast = HourlyForecast(
            timestampIso = "2026-11-23T16:00",
            temperatureC = 23.0,
            precipitationProb = 85,
            precipitationMm = 4.0,
            windSpeedKmh = 25.0,
            weatherCode = 95,
            fetchedAtEpochMillis = System.currentTimeMillis()
        )

        every { courseRepository.getCoursesByDayFlow(1) } returns flowOf(listOf(eveningCourse))
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(listOf(eveningForecast))
        every { weatherRepository.getCurrentWeatherFlow() } returns flowOf(currentRealTimeWeather)

        val safeCurrentAlert = WeatherAlert(
            level = WeatherAlertLevel.LEVEL_0,
            summaryText = "[Aman] Cuaca saat ini kondusif.",
            temperatureC = 27.0,
            precipitationProb = 10
        )
        val severeEveningAlert = WeatherAlert(
            level = WeatherAlertLevel.LEVEL_2,
            summaryText = "[Peringatan] Potensi hujan lebat/petir saat kuliah.",
            temperatureC = 23.0,
            precipitationProb = 85
        )

        every { evaluateWeatherAlertUseCase.evaluateCurrentWeather(currentRealTimeWeather, any(), any()) } returns safeCurrentAlert
        every { evaluateWeatherAlertUseCase.invoke(listOf(eveningForecast), any<Boolean>(), any<Long>()) } returns severeEveningAlert

        viewModel = TodayViewModel(
            courseRepository = courseRepository,
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            evaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            syncScheduler = syncScheduler,
            dispatchers = appDispatchers,
            clock = { fixedZonedDateTime }
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        // Hero banner MUST reflect real-time current weather (Level 0 Safe)
        assertEquals(WeatherAlertLevel.LEVEL_0, state.overallAlert?.level)
        assertEquals("[Aman] Cuaca saat ini kondusif.", state.overallAlert?.summaryText)

        // Course alert MUST preserve course window forecast (Level 2 Severe)
        assertEquals(1, state.courses.size)
        assertEquals(WeatherAlertLevel.LEVEL_2, state.courses[0].weatherAlert?.level)
        assertEquals("[Peringatan] Potensi hujan lebat/petir saat kuliah.", state.courses[0].weatherAlert?.summaryText)
    }
}
