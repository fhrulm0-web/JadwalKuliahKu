package com.jadwalkuliahku.app.service.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class CourseReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Will be fully implemented in Task 9
    }

    companion object {
        const val ACTION_COURSE_REMINDER = "com.jadwalkuliahku.app.ACTION_COURSE_REMINDER"
        const val EXTRA_COURSE_ID = "extra_course_id"
    }
}
