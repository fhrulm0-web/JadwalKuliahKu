package com.jadwalkuliahku.app.core.datastore

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.domain.repository.CampusPreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class CampusPreferencesRepositoryTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher + Job())

    private lateinit var testDataStore: DataStore<Preferences>
    private lateinit var repository: CampusPreferencesRepository

    @Before
    fun setUp() {
        val testFile = tempFolder.newFile("test_campus_prefs.preferences_pb")
        testDataStore = PreferenceDataStoreFactory.create(
            scope = testScope,
            produceFile = { testFile }
        )
        val dispatchers = object : AppDispatchers {
            override val io = testDispatcher
            override val default = testDispatcher
            override val main = testDispatcher
        }
        repository = CampusPreferencesRepositoryImpl(testDataStore, dispatchers)
    }

    @Test
    fun defaultPreferences_haveDefaultValues() = runTest(testDispatcher) {
        val prefs = repository.campusPreferencesFlow.first()
        assertEquals("", prefs.campusName)
        assertEquals(0.0, prefs.latitude, 0.001)
        assertEquals(0.0, prefs.longitude, 0.001)
        assertEquals(30, prefs.travelBufferMinutes)
        assertEquals(0L, prefs.lastManualRefreshMillis)
        assertFalse(prefs.isConfigured)
    }

    @Test
    fun updateCampusLocation_persistsValuesCorrectly() = runTest(testDispatcher) {
        repository.updateCampusLocation(
            name = "Universitas Gadjah Mada",
            latitude = -7.77,
            longitude = 110.37
        )

        val prefs = repository.campusPreferencesFlow.first()
        assertEquals("Universitas Gadjah Mada", prefs.campusName)
        assertEquals(-7.77, prefs.latitude, 0.001)
        assertEquals(110.37, prefs.longitude, 0.001)
        assertTrue(prefs.isConfigured)
    }

    @Test
    fun updateCampusName_updatesNameWithoutChangingCoordinates() = runTest(testDispatcher) {
        repository.updateCampusLocation(
            name = "Polnes",
            latitude = -0.5350,
            longitude = 117.1240
        )
        repository.updateCampusName("Politeknik Negeri Samarinda - Kampus Utama")

        val prefs = repository.campusPreferencesFlow.first()
        assertEquals("Politeknik Negeri Samarinda - Kampus Utama", prefs.campusName)
        assertEquals(-0.5350, prefs.latitude, 0.001)
        assertEquals(117.1240, prefs.longitude, 0.001)
    }

    @Test
    fun updateTravelBuffer_persistsValueCorrectly() = runTest(testDispatcher) {
        repository.updateTravelBuffer(45)

        val prefs = repository.campusPreferencesFlow.first()
        assertEquals(45, prefs.travelBufferMinutes)
    }

    @Test
    fun updateLastManualRefresh_persistsTimestampCorrectly() = runTest(testDispatcher) {
        val timestamp = 1716200000000L
        repository.updateLastManualRefresh(timestamp)

        val prefs = repository.campusPreferencesFlow.first()
        assertEquals(timestamp, prefs.lastManualRefreshMillis)
    }

    @Test
    fun clearCampusPreferences_resetsToDefaultValues() = runTest(testDispatcher) {
        repository.updateCampusLocation("ITB", -6.89, 107.61)
        repository.updateTravelBuffer(50)
        repository.clearCampusPreferences()

        val prefs = repository.campusPreferencesFlow.first()
        assertEquals("", prefs.campusName)
        assertEquals(0.0, prefs.latitude, 0.001)
        assertEquals(30, prefs.travelBufferMinutes)
        assertFalse(prefs.isConfigured)
    }
}
