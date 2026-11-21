package com.jadwalkuliahku.app.service.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import kotlinx.coroutines.flow.first

class WeatherSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters,
    private val injectedPrefsRepo: CampusPreferencesRepository? = null,
    private val injectedWeatherRepo: WeatherRepository? = null
) : CoroutineWorker(appContext, workerParams) {

    constructor(appContext: Context, workerParams: WorkerParameters) : this(
        appContext = appContext,
        workerParams = workerParams,
        injectedPrefsRepo = null,
        injectedWeatherRepo = null
    )

    override suspend fun doWork(): Result {
        val prefsRepo = injectedPrefsRepo
            ?: (applicationContext as? JadwalKuliahApp)?.container?.campusPreferencesRepository
            ?: return Result.failure()

        val weatherRepo = injectedWeatherRepo
            ?: (applicationContext as? JadwalKuliahApp)?.container?.weatherRepository
            ?: return Result.failure()

        val campusPrefs = prefsRepo.campusPreferencesFlow.first()
        if (campusPrefs.latitude == 0.0 && campusPrefs.longitude == 0.0) {
            return Result.success()
        }

        val syncResult = weatherRepo.fetchAndCacheForecast(
            latitude = campusPrefs.latitude,
            longitude = campusPrefs.longitude
        )

        return if (syncResult.isSuccess) {
            val isManual = inputData.getBoolean(KEY_IS_MANUAL, false)
            if (isManual) {
                prefsRepo.updateLastManualRefresh(System.currentTimeMillis())
            }
            Result.success()
        } else {
            if (runAttemptCount < MAX_RUN_ATTEMPTS) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }

    companion object {
        const val MAX_RUN_ATTEMPTS = 3
        const val KEY_IS_MANUAL = "is_manual"
    }
}
