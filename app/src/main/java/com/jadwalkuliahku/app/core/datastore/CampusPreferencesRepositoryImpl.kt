package com.jadwalkuliahku.app.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.domain.model.CampusPreferences
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.IOException

class CampusPreferencesRepositoryImpl(
    private val dataStore: DataStore<Preferences>,
    private val dispatchers: AppDispatchers
) : CampusPreferencesRepository {
    private object PreferencesKeys {
        val CAMPUS_NAME = stringPreferencesKey("campus_name")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val TRAVEL_BUFFER_MINUTES = intPreferencesKey("travel_buffer_minutes")
        val LAST_MANUAL_REFRESH_MILLIS = longPreferencesKey("last_manual_refresh_millis")
    }

    override val campusPreferencesFlow: Flow<CampusPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            CampusPreferences(
                campusName = preferences[PreferencesKeys.CAMPUS_NAME] ?: "",
                latitude = preferences[PreferencesKeys.LATITUDE] ?: 0.0,
                longitude = preferences[PreferencesKeys.LONGITUDE] ?: 0.0,
                travelBufferMinutes = preferences[PreferencesKeys.TRAVEL_BUFFER_MINUTES] ?: 30,
                lastManualRefreshMillis = preferences[PreferencesKeys.LAST_MANUAL_REFRESH_MILLIS] ?: 0L
            )
        }
        .flowOn(dispatchers.io)

    override suspend fun updateCampusLocation(name: String, latitude: Double, longitude: Double) {
        withContext(dispatchers.io) {
            dataStore.edit { preferences ->
                preferences[PreferencesKeys.CAMPUS_NAME] = name
                preferences[PreferencesKeys.LATITUDE] = latitude
                preferences[PreferencesKeys.LONGITUDE] = longitude
            }
        }
    }

    override suspend fun updateCampusName(name: String) {
        withContext(dispatchers.io) {
            dataStore.edit { preferences ->
                preferences[PreferencesKeys.CAMPUS_NAME] = name
            }
        }
    }

    override suspend fun updateTravelBuffer(bufferMinutes: Int) {
        withContext(dispatchers.io) {
            dataStore.edit { preferences ->
                preferences[PreferencesKeys.TRAVEL_BUFFER_MINUTES] = bufferMinutes
            }
        }
    }

    override suspend fun updateLastManualRefresh(timestampMillis: Long) {
        withContext(dispatchers.io) {
            dataStore.edit { preferences ->
                preferences[PreferencesKeys.LAST_MANUAL_REFRESH_MILLIS] = timestampMillis
            }
        }
    }

    override suspend fun clearCampusPreferences() {
        withContext(dispatchers.io) {
            dataStore.edit { preferences ->
                preferences.clear()
            }
        }
    }
}
