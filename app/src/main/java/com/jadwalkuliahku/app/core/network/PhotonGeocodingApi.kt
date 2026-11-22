package com.jadwalkuliahku.app.core.network

import com.jadwalkuliahku.app.data.weather.dto.PhotonResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface PhotonGeocodingApi {

    @GET("api/")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int = 10,
        @Query("lang") lang: String = "id"
    ): PhotonResponseDto

    companion object {
        const val BASE_URL = "https://photon.komoot.io/"
    }
}
