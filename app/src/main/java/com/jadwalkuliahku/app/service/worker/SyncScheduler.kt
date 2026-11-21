package com.jadwalkuliahku.app.service.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class SyncScheduler(
    private val context: Context,
    private val campusPreferencesRepository: CampusPreferencesRepository,
    private val workManager: WorkManager = WorkManager.getInstance(context)
) {
    fun schedulePeriodicWeatherSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val periodicRequest = PeriodicWorkRequestBuilder<WeatherSyncWorker>(
            PERIODIC_SYNC_INTERVAL_HOURS, TimeUnit.HOURS
        )
            .setConstraints(constraints)
            .build()

        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            periodicRequest
        )
    }

    suspend fun triggerManualSync(
        currentTimeMillis: Long = System.currentTimeMillis(),
        force: Boolean = false
    ): Boolean {
        val prefs = campusPreferencesRepository.campusPreferencesFlow.first()

        if (!force && isCooldownActive(prefs.lastManualRefreshMillis, currentTimeMillis)) {
            return false
        }

        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val inputData = Data.Builder()
            .putBoolean(WeatherSyncWorker.KEY_IS_MANUAL, true)
            .build()

        val oneTimeRequest = OneTimeWorkRequestBuilder<WeatherSyncWorker>()
            .setConstraints(constraints)
            .setInputData(inputData)
            .build()

        workManager.enqueueUniqueWork(
            MANUAL_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            oneTimeRequest
        )
        return true
    }

    fun cancelAllSync() {
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
        workManager.cancelUniqueWork(MANUAL_WORK_NAME)
    }

    companion object {
        const val PERIODIC_WORK_NAME = "periodic_weather_sync"
        const val MANUAL_WORK_NAME = "manual_weather_sync"
        const val PERIODIC_SYNC_INTERVAL_HOURS = 3L
        const val MANUAL_REFRESH_COOLDOWN_MILLIS = 5 * 60 * 1000L // 5 minutes

        fun isCooldownActive(
            lastRefreshMillis: Long,
            currentMillis: Long = System.currentTimeMillis()
        ): Boolean {
            return (currentMillis - lastRefreshMillis) < MANUAL_REFRESH_COOLDOWN_MILLIS
        }
    }
}
