package com.jadwalkuliahku.app.domain.repository

import com.jadwalkuliahku.app.domain.model.CampusPreferences
import kotlinx.coroutines.flow.Flow

interface CampusPreferencesRepository {
    val campusPreferencesFlow: Flow<CampusPreferences>

    suspend fun updateCampusLocation(name: String, latitude: Double, longitude: Double)
    suspend fun updateCampusName(name: String)
    suspend fun updateTravelBuffer(bufferMinutes: Int)
    suspend fun updateLastManualRefresh(timestampMillis: Long)
    suspend fun clearCampusPreferences()
}
