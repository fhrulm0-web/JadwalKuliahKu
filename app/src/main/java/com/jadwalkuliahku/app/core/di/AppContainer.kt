package com.jadwalkuliahku.app.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.core.database.AppDatabase
import com.jadwalkuliahku.app.core.datastore.CampusPreferencesRepositoryImpl
import com.jadwalkuliahku.app.core.location.AndroidDeviceLocationProvider
import com.jadwalkuliahku.app.core.location.DeviceLocationProvider
import com.jadwalkuliahku.app.core.location.LocationSearchHelper
import com.jadwalkuliahku.app.core.network.NetworkClient
import com.jadwalkuliahku.app.core.network.OpenMeteoApi
import com.jadwalkuliahku.app.core.network.PhotonGeocodingApi
import com.jadwalkuliahku.app.data.course.CourseRepositoryImpl
import com.jadwalkuliahku.app.data.weather.WeatherCacheDao
import com.jadwalkuliahku.app.data.weather.WeatherRepositoryImpl
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.repository.WeatherRepository
import com.jadwalkuliahku.app.domain.usecase.DeleteAllCoursesUseCase
import com.jadwalkuliahku.app.domain.usecase.EvaluateWeatherAlertUseCase
import com.jadwalkuliahku.app.domain.usecase.ValidateScheduleConflictUseCase
import com.jadwalkuliahku.app.service.alarm.CourseAlarmScheduler
import com.jadwalkuliahku.app.service.notification.NotificationHelper
import com.jadwalkuliahku.app.service.worker.SyncScheduler

private val Context.campusDataStore: DataStore<Preferences> by preferencesDataStore(name = "campus_prefs")

interface AppContainer {
    val dispatchers: AppDispatchers
    val campusPreferencesRepository: CampusPreferencesRepository
    val courseRepository: CourseRepository
    val validateScheduleConflictUseCase: ValidateScheduleConflictUseCase
    val weatherRepository: WeatherRepository
    val evaluateWeatherAlertUseCase: EvaluateWeatherAlertUseCase
    val syncScheduler: SyncScheduler
    val notificationHelper: NotificationHelper
    val courseAlarmScheduler: CourseAlarmScheduler
    val locationSearchHelper: LocationSearchHelper
    val deleteAllCoursesUseCase: DeleteAllCoursesUseCase
    val photonGeocodingApi: PhotonGeocodingApi
    val deviceLocationProvider: DeviceLocationProvider
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val dispatchers: AppDispatchers by lazy {
        DefaultAppDispatchers()
    }

    override val campusPreferencesRepository: CampusPreferencesRepository by lazy {
        CampusPreferencesRepositoryImpl(
            dataStore = context.campusDataStore,
            dispatchers = dispatchers
        )
    }

    private val database: AppDatabase by lazy {
        AppDatabase.getDatabase(context)
    }

    override val courseRepository: CourseRepository by lazy {
        CourseRepositoryImpl(
            courseDao = database.courseDao(),
            dispatchers = dispatchers
        )
    }

    override val validateScheduleConflictUseCase: ValidateScheduleConflictUseCase by lazy {
        ValidateScheduleConflictUseCase(courseRepository)
    }

    override val deleteAllCoursesUseCase: DeleteAllCoursesUseCase by lazy {
        DeleteAllCoursesUseCase(
            courseRepository = courseRepository,
            courseAlarmScheduler = courseAlarmScheduler
        )
    }

    private val openMeteoApi: OpenMeteoApi by lazy {
        NetworkClient.createOpenMeteoApi()
    }

    override val photonGeocodingApi: PhotonGeocodingApi by lazy {
        NetworkClient.createPhotonGeocodingApi()
    }

    private val weatherCacheDao: WeatherCacheDao by lazy {
        database.weatherCacheDao()
    }

    override val weatherRepository: WeatherRepository by lazy {
        WeatherRepositoryImpl(
            openMeteoApi = openMeteoApi,
            weatherCacheDao = weatherCacheDao,
            dispatchers = dispatchers
        )
    }

    override val evaluateWeatherAlertUseCase: EvaluateWeatherAlertUseCase by lazy {
        EvaluateWeatherAlertUseCase()
    }

    override val syncScheduler: SyncScheduler by lazy {
        SyncScheduler(
            context = context,
            campusPreferencesRepository = campusPreferencesRepository
        )
    }

    override val notificationHelper: NotificationHelper by lazy {
        NotificationHelper(context)
    }

    override val courseAlarmScheduler: CourseAlarmScheduler by lazy {
        CourseAlarmScheduler(context)
    }

    override val locationSearchHelper: LocationSearchHelper by lazy {
        LocationSearchHelper(
            context = context,
            openMeteoApi = openMeteoApi,
            photonGeocodingApi = photonGeocodingApi,
            dispatchers = dispatchers
        )
    }

    override val deviceLocationProvider: DeviceLocationProvider by lazy {
        AndroidDeviceLocationProvider(context)
    }
}
