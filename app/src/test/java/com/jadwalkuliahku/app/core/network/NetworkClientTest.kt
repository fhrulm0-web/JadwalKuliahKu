package com.jadwalkuliahku.app.core.network

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class NetworkClientTest {

    @Test
    fun createOkHttpClient_includesUserAgentInterceptor() {
        val client = NetworkClient.createOkHttpClient()
        val userAgentInterceptor = client.interceptors.firstOrNull { interceptor ->
            interceptor.javaClass.name.contains("UserAgent") ||
                interceptor.toString().contains("User-Agent")
        }
        assertNotNull(userAgentInterceptor)
    }

    @Test
    fun createGeocodingOkHttpClient_hasFastTimeouts() {
        val client = NetworkClient.createGeocodingOkHttpClient()
        assertEquals(4000, client.connectTimeoutMillis.toLong())
        assertEquals(4000, client.readTimeoutMillis.toLong())
    }

    @Test
    fun photonApi_hasDefaultIndonesiaBbox() {
        assertEquals("95.0,-11.0,141.0,6.0", PhotonGeocodingApi.DEFAULT_INDONESIA_BBOX)
    }
}
