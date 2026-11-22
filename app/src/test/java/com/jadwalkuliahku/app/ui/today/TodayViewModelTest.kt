package com.jadwalkuliahku.app.ui.today

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.domain.model.AlertLevel
import com.jadwalkuliahku.app.domain.model.CampusPreferences
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.model.CurrentWeather
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel
import com.jadwalkuliahku.app.domain.model.WeatherAssessment
import com.jadwalkuliahku.app.domain.model.WeatherEvaluator
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import com.jadwalkuliahku.app.domain.usecase.EvaluateWeatherAlertUseCase
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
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

    // Fixed Monday 2026-11-23 08:00
    private val fixedZonedDateTime = ZonedDateTime.of(2026, 11, 23, 8, 0, 0, 0, ZoneId.of("Asia/Jakarta"))

    private lateinit var viewModel: TodayViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        clearMocks(weatherRepository, campusPreferencesRepository, courseRepository, evaluateWeatherAlertUseCase)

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
        coEvery { weatherRepository.hasForecasts() } returns true

        val defaultAlert = WeatherAlert(
            level = WeatherAlertLevel.UNKNOWN,
            summaryText = "Aman",
            temperatureC = 25.0,
            precipitationProb = 0
        )
        every { evaluateWeatherAlertUseCase.invoke(any<List<HourlyForecast>>(), any<Boolean>(), any<Long>()) } returns defaultAlert
        every { evaluateWeatherAlertUseCase.evaluateCurrentWeather(any(), any(), any()) } returns defaultAlert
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

        val currentRealTimeWeather = CurrentWeather(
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

    @Test
    fun `maps course schedule start time to corresponding hourly forecast and computes WeatherAssessment`() = runTest(testDispatcher) {
        val courseMorning = Course(
            id = 1,
            courseName = "Fisika Dasar",
            dayOfWeek = 1, // Monday
            startTimeMinutes = 480, // 08:00
            endTimeMinutes = 600
        )
        val courseAfternoon = Course(
            id = 2,
            courseName = "Algoritma & Struktur Data",
            dayOfWeek = 1, // Monday
            startTimeMinutes = 780, // 13:00
            endTimeMinutes = 900
        )

        val forecast8am = HourlyForecast(
            timestampIso = "2026-11-23T08:00",
            temperatureC = 25.0,
            precipitationProb = 12,
            precipitationMm = 0.0,
            windSpeedKmh = 10.0,
            weatherCode = 1,
            fetchedAtEpochMillis = System.currentTimeMillis()
        )
        val forecast13pm = HourlyForecast(
            timestampIso = "2026-11-23T13:00",
            temperatureC = 30.0,
            precipitationProb = 55,
            precipitationMm = 0.5,
            windSpeedKmh = 15.0,
            weatherCode = 61,
            fetchedAtEpochMillis = System.currentTimeMillis()
        )

        every { courseRepository.getCoursesByDayFlow(1) } returns flowOf(listOf(courseMorning, courseAfternoon))
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(listOf(forecast8am, forecast13pm))

        val dummyAlert = WeatherAlert(
            level = WeatherAlertLevel.LEVEL_0,
            summaryText = "Aman",
            temperatureC = 25.0,
            precipitationProb = 12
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

        val state = viewModel.uiState.value
        assertEquals(2, state.courses.size)

        // Morning course: 08:00 -> forecast8am (12% rain -> AMAN)
        val morningAssessment = state.courses[0].weatherAssessment
        assertNotNull(morningAssessment)
        assertEquals(AlertLevel.AMAN, morningAssessment?.level)
        assertEquals("Aman", morningAssessment?.title)
        assertEquals("Aman • 25°C • 12% Hujan", morningAssessment?.badgeText)

        // Afternoon course: 13:00 -> forecast13pm (55% rain, code 61 -> WASPADA)
        val afternoonAssessment = state.courses[1].weatherAssessment
        assertNotNull(afternoonAssessment)
        assertEquals(AlertLevel.WASPADA, afternoonAssessment?.level)
        assertEquals("Waspada", afternoonAssessment?.title)
        assertEquals("Waspada • 30°C • 55% Hujan", afternoonAssessment?.badgeText)

        // Overall banner assessment should also be computed
        assertNotNull(state.overallAssessment)

        // Hourly forecasts propagation for bottom sheet chart
        assertFalse(state.hourlyForecasts.isEmpty())
        assertEquals(2, state.hourlyForecasts.size)
        assertFalse(state.courses[0].hourlyForecasts.isEmpty())
        assertTrue(state.courses[0].hourlyForecasts.any { it.timestampIso == "2026-11-23T08:00" })
        assertFalse(state.courses[1].hourlyForecasts.isEmpty())
        assertTrue(state.courses[1].hourlyForecasts.any { it.timestampIso == "2026-11-23T13:00" })
    }

    @Test
    fun `hourly mapping handles BAHAYA alert level when precipitation or wind is high`() = runTest(testDispatcher) {
        val stormCourse = Course(
            id = 3,
            courseName = "Praktikum Jaringan",
            dayOfWeek = 1,
            startTimeMinutes = 600, // 10:00
            endTimeMinutes = 720
        )
        val stormForecast = HourlyForecast(
            timestampIso = "2026-11-23T10:00",
            temperatureC = 23.0,
            precipitationProb = 85,
            precipitationMm = 10.0,
            windSpeedKmh = 45.0,
            weatherCode = 95,
            fetchedAtEpochMillis = System.currentTimeMillis()
        )

        every { courseRepository.getCoursesByDayFlow(1) } returns flowOf(listOf(stormCourse))
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(listOf(stormForecast))

        val severeAlert = WeatherAlert(
            level = WeatherAlertLevel.LEVEL_2,
            summaryText = "Bahaya",
            temperatureC = 23.0,
            precipitationProb = 85
        )
        every { evaluateWeatherAlertUseCase.invoke(any<List<HourlyForecast>>(), any<Boolean>(), any<Long>()) } returns severeAlert
        every { evaluateWeatherAlertUseCase.evaluateCurrentWeather(any(), any(), any()) } returns severeAlert

        viewModel = TodayViewModel(
            courseRepository = courseRepository,
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            evaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            dispatchers = appDispatchers,
            clock = { fixedZonedDateTime }
        )
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.courses.size)
        val assessment = state.courses[0].weatherAssessment
        assertNotNull(assessment)
        assertEquals(AlertLevel.BAHAYA, assessment?.level)
        assertEquals("Bahaya", assessment?.title)
        assertEquals("Bahaya • 23°C • 85% Hujan", assessment?.badgeText)
    }

    @Test
    fun `ticker dynamically updates lastSyncText as virtual time advances without network calls`() = runTest(testDispatcher) {
        var currentTime = fixedZonedDateTime
        val initialRefreshMillis = currentTime.toInstant().toEpochMilli()

        every { campusPreferencesRepository.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "Universitas Indonesia",
                latitude = -6.36,
                longitude = 106.82,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = initialRefreshMillis
            )
        )
        every { courseRepository.getCoursesByDayFlow(any()) } returns flowOf(emptyList())
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(emptyList())
        every { weatherRepository.getCurrentWeatherFlow() } returns flowOf(null)

        val offlineAlert = WeatherAlert(
            level = WeatherAlertLevel.UNKNOWN,
            summaryText = "Prakiraan cuaca tidak tersedia (mode offline).",
            temperatureC = 0.0,
            precipitationProb = 0
        )
        every { evaluateWeatherAlertUseCase.invoke(any<List<HourlyForecast>>(), any<Boolean>(), any<Long>()) } returns offlineAlert
        every { evaluateWeatherAlertUseCase.evaluateCurrentWeather(any(), any(), any()) } returns offlineAlert

        val vm = TodayViewModel(
            courseRepository = courseRepository,
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            evaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            dispatchers = appDispatchers,
            clock = { currentTime },
            tickerIntervalMillis = 30_000L
        )
        advanceUntilIdle()

        assertEquals("Pembaruan: Baru saja", vm.uiState.value.lastSyncText)

        // Screen resumes and starts ticker
        vm.onResume()
        runCurrent()

        // Advance time by 65 seconds
        currentTime = currentTime.plusSeconds(65)
        advanceTimeBy(30_001L)
        runCurrent()

        assertEquals("Pembaruan: 1 mnt lalu", vm.uiState.value.lastSyncText)

        // Advance time by another 5 minutes
        currentTime = currentTime.plusMinutes(5)
        advanceTimeBy(30_001L)
        runCurrent()

        assertEquals("Pembaruan: 6 mnt lalu", vm.uiState.value.lastSyncText)

        // Stop ticker on pause
        vm.onPause()
        runCurrent()

        // Verify zero network calls were made
        coVerify(exactly = 0) { weatherRepository.fetchAndCacheForecast(any(), any()) }
    }

    @Test
    fun `checkAndAutoRefreshIfStale triggers silent refresh when cache is older than 60 minutes and cooldown elapsed`() = runTest(testDispatcher) {
        val now = fixedZonedDateTime
        val nowMillis = now.toInstant().toEpochMilli()
        val staleRefreshMillis = nowMillis - (70 * 60 * 1000L) // 70 minutes ago

        every { campusPreferencesRepository.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "Polnes Samarinda",
                latitude = -0.57,
                longitude = 117.14,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = staleRefreshMillis
            )
        )
        every { courseRepository.getCoursesByDayFlow(any()) } returns flowOf(emptyList())
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(emptyList())
        every { weatherRepository.getCurrentWeatherFlow() } returns flowOf(null)
        coEvery { weatherRepository.hasForecasts() } returns true
        coEvery { weatherRepository.fetchAndCacheForecast(any(), any()) } returns Result.success(Unit)

        val offlineAlert = WeatherAlert(
            level = WeatherAlertLevel.UNKNOWN,
            summaryText = "Prakiraan cuaca tidak tersedia (mode offline).",
            temperatureC = 0.0,
            precipitationProb = 0
        )
        every { evaluateWeatherAlertUseCase.invoke(any<List<HourlyForecast>>(), any<Boolean>(), any<Long>()) } returns offlineAlert
        every { evaluateWeatherAlertUseCase.evaluateCurrentWeather(any(), any(), any()) } returns offlineAlert

        val vm = TodayViewModel(
            courseRepository = courseRepository,
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            evaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            dispatchers = appDispatchers,
            clock = { now }
        )
        advanceUntilIdle()

        // Verify network call was made silently on creation / stale check
        coVerify(exactly = 1) { weatherRepository.fetchAndCacheForecast(-0.57, 117.14) }
        coVerify { campusPreferencesRepository.updateLastManualRefresh(nowMillis) }
        // Verify no intrusive snackbar message was posted
        assertEquals(null, vm.uiState.value.refreshFeedbackMessage)
    }

    @Test
    fun `checkAndAutoRefreshIfStale does not trigger refresh when cache is fresh`() = runTest(testDispatcher) {
        val now = fixedZonedDateTime
        val nowMillis = now.toInstant().toEpochMilli()
        val freshRefreshMillis = nowMillis - (30 * 60 * 1000L) // 30 minutes ago (fresh, < 60 min)

        every { campusPreferencesRepository.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "Polnes Samarinda",
                latitude = -0.57,
                longitude = 117.14,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = freshRefreshMillis
            )
        )
        every { courseRepository.getCoursesByDayFlow(any()) } returns flowOf(emptyList())
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(emptyList())
        every { weatherRepository.getCurrentWeatherFlow() } returns flowOf(null)
        coEvery { weatherRepository.hasForecasts() } returns true
        coEvery { weatherRepository.fetchAndCacheForecast(any(), any()) } returns Result.success(Unit)

        val offlineAlert = WeatherAlert(
            level = WeatherAlertLevel.UNKNOWN,
            summaryText = "Prakiraan cuaca tidak tersedia (mode offline).",
            temperatureC = 0.0,
            precipitationProb = 0
        )
        every { evaluateWeatherAlertUseCase.invoke(any<List<HourlyForecast>>(), any<Boolean>(), any<Long>()) } returns offlineAlert
        every { evaluateWeatherAlertUseCase.evaluateCurrentWeather(any(), any(), any()) } returns offlineAlert

        val vm = TodayViewModel(
            courseRepository = courseRepository,
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            evaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            dispatchers = appDispatchers,
            clock = { now }
        )
        advanceUntilIdle()

        vm.checkAndAutoRefreshIfStale()
        advanceUntilIdle()

        // Verify zero network calls were made
        coVerify(exactly = 0) { weatherRepository.fetchAndCacheForecast(any(), any()) }
    }

    @Test
    fun `checkAndAutoRefreshIfStale does not trigger refresh when cooldown is active`() = runTest(testDispatcher) {
        val now = fixedZonedDateTime
        val nowMillis = now.toInstant().toEpochMilli()
        val recentRefreshMillis = nowMillis - (4 * 60 * 1000L) // 4 minutes ago (< 5 min cooldown)

        every { campusPreferencesRepository.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "Polnes Samarinda",
                latitude = -0.57,
                longitude = 117.14,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = recentRefreshMillis
            )
        )
        every { courseRepository.getCoursesByDayFlow(any()) } returns flowOf(emptyList())
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(emptyList())
        every { weatherRepository.getCurrentWeatherFlow() } returns flowOf(null)
        coEvery { weatherRepository.hasForecasts() } returns true
        coEvery { weatherRepository.fetchAndCacheForecast(any(), any()) } returns Result.success(Unit)

        val offlineAlert = WeatherAlert(
            level = WeatherAlertLevel.UNKNOWN,
            summaryText = "Prakiraan cuaca tidak tersedia (mode offline).",
            temperatureC = 0.0,
            precipitationProb = 0
        )
        every { evaluateWeatherAlertUseCase.invoke(any<List<HourlyForecast>>(), any<Boolean>(), any<Long>()) } returns offlineAlert
        every { evaluateWeatherAlertUseCase.evaluateCurrentWeather(any(), any(), any()) } returns offlineAlert

        val vm = TodayViewModel(
            courseRepository = courseRepository,
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            evaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            dispatchers = appDispatchers,
            clock = { now }
        )
        advanceUntilIdle()

        vm.checkAndAutoRefreshIfStale()
        advanceUntilIdle()

        // Verify zero network calls were made
        coVerify(exactly = 0) { weatherRepository.fetchAndCacheForecast(any(), any()) }
    }

    @Test
    fun `overallAssessment and overallAlert are synchronized on high hourly rain probability`() = runTest(testDispatcher) {
        val currentHourIso = "2026-11-23T08:00"
        val testEpoch = fixedZonedDateTime.toInstant().toEpochMilli()
        val currentWeather = CurrentWeather(
            timestampIso = currentHourIso,
            temperatureC = 25.0,
            relativeHumidity = 75,
            apparentTemperatureC = 25.0,
            precipitationMm = 0.0,
            windSpeedKmh = 1.0,
            weatherCode = 0,
            fetchedAtEpochMillis = testEpoch
        )
        val hourlyForecast = HourlyForecast(
            timestampIso = currentHourIso,
            temperatureC = 25.0,
            precipitationProb = 59,
            precipitationMm = 0.0,
            windSpeedKmh = 1.0,
            weatherCode = 0,
            fetchedAtEpochMillis = testEpoch
        )

        every { courseRepository.getCoursesByDayFlow(any()) } returns flowOf(emptyList())
        every { weatherRepository.getAllForecastsFlow() } returns flowOf(listOf(hourlyForecast))
        every { weatherRepository.getCurrentWeatherFlow() } returns flowOf(currentWeather)

        val realUseCase = EvaluateWeatherAlertUseCase()
        viewModel = TodayViewModel(
            courseRepository = courseRepository,
            weatherRepository = weatherRepository,
            campusPreferencesRepository = campusPreferencesRepository,
            evaluateWeatherAlertUseCase = realUseCase,
            dispatchers = appDispatchers,
            clock = { fixedZonedDateTime }
        )

        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNotNull(state.overallAlert)
        assertNotNull(state.overallAssessment)

        assertEquals(WeatherAlertLevel.LEVEL_1, state.overallAlert?.level)
        assertEquals(AlertLevel.WASPADA, state.overallAssessment?.level)
        assertEquals("Waspada Cuaca Hari Ini", state.overallAssessment?.title)
        assertTrue(state.overallAssessment?.description?.contains("Siapkan payung/jas hujan.") == true)
        assertTrue(state.overallAssessment?.description?.contains("berangin") == false)
    }
}
