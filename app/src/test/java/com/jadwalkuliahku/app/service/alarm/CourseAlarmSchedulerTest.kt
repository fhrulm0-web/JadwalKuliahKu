package com.jadwalkuliahku.app.service.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.service.notification.NotificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowAlarmManager
import org.robolectric.shadows.ShadowNotificationManager
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class CourseAlarmSchedulerTest {

    private lateinit var context: Context
    private lateinit var alarmManager: AlarmManager
    private lateinit var shadowAlarmManager: ShadowAlarmManager
    private val zoneId = ZoneId.of("Asia/Jakarta")

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        shadowAlarmManager = shadowOf(alarmManager)
    }

    @Test
    fun notificationHelper_createsHighImportanceChannel() {
        val helper = NotificationHelper(context)
        helper.createNotificationChannel()

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel: NotificationChannel? = notificationManager.getNotificationChannel(NotificationHelper.CHANNEL_ID)

        assertNotNull("Notification channel should be created", channel)
        assertEquals(NotificationHelper.CHANNEL_ID, channel?.id)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel?.importance)
    }

    @Test
    fun calculateNextTriggerMillis_upcomingToday_schedulesSameDay() {
        val scheduler = CourseAlarmScheduler(context, alarmManager)

        // Today is Monday 2026-11-23 07:00:00
        val fixedNow = ZonedDateTime.of(
            LocalDateTime.of(2026, 11, 23, 7, 0, 0),
            zoneId
        )

        // Course on Monday (day 1) at 08:30 (510 min), reminder offset 45 min -> trigger 07:45
        val triggerMillis = scheduler.calculateNextTriggerMillis(
            dayOfWeek = 1,
            startTimeMinutes = 510,
            reminderOffsetMinutes = 45,
            now = fixedNow
        )

        val triggerTime = ZonedDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(triggerMillis),
            zoneId
        )

        assertEquals(2026, triggerTime.year)
        assertEquals(11, triggerTime.monthValue)
        assertEquals(23, triggerTime.dayOfMonth)
        assertEquals(7, triggerTime.hour)
        assertEquals(45, triggerTime.minute)
    }

    @Test
    fun calculateNextTriggerMillis_alreadyPassedToday_schedulesNextWeek() {
        val scheduler = CourseAlarmScheduler(context, alarmManager)

        // Today is Monday 2026-11-23 08:00:00
        val fixedNow = ZonedDateTime.of(
            LocalDateTime.of(2026, 11, 23, 8, 0, 0),
            zoneId
        )

        // Course on Monday (day 1) at 08:30 (510 min), reminder offset 45 min -> trigger was 07:45 (already passed)
        val triggerMillis = scheduler.calculateNextTriggerMillis(
            dayOfWeek = 1,
            startTimeMinutes = 510,
            reminderOffsetMinutes = 45,
            now = fixedNow
        )

        val triggerTime = ZonedDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(triggerMillis),
            zoneId
        )

        // Must schedule for next Monday: 2026-11-30 07:45
        assertEquals(2026, triggerTime.year)
        assertEquals(11, triggerTime.monthValue)
        assertEquals(30, triggerTime.dayOfMonth)
        assertEquals(7, triggerTime.hour)
        assertEquals(45, triggerTime.minute)
    }

    @Test
    fun calculateNextTriggerMillis_differentDayOfWeek_schedulesTargetDay() {
        val scheduler = CourseAlarmScheduler(context, alarmManager)

        // Today is Monday 2026-11-23 09:00:00
        val fixedNow = ZonedDateTime.of(
            LocalDateTime.of(2026, 11, 23, 9, 0, 0),
            zoneId
        )

        // Course on Thursday (day 4) at 10:00 (600 min), reminder offset 30 min -> trigger Thursday 09:30
        val triggerMillis = scheduler.calculateNextTriggerMillis(
            dayOfWeek = 4,
            startTimeMinutes = 600,
            reminderOffsetMinutes = 30,
            now = fixedNow
        )

        val triggerTime = ZonedDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(triggerMillis),
            zoneId
        )

        assertEquals(2026, triggerTime.year)
        assertEquals(11, triggerTime.monthValue)
        assertEquals(26, triggerTime.dayOfMonth) // Thursday is 26th
        assertEquals(9, triggerTime.hour)
        assertEquals(30, triggerTime.minute)
    }

    @Test
    fun calculateNextTriggerMillis_crossingMidnight_schedulesPreviousEvening() {
        val scheduler = CourseAlarmScheduler(context, alarmManager)

        // Today is Sunday 2026-11-22 22:00:00
        val fixedNow = ZonedDateTime.of(
            LocalDateTime.of(2026, 11, 22, 22, 0, 0),
            zoneId
        )

        // Course on Monday (day 1) at 00:30 (30 min), reminder offset 45 min -> trigger Sunday 23:45
        val triggerMillis = scheduler.calculateNextTriggerMillis(
            dayOfWeek = 1,
            startTimeMinutes = 30,
            reminderOffsetMinutes = 45,
            now = fixedNow
        )

        val triggerTime = ZonedDateTime.ofInstant(
            java.time.Instant.ofEpochMilli(triggerMillis),
            zoneId
        )

        assertEquals(2026, triggerTime.year)
        assertEquals(11, triggerTime.monthValue)
        assertEquals(22, triggerTime.dayOfMonth) // Sunday 22nd
        assertEquals(23, triggerTime.hour)
        assertEquals(45, triggerTime.minute)
    }

    @Test(expected = IllegalArgumentException::class)
    fun calculateNextTriggerMillis_invalidDayOfWeek_throwsException() {
        val scheduler = CourseAlarmScheduler(context, alarmManager)
        scheduler.calculateNextTriggerMillis(dayOfWeek = 8, startTimeMinutes = 500, reminderOffsetMinutes = 30)
    }

    @Test
    fun scheduleCourseAlarm_whenActive_setsExactAlarm() {
        val scheduler = CourseAlarmScheduler(context, alarmManager)

        val course = Course(
            id = 42,
            courseName = "Sistem Operasi",
            room = "Lab 2",
            dayOfWeek = 2,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            reminderOffsetMinutes = 45,
            isOfflineClass = true,
            isActive = true
        )

        val scheduled = scheduler.scheduleCourseAlarm(course)
        assertTrue(scheduled)

        val nextAlarm = shadowAlarmManager.scheduledAlarms.firstOrNull()
        assertNotNull("Alarm should be scheduled in AlarmManager", nextAlarm)
        assertTrue(nextAlarm!!.triggerAtTime > System.currentTimeMillis())
        assertEquals(AlarmManager.RTC_WAKEUP, nextAlarm.type)
    }

    @Test
    fun scheduleCourseAlarm_whenInactive_cancelsAlarmAndDoesNotSchedule() {
        val scheduler = CourseAlarmScheduler(context, alarmManager)

        val course = Course(
            id = 42,
            courseName = "Sistem Operasi",
            room = "Lab 2",
            dayOfWeek = 2,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            reminderOffsetMinutes = 45,
            isOfflineClass = true,
            isActive = false
        )

        val scheduled = scheduler.scheduleCourseAlarm(course)
        assertFalse(scheduled)

        val alarms = shadowAlarmManager.scheduledAlarms
        assertTrue("No alarm should be scheduled for inactive course", alarms.isEmpty())
    }

    @Test
    fun cancelCourseAlarm_cancelsPendingIntentInAlarmManager() {
        val scheduler = CourseAlarmScheduler(context, alarmManager)

        val course = Course(
            id = 99,
            courseName = "Algoritma",
            room = "Lab 1",
            dayOfWeek = 3,
            startTimeMinutes = 500,
            endTimeMinutes = 600,
            reminderOffsetMinutes = 45,
            isOfflineClass = true,
            isActive = true
        )

        scheduler.scheduleCourseAlarm(course)
        assertTrue("Alarm should be scheduled", shadowAlarmManager.scheduledAlarms.isNotEmpty())

        scheduler.cancelCourseAlarm(courseId = 99)
        assertTrue("Alarm should be cancelled", shadowAlarmManager.scheduledAlarms.isEmpty())
    }

    @Test
    fun canScheduleExactAlarms_reflectsAlarmManagerStatus() {
        val mockAlarmManager = io.mockk.mockk<AlarmManager>()
        val mockScheduler = CourseAlarmScheduler(context, mockAlarmManager)

        io.mockk.every { mockAlarmManager.canScheduleExactAlarms() } returns true
        assertTrue(mockScheduler.canScheduleExactAlarms())

        io.mockk.every { mockAlarmManager.canScheduleExactAlarms() } returns false
        assertFalse(mockScheduler.canScheduleExactAlarms())
    }
}
