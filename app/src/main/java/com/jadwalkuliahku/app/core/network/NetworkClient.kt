package com.jadwalkuliahku.app.core.network

import com.jadwalkuliahku.app.BuildConfig
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

class UserAgentInterceptor(
    private val userAgent: String = NetworkClient.DEFAULT_USER_AGENT
) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val original = chain.request()
        val request = original.newBuilder()
            .header("User-Agent", userAgent)
            .build()
        return chain.proceed(request)
    }

    override fun toString(): String = "UserAgentInterceptor(User-Agent=$userAgent)"
}

object NetworkClient {
    const val DEFAULT_USER_AGENT = "JadwalKuliahKu/1.0 (Android; id)"

    val json: Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    fun createOkHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(UserAgentInterceptor())

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(logging)
        }

        return builder.build()
    }

    fun createGeocodingOkHttpClient(): OkHttpClient {
        val builder = OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .addInterceptor(UserAgentInterceptor())

        if (BuildConfig.DEBUG) {
            val logging = HttpLoggingInterceptor().apply {
                level = HttpLoggingInterceptor.Level.BASIC
            }
            builder.addInterceptor(logging)
        }

        return builder.build()
    }

    fun createOpenMeteoApi(
        okHttpClient: OkHttpClient = createOkHttpClient(),
        baseUrl: String = OpenMeteoApi.BASE_URL
    ): OpenMeteoApi {
        val contentType = "application/json".toMediaType()
        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
        return retrofit.create(OpenMeteoApi::class.java)
    }

    fun createPhotonGeocodingApi(
        okHttpClient: OkHttpClient = createGeocodingOkHttpClient(),
        baseUrl: String = PhotonGeocodingApi.BASE_URL
    ): PhotonGeocodingApi {
        val contentType = "application/json".toMediaType()
        val retrofit = Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
        return retrofit.create(PhotonGeocodingApi::class.java)
    }
}
