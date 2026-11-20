package com.jadwalkuliahku.app.domain.model

data class CampusPreferences(
    val campusName: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val travelBufferMinutes: Int = 30,
    val lastManualRefreshMillis: Long = 0L
) {
    val isConfigured: Boolean
        get() = campusName.isNotBlank() && latitude != 0.0 && longitude != 0.0
}
