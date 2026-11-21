package com.jadwalkuliahku.app.service.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.jadwalkuliahku.app.domain.model.Course
import java.time.ZonedDateTime

class CourseAlarmScheduler(
    private val context: Context,
    private val alarmManager: AlarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
) {

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleCourseAlarm(course: Course): Boolean {
        if (!course.isActive) {
            cancelCourseAlarm(course.id)
            return false
        }

        val triggerMillis = calculateNextTriggerMillis(
            dayOfWeek = course.dayOfWeek,
            startTimeMinutes = course.startTimeMinutes,
            reminderOffsetMinutes = course.reminderOffsetMinutes
        )

        val pendingIntent = createPendingIntent(course.id)

        return try {
            if (canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
            }
            true
        } catch (_: SecurityException) {
            try {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerMillis,
                    pendingIntent
                )
                true
            } catch (_: Exception) {
                false
            }
        }
    }

    fun cancelCourseAlarm(courseId: Int) {
        val pendingIntent = createPendingIntent(courseId)
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    /**
     * Backward-compatible alias for [cancelCourseAlarm].
     * Prefer using [cancelCourseAlarm] directly for consistent naming.
     */
    @Deprecated(
        message = "Use cancelCourseAlarm instead for consistent naming across alarm APIs.",
        replaceWith = ReplaceWith("cancelCourseAlarm(courseId)")
    )
    fun cancelAlarm(courseId: Int) {
        cancelCourseAlarm(courseId)
    }

    fun calculateNextTriggerMillis(
        dayOfWeek: Int,
        startTimeMinutes: Int,
        reminderOffsetMinutes: Int,
        now: ZonedDateTime = ZonedDateTime.now()
    ): Long {
        require(dayOfWeek in 1..7) { "dayOfWeek must be between 1 (Monday) and 7 (Sunday)" }
        require(startTimeMinutes in 0..1439) { "startTimeMinutes must be within [0, 1439]" }

        val nowDate = now.toLocalDate()
        val nowMillis = now.toInstant().toEpochMilli()

        for (dayOffset in 0L..14L) {
            val candidateDate = nowDate.plusDays(dayOffset)
            if (candidateDate.dayOfWeek.value == dayOfWeek) {
                val classStart = candidateDate.atTime(
                    startTimeMinutes / 60,
                    startTimeMinutes % 60
                ).atZone(now.zone)

                val triggerTime = classStart.minusMinutes(reminderOffsetMinutes.toLong())
                val triggerMillis = triggerTime.toInstant().toEpochMilli()

                if (triggerMillis > nowMillis) {
                    return triggerMillis
                }
            }
        }

        val firstCandidateDate = nowDate.plusDays(
            ((dayOfWeek - nowDate.dayOfWeek.value + 7) % 7).toLong()
        )
        val fallbackTime = firstCandidateDate.atTime(
            startTimeMinutes / 60,
            startTimeMinutes % 60
        ).atZone(now.zone).minusMinutes(reminderOffsetMinutes.toLong())
        return fallbackTime.plusWeeks(1).toInstant().toEpochMilli()
    }

    private fun createPendingIntent(courseId: Int): PendingIntent {
        val intent = Intent(context, CourseReminderReceiver::class.java).apply {
            action = ACTION_COURSE_REMINDER
            putExtra(EXTRA_COURSE_ID, courseId)
        }
        return PendingIntent.getBroadcast(
            context,
            courseId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val ACTION_COURSE_REMINDER = "com.jadwalkuliahku.app.ACTION_COURSE_REMINDER"
        const val EXTRA_COURSE_ID = "extra_course_id"
    }
}
