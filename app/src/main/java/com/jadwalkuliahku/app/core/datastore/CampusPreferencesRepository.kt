package com.jadwalkuliahku.app.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.jadwalkuliahku.app.core.common.AppDispatchers

typealias CampusPreferencesRepository = com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository

fun CampusPreferencesRepository(
    dataStore: DataStore<Preferences>,
    dispatchers: AppDispatchers
): CampusPreferencesRepository = CampusPreferencesRepositoryImpl(dataStore, dispatchers)
