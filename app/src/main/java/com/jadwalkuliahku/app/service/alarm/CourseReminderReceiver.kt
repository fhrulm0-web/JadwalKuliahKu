package com.jadwalkuliahku.app.service.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.datastore.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import com.jadwalkuliahku.app.domain.usecase.EvaluateWeatherAlertUseCase
import com.jadwalkuliahku.app.service.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

class CourseReminderReceiver(
    private val injectedCourseRepository: CourseRepository? = null,
    private val injectedWeatherRepository: WeatherRepository? = null,
    private val injectedCampusPreferencesRepository: CampusPreferencesRepository? = null,
    private val injectedEvaluateWeatherAlertUseCase: EvaluateWeatherAlertUseCase? = null,
    private val injectedNotificationHelper: NotificationHelper? = null,
    private val injectedAlarmScheduler: CourseAlarmScheduler? = null,
    private val injectedDispatchers: AppDispatchers? = null
) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        handleCourseReminder(context, intent) {
            pendingResult?.finish()
        }
    }

    fun handleCourseReminder(
        context: Context,
        intent: Intent,
        onComplete: (() -> Unit)? = null
    ) {
        if (intent.action != ACTION_COURSE_REMINDER && intent.action != CourseAlarmScheduler.ACTION_COURSE_REMINDER) {
            onComplete?.invoke()
            return
        }

        val courseId = intent.getIntExtra(EXTRA_COURSE_ID, -1)
        if (courseId == -1) {
            onComplete?.invoke()
            return
        }

        val appContainer = (context.applicationContext as? JadwalKuliahApp)?.container

        val courseRepo = injectedCourseRepository ?: appContainer?.courseRepository ?: return onComplete?.invoke() ?: Unit
        val weatherRepo = injectedWeatherRepository ?: appContainer?.weatherRepository ?: return onComplete?.invoke() ?: Unit
        val campusPrefsRepo = injectedCampusPreferencesRepository ?: appContainer?.campusPreferencesRepository ?: return onComplete?.invoke() ?: Unit
        val alertUseCase = injectedEvaluateWeatherAlertUseCase ?: appContainer?.evaluateWeatherAlertUseCase ?: return onComplete?.invoke() ?: Unit
        val notificationHelper = injectedNotificationHelper ?: appContainer?.notificationHelper ?: return onComplete?.invoke() ?: Unit
        val alarmScheduler = injectedAlarmScheduler ?: appContainer?.courseAlarmScheduler ?: return onComplete?.invoke() ?: Unit
        val dispatchers = injectedDispatchers ?: appContainer?.dispatchers ?: return onComplete?.invoke() ?: Unit

        CoroutineScope(dispatchers.io).launch {
            try {
                val course = courseRepo.getCourseById(courseId)
                if (course == null || !course.isActive) {
                    return@launch
                }

                try {
                    val campusPrefs = campusPrefsRepo.campusPreferencesFlow.first()
                    val travelBuffer = campusPrefs.travelBufferMinutes

                    val now = LocalDateTime.now()
                    val classDate = now.plusMinutes(course.reminderOffsetMinutes.toLong()).toLocalDate()
                    val classStartTime = classDate.atTime(0, 0).plusMinutes(course.startTimeMinutes.toLong())
                    val windowStart = classStartTime.minusMinutes(travelBuffer.toLong())
                    val windowEnd = classDate.atTime(0, 0).plusMinutes(course.endTimeMinutes.toLong())

                    val startIso = String.format(
                        Locale.US,
                        "%04d-%02d-%02dT%02d:00",
                        windowStart.year, windowStart.monthValue, windowStart.dayOfMonth, windowStart.hour
                    )
                    val endIso = String.format(
                        Locale.US,
                        "%04d-%02d-%02dT%02d:59",
                        windowEnd.year, windowEnd.monthValue, windowEnd.dayOfMonth, windowEnd.hour
                    )

                    val cachedForecasts = try {
                        weatherRepo.getForecastForWindow(startIso, endIso)
                    } catch (_: Exception) {
                        emptyList()
                    }
                    val weatherAlert = alertUseCase(cachedForecasts, course.isOfflineClass)

                    try {
                        notificationHelper.showCourseReminderNotification(course, weatherAlert)
                    } catch (_: Exception) {
                        // Ignore notification dispatch failure
                    }
                } catch (_: Exception) {
                    // Suppress any other transient errors
                } finally {
                    // Reschedule for next weekly occurrence even if weather lookup or notification dispatch fails
                    alarmScheduler.scheduleCourseAlarm(course)
                }
            } finally {
                onComplete?.invoke()
            }
        }
    }

    companion object {
        const val ACTION_COURSE_REMINDER = "com.jadwalkuliahku.app.ACTION_COURSE_REMINDER"
        const val EXTRA_COURSE_ID = "extra_course_id"
    }
}
