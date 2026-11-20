package com.jadwalkuliahku.app.core.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.core.datastore.CampusPreferencesRepository

private val Context.campusDataStore: DataStore<Preferences> by preferencesDataStore(name = "campus_prefs")

interface AppContainer {
    val dispatchers: AppDispatchers
    val campusPreferencesRepository: CampusPreferencesRepository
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
}
