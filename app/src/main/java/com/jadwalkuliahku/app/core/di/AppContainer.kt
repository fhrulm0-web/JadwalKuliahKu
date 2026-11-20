package com.jadwalkuliahku.app.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.core.database.AppDatabase
import com.jadwalkuliahku.app.core.datastore.CampusPreferencesRepository
import com.jadwalkuliahku.app.data.course.CourseRepositoryImpl
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.usecase.ValidateScheduleConflictUseCase

private val Context.campusDataStore: DataStore<Preferences> by preferencesDataStore(name = "campus_prefs")

interface AppContainer {
    val dispatchers: AppDispatchers
    val campusPreferencesRepository: CampusPreferencesRepository
    val database: AppDatabase
    val courseRepository: CourseRepository
    val validateScheduleConflictUseCase: ValidateScheduleConflictUseCase
}

class DefaultAppContainer(private val context: Context) : AppContainer {
    override val dispatchers: AppDispatchers by lazy {
        DefaultAppDispatchers()
    }

    override val campusPreferencesRepository: CampusPreferencesRepository by lazy {
        CampusPreferencesRepository(
            dataStore = context.campusDataStore,
            dispatchers = dispatchers
        )
    }

    override val database: AppDatabase by lazy {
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
}
