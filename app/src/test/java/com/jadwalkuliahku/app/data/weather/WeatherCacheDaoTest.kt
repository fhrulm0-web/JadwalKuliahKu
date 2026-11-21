package com.jadwalkuliahku.app.data.weather

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jadwalkuliahku.app.core.database.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class WeatherCacheDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var weatherCacheDao: WeatherCacheDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        weatherCacheDao = database.weatherCacheDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        database.close()
    }

    @Test
    fun upsertAllAndGetByTimestamp() = runTest {
        val entries = listOf(
            WeatherCacheEntity(
                timestampIso = "2026-11-20T08:00",
                temperatureC = 24.5,
                precipitationProb = 20,
                precipitationMm = 0.0,
                windSpeedKmh = 10.5,
                weatherCode = 1,
                fetchedAtEpochMillis = 1700000000000L
            ),
            WeatherCacheEntity(
                timestampIso = "2026-11-20T09:00",
                temperatureC = 26.0,
                precipitationProb = 50,
                precipitationMm = 1.5,
                windSpeedKmh = 14.0,
                weatherCode = 51,
                fetchedAtEpochMillis = 1700000000000L
            )
        )

        weatherCacheDao.upsertAll(entries)

        val fetched = weatherCacheDao.getByTimestamp("2026-11-20T08:00")
        assertNotNull(fetched)
        assertEquals(24.5, fetched?.temperatureC ?: 0.0, 0.01)
        assertEquals(20, fetched?.precipitationProb)
        assertEquals(1, fetched?.weatherCode)

        val fetchedSecond = weatherCacheDao.getByTimestamp("2026-11-20T09:00")
        assertNotNull(fetchedSecond)
        assertEquals(26.0, fetchedSecond?.temperatureC ?: 0.0, 0.01)
        assertEquals(50, fetchedSecond?.precipitationProb)
    }

    @Test
    fun getForecastBetween_returnsCorrectRange() = runTest {
        val entries = listOf(
            WeatherCacheEntity("2026-11-20T07:00", 22.0, 10, 0.0, 8.0, 0, 1000L),
            WeatherCacheEntity("2026-11-20T08:00", 23.0, 20, 0.0, 10.0, 1, 1000L),
            WeatherCacheEntity("2026-11-20T09:00", 25.0, 60, 2.0, 15.0, 61, 1000L),
            WeatherCacheEntity("2026-11-20T10:00", 26.0, 70, 3.5, 20.0, 65, 1000L),
            WeatherCacheEntity("2026-11-20T11:00", 27.0, 30, 0.2, 12.0, 2, 1000L)
        )

        weatherCacheDao.upsertAll(entries)

        val range = weatherCacheDao.getForecastBetween("2026-11-20T08:00", "2026-11-20T10:00")
        assertEquals(3, range.size)
        assertEquals("2026-11-20T08:00", range[0].timestampIso)
        assertEquals("2026-11-20T09:00", range[1].timestampIso)
        assertEquals("2026-11-20T10:00", range[2].timestampIso)
    }

    @Test
    fun upsertOverwritesExistingTimestamp() = runTest {
        val initial = listOf(
            WeatherCacheEntity("2026-11-20T08:00", 22.0, 10, 0.0, 8.0, 0, 1000L)
        )
        weatherCacheDao.upsertAll(initial)

        val updated = listOf(
            WeatherCacheEntity("2026-11-20T08:00", 24.0, 75, 4.0, 18.0, 65, 2000L)
        )
        weatherCacheDao.upsertAll(updated)

        val fetched = weatherCacheDao.getByTimestamp("2026-11-20T08:00")
        assertNotNull(fetched)
        assertEquals(24.0, fetched?.temperatureC ?: 0.0, 0.01)
        assertEquals(75, fetched?.precipitationProb)
        assertEquals(2000L, fetched?.fetchedAtEpochMillis)
    }

    @Test
    fun deleteBeforeAndClearAll() = runTest {
        val entries = listOf(
            WeatherCacheEntity("2026-11-20T06:00", 20.0, 0, 0.0, 5.0, 0, 1000L),
            WeatherCacheEntity("2026-11-20T08:00", 22.0, 10, 0.0, 8.0, 0, 1000L),
            WeatherCacheEntity("2026-11-20T10:00", 24.0, 20, 0.0, 10.0, 0, 1000L)
        )
        weatherCacheDao.upsertAll(entries)

        weatherCacheDao.deleteBefore("2026-11-20T08:00")
        val remaining = weatherCacheDao.getAllForecasts()
        assertEquals(2, remaining.size)
        assertEquals("2026-11-20T08:00", remaining[0].timestampIso)
        assertEquals("2026-11-20T10:00", remaining[1].timestampIso)

        weatherCacheDao.clearAll()
        val empty = weatherCacheDao.getAllForecasts()
        assertEquals(0, empty.size)
    }

    @Test
    fun upsertAndGetCurrentWeather() = runTest {
        val current = CurrentWeatherEntity(
            id = 1,
            timestampIso = "2026-11-20T10:00",
            temperatureC = 25.5,
            relativeHumidity = 72,
            apparentTemperatureC = 26.8,
            precipitationMm = 0.5,
            windSpeedKmh = 12.3,
            weatherCode = 61,
            fetchedAtEpochMillis = 1700000000000L
        )

        weatherCacheDao.upsertCurrentWeather(current)

        val fetched = weatherCacheDao.getCurrentWeather()
        assertNotNull(fetched)
        assertEquals("2026-11-20T10:00", fetched?.timestampIso)
        assertEquals(25.5, fetched?.temperatureC ?: 0.0, 0.01)
        assertEquals(72, fetched?.relativeHumidity)
        assertEquals(26.8, fetched?.apparentTemperatureC ?: 0.0, 0.01)
        assertEquals(0.5, fetched?.precipitationMm ?: 0.0, 0.01)
        assertEquals(12.3, fetched?.windSpeedKmh ?: 0.0, 0.01)
        assertEquals(61, fetched?.weatherCode)

        val flowValue = weatherCacheDao.getCurrentWeatherFlow().first()
        assertNotNull(flowValue)
        assertEquals(25.5, flowValue?.temperatureC ?: 0.0, 0.01)

        weatherCacheDao.clearCurrentWeather()
        val afterClear = weatherCacheDao.getCurrentWeather()
        assertNull(afterClear)
    }
}
