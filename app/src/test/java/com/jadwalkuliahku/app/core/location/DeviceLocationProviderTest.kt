package com.jadwalkuliahku.app.core.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class DeviceLocationProviderTest {

    private val context: Context = mockk(relaxed = true)
    private val locationManager: LocationManager = mockk(relaxed = true)
    private var finePermissionGranted = false
    private var coarsePermissionGranted = false

    private lateinit var provider: AndroidDeviceLocationProvider

    @Before
    fun setUp() {
        finePermissionGranted = false
        coarsePermissionGranted = false

        provider = AndroidDeviceLocationProvider(
            context = context,
            locationManager = locationManager,
            permissionChecker = { _, perm ->
                when (perm) {
                    Manifest.permission.ACCESS_FINE_LOCATION -> if (finePermissionGranted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
                    Manifest.permission.ACCESS_COARSE_LOCATION -> if (coarsePermissionGranted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED
                    else -> PackageManager.PERMISSION_DENIED
                }
            }
        )
    }

    @Test
    fun hasLocationPermission_returnsFalse_whenPermissionsDenied() {
        finePermissionGranted = false
        coarsePermissionGranted = false

        assertFalse(provider.hasLocationPermission())
    }

    @Test
    fun hasLocationPermission_returnsTrue_whenFinePermissionGranted() {
        finePermissionGranted = true
        coarsePermissionGranted = false

        assertTrue(provider.hasLocationPermission())
    }

    @Test
    fun hasLocationPermission_returnsTrue_whenCoarsePermissionGranted() {
        finePermissionGranted = false
        coarsePermissionGranted = true

        assertTrue(provider.hasLocationPermission())
    }

    @Test
    fun getCurrentLocation_returnsNull_whenNoPermission() = runTest {
        finePermissionGranted = false
        coarsePermissionGranted = false

        val location = provider.getCurrentLocation()
        assertNull(location)
    }

    @Test
    fun getCurrentLocation_returnsBestLastKnownLocation_whenAvailable() = runTest {
        finePermissionGranted = true
        every { locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) } returns true

        val mockLocation = mockk<Location>(relaxed = true)
        every { mockLocation.latitude } returns -0.5350
        every { mockLocation.longitude } returns 117.1240
        every { mockLocation.time } returns 1000L
        every { locationManager.getLastKnownLocation(LocationManager.GPS_PROVIDER) } returns mockLocation

        val result = provider.getCurrentLocation()
        assertEquals(-0.5350, result?.first ?: 0.0, 0.0001)
        assertEquals(117.1240, result?.second ?: 0.0, 0.0001)
    }
}
