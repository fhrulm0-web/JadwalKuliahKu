package com.jadwalkuliahku.app.ui.today

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.datastore.CampusPreferencesRepository
import com.jadwalkuliahku.app.data.weather.WeatherCacheEntity
import com.jadwalkuliahku.app.domain.model.CampusPreferences
import com.jadwalkuliahku.app.domain.model.Course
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
                WeatherCacheEntity(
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
        every { evaluateWeatherAlertUseCase.invoke(any(), any(), any()) } returns safeAlert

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
        every { evaluateWeatherAlertUseCase.invoke(any(), any(), any()) } returns offlineAlert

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
        every { courseRepository.getCoursesByDayFlow(1) } returns flowOf(emptyList())
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(emptyList())
        every { evaluateWeatherAlertUseCase.invoke(any(), any(), any()) } returns WeatherAlert(
            level = WeatherAlertLevel.LEVEL_0,
            summaryText = "Aman",
            temperatureC = 25.0,
            precipitationProb = 10
        )

        // When cooldown is active
        coEvery { syncScheduler.triggerManualSync(any(), any()) } returns false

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

        viewModel.refreshWeather()
        advanceUntilIdle()

        assertEquals("Pembaruan cuaca dibatasi tiap 5 menit.", viewModel.uiState.value.refreshFeedbackMessage)

        // When cooldown passes
        coEvery { syncScheduler.triggerManualSync(any(), any()) } returns true
        coEvery { weatherRepository.fetchAndCacheForecast(any(), any()) } returns Result.success(Unit)

        viewModel.refreshWeather()
        advanceUntilIdle()

        coVerify { weatherRepository.fetchAndCacheForecast(-6.36, 106.82) }
        coVerify { campusPreferencesRepository.updateLastManualRefresh(any()) }
        assertEquals("Prakiraan cuaca berhasil diperbarui.", viewModel.uiState.value.refreshFeedbackMessage)
    }
}
