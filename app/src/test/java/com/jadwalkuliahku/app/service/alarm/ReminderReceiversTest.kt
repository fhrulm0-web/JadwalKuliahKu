package com.jadwalkuliahku.app.service.alarm

import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.model.CampusPreferences
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.model.HourlyForecast
import com.jadwalkuliahku.app.domain.model.WeatherAlert
import com.jadwalkuliahku.app.domain.model.WeatherAlertLevel
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import com.jadwalkuliahku.app.domain.usecase.EvaluateWeatherAlertUseCase
import com.jadwalkuliahku.app.service.notification.NotificationHelper
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class ReminderReceiversTest {

    private lateinit var context: Context

    private val courseRepository: CourseRepository = mockk(relaxed = true)
    private val weatherRepository: WeatherRepository = mockk(relaxed = true)
    private val campusPrefsRepository: CampusPreferencesRepository = mockk(relaxed = true)
    private val evaluateWeatherAlertUseCase: EvaluateWeatherAlertUseCase = EvaluateWeatherAlertUseCase()
    private val notificationHelper: NotificationHelper = mockk(relaxed = true)
    private val alarmScheduler: CourseAlarmScheduler = mockk(relaxed = true)

    private val testDispatcher = StandardTestDispatcher()
    private val testDispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        every { campusPrefsRepository.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "Universitas Gadjah Mada",
                latitude = -7.77,
                longitude = 110.37,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = System.currentTimeMillis()
            )
        )
    }

    @Test
    fun courseReminderReceiver_evaluatesWeatherAndShowsNotification() = runTest(testDispatcher) {
        val course = Course(
            id = 10,
            courseName = "Pemrograman Berorientasi Objek",
            room = "Ruang 301",
            dayOfWeek = 1,
            startTimeMinutes = 480, // 08:00
            endTimeMinutes = 600,   // 10:00
            reminderOffsetMinutes = 45,
            isOfflineClass = true,
            isActive = true
        )

        coEvery { courseRepository.getCourseById(10) } returns course

        val mockWeather = listOf(
            HourlyForecast(
                timestampIso = "2026-11-23T08:00",
                temperatureC = 25.0,
                precipitationProb = 85,
                precipitationMm = 4.5,
                windSpeedKmh = 20.0,
                weatherCode = 65, // Heavy rain -> LEVEL_2
                fetchedAtEpochMillis = System.currentTimeMillis()
            )
        )
        coEvery { weatherRepository.getForecastForWindow(any(), any()) } returns mockWeather

        val receiver = CourseReminderReceiver(
            injectedCourseRepository = courseRepository,
            injectedWeatherRepository = weatherRepository,
            injectedCampusPreferencesRepository = campusPrefsRepository,
            injectedEvaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            injectedNotificationHelper = notificationHelper,
            injectedAlarmScheduler = alarmScheduler,
            injectedDispatchers = testDispatchers
        )

        val intent = Intent(CourseAlarmScheduler.ACTION_COURSE_REMINDER).apply {
            putExtra(CourseAlarmScheduler.EXTRA_COURSE_ID, 10)
        }

        receiver.handleCourseReminder(context, intent)
        testDispatcher.scheduler.advanceUntilIdle()

        val alertSlot = slot<WeatherAlert>()
        verify(exactly = 1) {
            notificationHelper.showCourseReminderNotification(
                eq(course),
                capture(alertSlot)
            )
        }

        assertEquals(WeatherAlertLevel.LEVEL_2, alertSlot.captured.level)
        assertTrue(alertSlot.captured.summaryText.startsWith("[Peringatan]"))
        assertFalse(alertSlot.captured.summaryText.any { it.code > 127 }) // Strictly zero non-ASCII emojis

        // Verify alarm is rescheduled for next week
        verify(exactly = 1) {
            alarmScheduler.scheduleCourseAlarm(eq(course))
        }
    }

    @Test
    fun courseReminderReceiver_onlineClass_showsOnlineSummaryText() = runTest(testDispatcher) {
        val course = Course(
            id = 15,
            courseName = "Etika Profesi",
            room = null,
            dayOfWeek = 3,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            reminderOffsetMinutes = 30,
            isOfflineClass = false,
            isActive = true
        )

        coEvery { courseRepository.getCourseById(15) } returns course
        coEvery { weatherRepository.getForecastForWindow(any(), any()) } returns listOf(
            HourlyForecast(
                timestampIso = "2026-11-25T10:00",
                temperatureC = 28.0,
                precipitationProb = 10,
                precipitationMm = 0.0,
                windSpeedKmh = 10.0,
                weatherCode = 1,
                fetchedAtEpochMillis = System.currentTimeMillis()
            )
        )

        val receiver = CourseReminderReceiver(
            injectedCourseRepository = courseRepository,
            injectedWeatherRepository = weatherRepository,
            injectedCampusPreferencesRepository = campusPrefsRepository,
            injectedEvaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            injectedNotificationHelper = notificationHelper,
            injectedAlarmScheduler = alarmScheduler,
            injectedDispatchers = testDispatchers
        )

        val intent = Intent(CourseAlarmScheduler.ACTION_COURSE_REMINDER).apply {
            putExtra(CourseAlarmScheduler.EXTRA_COURSE_ID, 15)
        }

        receiver.handleCourseReminder(context, intent)
        testDispatcher.scheduler.advanceUntilIdle()

        val alertSlot = slot<WeatherAlert>()
        verify(exactly = 1) {
            notificationHelper.showCourseReminderNotification(
                eq(course),
                capture(alertSlot)
            )
        }

        assertTrue(alertSlot.captured.summaryText.startsWith("Kelas Daring"))
    }

    @Test
    fun courseReminderReceiver_whenNoWeatherCached_usesOfflineFallback() = runTest(testDispatcher) {
        val course = Course(
            id = 20,
            courseName = "Kalkulus Lanjut",
            room = "Ruang 102",
            dayOfWeek = 2,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            reminderOffsetMinutes = 45,
            isOfflineClass = true,
            isActive = true
        )

        coEvery { courseRepository.getCourseById(20) } returns course
        coEvery { weatherRepository.getForecastForWindow(any(), any()) } returns emptyList()

        val receiver = CourseReminderReceiver(
            injectedCourseRepository = courseRepository,
            injectedWeatherRepository = weatherRepository,
            injectedCampusPreferencesRepository = campusPrefsRepository,
            injectedEvaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            injectedNotificationHelper = notificationHelper,
            injectedAlarmScheduler = alarmScheduler,
            injectedDispatchers = testDispatchers
        )

        val intent = Intent(CourseAlarmScheduler.ACTION_COURSE_REMINDER).apply {
            putExtra(CourseAlarmScheduler.EXTRA_COURSE_ID, 20)
        }

        receiver.handleCourseReminder(context, intent)
        testDispatcher.scheduler.advanceUntilIdle()

        val alertSlot = slot<WeatherAlert>()
        verify(exactly = 1) {
            notificationHelper.showCourseReminderNotification(
                eq(course),
                capture(alertSlot)
            )
        }

        assertEquals(EvaluateWeatherAlertUseCase.FALLBACK_OFFLINE_TEXT, alertSlot.captured.summaryText)
    }

    @Test
    fun courseReminderReceiver_whenCourseInactiveOrNotFound_doesNotNotify() = runTest(testDispatcher) {
        coEvery { courseRepository.getCourseById(99) } returns null

        val receiver = CourseReminderReceiver(
            injectedCourseRepository = courseRepository,
            injectedWeatherRepository = weatherRepository,
            injectedCampusPreferencesRepository = campusPrefsRepository,
            injectedEvaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            injectedNotificationHelper = notificationHelper,
            injectedAlarmScheduler = alarmScheduler,
            injectedDispatchers = testDispatchers
        )

        val intent = Intent(CourseAlarmScheduler.ACTION_COURSE_REMINDER).apply {
            putExtra(CourseAlarmScheduler.EXTRA_COURSE_ID, 99)
        }

        receiver.handleCourseReminder(context, intent)
        testDispatcher.scheduler.advanceUntilIdle()

        verify(exactly = 0) {
            notificationHelper.showCourseReminderNotification(any(), any())
        }
    }

    @Test
    fun courseReminderReceiver_whenWeatherOrNotificationThrows_stillReschedulesAlarm() = runTest(testDispatcher) {
        val course = Course(
            id = 30,
            courseName = "Jaringan Komputer",
            room = "Lab Jaringan",
            dayOfWeek = 5,
            startTimeMinutes = 540,
            endTimeMinutes = 660,
            reminderOffsetMinutes = 30,
            isOfflineClass = true,
            isActive = true
        )

        coEvery { courseRepository.getCourseById(30) } returns course
        coEvery { weatherRepository.getForecastForWindow(any(), any()) } throws RuntimeException("Transient DB/Network failure")

        val receiver = CourseReminderReceiver(
            injectedCourseRepository = courseRepository,
            injectedWeatherRepository = weatherRepository,
            injectedCampusPreferencesRepository = campusPrefsRepository,
            injectedEvaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            injectedNotificationHelper = notificationHelper,
            injectedAlarmScheduler = alarmScheduler,
            injectedDispatchers = testDispatchers
        )

        val intent = Intent(CourseAlarmScheduler.ACTION_COURSE_REMINDER).apply {
            putExtra(CourseAlarmScheduler.EXTRA_COURSE_ID, 30)
        }

        try {
            receiver.handleCourseReminder(context, intent)
            testDispatcher.scheduler.advanceUntilIdle()
        } catch (_: Exception) {
            // Exceptions within launch may propagate or be handled
        }

        // Must still reschedule weekly alarm despite failure
        verify(exactly = 1) {
            alarmScheduler.scheduleCourseAlarm(eq(course))
        }
    }

    @Test
    fun courseReminderReceiver_crossMidnightClassDate_queriesTargetDayForecast() = runTest(testDispatcher) {
        val course = Course(
            id = 40,
            courseName = "Praktikum Jaringan",
            room = "Lab 1",
            dayOfWeek = 1,
            startTimeMinutes = 30, // 00:30
            endTimeMinutes = 120,  // 02:00
            reminderOffsetMinutes = 45,
            isOfflineClass = true,
            isActive = true
        )

        coEvery { courseRepository.getCourseById(40) } returns course
        val windowSlotStart = slot<String>()
        val windowSlotEnd = slot<String>()
        coEvery {
            weatherRepository.getForecastForWindow(capture(windowSlotStart), capture(windowSlotEnd))
        } returns emptyList()

        val receiver = CourseReminderReceiver(
            injectedCourseRepository = courseRepository,
            injectedWeatherRepository = weatherRepository,
            injectedCampusPreferencesRepository = campusPrefsRepository,
            injectedEvaluateWeatherAlertUseCase = evaluateWeatherAlertUseCase,
            injectedNotificationHelper = notificationHelper,
            injectedAlarmScheduler = alarmScheduler,
            injectedDispatchers = testDispatchers
        )

        val intent = Intent(CourseAlarmScheduler.ACTION_COURSE_REMINDER).apply {
            putExtra(CourseAlarmScheduler.EXTRA_COURSE_ID, 40)
        }

        receiver.handleCourseReminder(context, intent)
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(windowSlotStart.captured.matches(Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:00")))
        assertTrue(windowSlotEnd.captured.matches(Regex("\\d{4}-\\d{2}-\\d{2}T\\d{2}:59")))
    }

    @Test
    fun bootCompletedReceiver_reschedulesAllActiveCoursesOnBoot() = runTest(testDispatcher) {
        val activeCourses = listOf(
            Course(id = 1, courseName = "Matematika", dayOfWeek = 1, startTimeMinutes = 480, endTimeMinutes = 600, isActive = true),
            Course(id = 2, courseName = "Fisika", dayOfWeek = 3, startTimeMinutes = 600, endTimeMinutes = 720, isActive = true)
        )

        coEvery { courseRepository.getActiveCourses() } returns activeCourses

        val receiver = BootCompletedReceiver(
            injectedCourseRepository = courseRepository,
            injectedAlarmScheduler = alarmScheduler,
            injectedDispatchers = testDispatchers
        )

        val intent = Intent(Intent.ACTION_BOOT_COMPLETED)
        receiver.handleBootCompleted(context, intent)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 1) { courseRepository.getActiveCourses() }
        verify(exactly = 1) { alarmScheduler.scheduleCourseAlarm(eq(activeCourses[0])) }
        verify(exactly = 1) { alarmScheduler.scheduleCourseAlarm(eq(activeCourses[1])) }
    }

    @Test
    fun bootCompletedReceiver_reschedulesAllActiveCoursesOnPackageReplaced() = runTest(testDispatcher) {
        val activeCourses = listOf(
            Course(id = 5, courseName = "Basis Data", dayOfWeek = 4, startTimeMinutes = 540, endTimeMinutes = 660, isActive = true)
        )

        coEvery { courseRepository.getActiveCourses() } returns activeCourses

        val receiver = BootCompletedReceiver(
            injectedCourseRepository = courseRepository,
            injectedAlarmScheduler = alarmScheduler,
            injectedDispatchers = testDispatchers
        )

        val intent = Intent(Intent.ACTION_MY_PACKAGE_REPLACED)
        receiver.handleBootCompleted(context, intent)
        testDispatcher.scheduler.advanceUntilIdle()

        verify(exactly = 1) { alarmScheduler.scheduleCourseAlarm(eq(activeCourses[0])) }
    }

    @Test
    fun bootCompletedReceiver_ignoresUnrelatedAction() = runTest(testDispatcher) {
        val receiver = BootCompletedReceiver(
            injectedCourseRepository = courseRepository,
            injectedAlarmScheduler = alarmScheduler,
            injectedDispatchers = testDispatchers
        )

        val intent = Intent("android.intent.action.BATTERY_LOW")
        receiver.handleBootCompleted(context, intent)
        testDispatcher.scheduler.advanceUntilIdle()

        coVerify(exactly = 0) { courseRepository.getActiveCourses() }
        verify(exactly = 0) { alarmScheduler.scheduleCourseAlarm(any()) }
    }
}
