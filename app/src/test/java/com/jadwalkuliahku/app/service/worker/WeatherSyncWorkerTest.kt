package com.jadwalkuliahku.app.service.worker

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkerParameters
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.model.CampusPreferences
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeatherSyncWorkerTest {

    private lateinit var context: Context
    private val workerParams: WorkerParameters = mockk(relaxed = true)
    private val prefsRepo: CampusPreferencesRepository = mockk(relaxed = true)
    private val weatherRepo: WeatherRepository = mockk(relaxed = true)

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
    }

    @Test
    fun doWork_withNoCoordinatesSet_returnsSuccessWithoutFetching() = runTest {
        every { prefsRepo.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "",
                latitude = 0.0,
                longitude = 0.0,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = 0L
            )
        )

        val worker = WeatherSyncWorker(
            appContext = context,
            workerParams = workerParams,
            injectedPrefsRepo = prefsRepo,
            injectedWeatherRepo = weatherRepo
        )

        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        coVerify(exactly = 0) { weatherRepo.fetchAndCacheForecast(any(), any()) }
    }

    @Test
    fun doWork_withValidCoordinatesAndManualSync_fetchesWeatherAndUpdatesTimestamp() = runTest {
        val lat = -6.8915
        val lon = 107.6107
        every { workerParams.inputData.getBoolean(WeatherSyncWorker.KEY_IS_MANUAL, false) } returns true
        every { prefsRepo.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "ITB Ganesha",
                latitude = lat,
                longitude = lon,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = 1000L
            )
        )
        coEvery { weatherRepo.fetchAndCacheForecast(lat, lon) } returns Result.success(Unit)

        val worker = WeatherSyncWorker(
            appContext = context,
            workerParams = workerParams,
            injectedPrefsRepo = prefsRepo,
            injectedWeatherRepo = weatherRepo
        )

        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        coVerify(exactly = 1) { weatherRepo.fetchAndCacheForecast(lat, lon) }
        coVerify(exactly = 1) { prefsRepo.updateLastManualRefresh(any()) }
    }

    @Test
    fun doWork_withPeriodicSync_doesNotUpdateManualRefreshTimestamp() = runTest {
        val lat = -6.8915
        val lon = 107.6107
        every { workerParams.inputData.getBoolean(WeatherSyncWorker.KEY_IS_MANUAL, false) } returns false
        every { prefsRepo.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "ITB Ganesha",
                latitude = lat,
                longitude = lon,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = 1000L
            )
        )
        coEvery { weatherRepo.fetchAndCacheForecast(lat, lon) } returns Result.success(Unit)

        val worker = WeatherSyncWorker(
            appContext = context,
            workerParams = workerParams,
            injectedPrefsRepo = prefsRepo,
            injectedWeatherRepo = weatherRepo
        )

        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.success(), result)
        coVerify(exactly = 1) { weatherRepo.fetchAndCacheForecast(lat, lon) }
        coVerify(exactly = 0) { prefsRepo.updateLastManualRefresh(any()) }
    }

    @Test
    fun doWork_whenFetchFails_returnsRetry() = runTest {
        val lat = -6.8915
        val lon = 107.6107
        every { prefsRepo.campusPreferencesFlow } returns flowOf(
            CampusPreferences(
                campusName = "ITB Ganesha",
                latitude = lat,
                longitude = lon,
                travelBufferMinutes = 30,
                lastManualRefreshMillis = 1000L
            )
        )
        coEvery { weatherRepo.fetchAndCacheForecast(lat, lon) } returns Result.failure(RuntimeException("Network error"))
        every { workerParams.runAttemptCount } returns 0

        val worker = WeatherSyncWorker(
            appContext = context,
            workerParams = workerParams,
            injectedPrefsRepo = prefsRepo,
            injectedWeatherRepo = weatherRepo
        )

        val result = worker.doWork()

        assertEquals(ListenableWorker.Result.retry(), result)
    }

    @Test
    fun cooldownCheck_enforcesFiveMinuteThreshold() {
        val now = 1_000_000L
        val fourMinutesAgo = now - (4 * 60 * 1000L)
        val sixMinutesAgo = now - (6 * 60 * 1000L)

        // 4 minutes ago is within the 5-minute cooldown
        assertTrue(SyncScheduler.isCooldownActive(lastRefreshMillis = fourMinutesAgo, currentMillis = now))

        // 6 minutes ago has passed the cooldown
        assertFalse(SyncScheduler.isCooldownActive(lastRefreshMillis = sixMinutesAgo, currentMillis = now))
    }

    @Test
    fun syncSchedulerConstants_matchSpecifications() {
        assertEquals(3L, SyncScheduler.PERIODIC_SYNC_INTERVAL_HOURS)
        assertEquals(5 * 60 * 1000L, SyncScheduler.MANUAL_REFRESH_COOLDOWN_MILLIS)
        assertEquals("periodic_weather_sync", SyncScheduler.PERIODIC_WORK_NAME)
        assertEquals("manual_weather_sync", SyncScheduler.MANUAL_WORK_NAME)
    }
}
