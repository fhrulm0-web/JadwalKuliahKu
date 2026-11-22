package com.jadwalkuliahku.app.domain.model

data class CampusLocation(
    val id: Long = 0L,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val adminRegion: String? = null,
    val subLabel: String? = null
)
