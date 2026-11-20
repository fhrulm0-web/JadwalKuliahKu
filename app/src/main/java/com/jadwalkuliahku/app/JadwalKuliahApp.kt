package com.jadwalkuliahku.app

import android.app.Application
import com.jadwalkuliahku.app.core.di.AppContainer
import com.jadwalkuliahku.app.core.di.DefaultAppContainer

class JadwalKuliahApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
        container.notificationHelper.createNotificationChannel()
        container.syncScheduler.schedulePeriodicWeatherSync()
    }
}
