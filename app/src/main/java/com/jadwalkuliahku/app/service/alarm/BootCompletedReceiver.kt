package com.jadwalkuliahku.app.service.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class BootCompletedReceiver(
    private val injectedCourseRepository: CourseRepository? = null,
    private val injectedAlarmScheduler: CourseAlarmScheduler? = null,
    private val injectedDispatchers: AppDispatchers? = null
) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        handleBootCompleted(context, intent) {
            pendingResult?.finish()
        }
    }

    fun handleBootCompleted(
        context: Context,
        intent: Intent,
        onComplete: (() -> Unit)? = null
    ) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            onComplete?.invoke()
            return
        }

        val appContainer = (context.applicationContext as? JadwalKuliahApp)?.container
        val courseRepo = injectedCourseRepository ?: appContainer?.courseRepository ?: return onComplete?.invoke() ?: Unit
        val alarmScheduler = injectedAlarmScheduler ?: appContainer?.courseAlarmScheduler ?: return onComplete?.invoke() ?: Unit
        val dispatchers = injectedDispatchers ?: appContainer?.dispatchers ?: return onComplete?.invoke() ?: Unit

        CoroutineScope(dispatchers.io).launch {
            try {
                val activeCourses = courseRepo.getActiveCourses()
                for (course in activeCourses) {
                    alarmScheduler.scheduleCourseAlarm(course)
                }
            } finally {
                onComplete?.invoke()
            }
        }
    }
}
