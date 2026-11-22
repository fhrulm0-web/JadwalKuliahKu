package com.jadwalkuliahku.app.core.network

import com.jadwalkuliahku.app.data.weather.dto.PhotonResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface PhotonGeocodingApi {

    @GET("api/")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int = 10,
        @Query("lang") lang: String = "id",
        @Query("bbox") bbox: String? = DEFAULT_INDONESIA_BBOX
    ): PhotonResponseDto

    @GET("reverse")
    suspend fun reverseGeocode(
        @Query("lat") latitude: Double,
        @Query("lon") longitude: Double,
        @Query("lang") lang: String = "id"
    ): PhotonResponseDto

    companion object {
        const val BASE_URL = "https://photon.komoot.io/"
        const val DEFAULT_INDONESIA_BBOX = "95.0,-11.0,141.0,6.0"
    }
}
