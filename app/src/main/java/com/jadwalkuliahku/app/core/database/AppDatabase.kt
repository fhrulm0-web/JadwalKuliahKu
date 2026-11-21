package com.jadwalkuliahku.app.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.jadwalkuliahku.app.data.course.CourseDao
import com.jadwalkuliahku.app.data.course.CourseEntity
import com.jadwalkuliahku.app.data.weather.CurrentWeatherEntity
import com.jadwalkuliahku.app.data.weather.WeatherCacheDao
import com.jadwalkuliahku.app.data.weather.WeatherCacheEntity

@Database(
    entities = [
        CourseEntity::class,
        WeatherCacheEntity::class,
        CurrentWeatherEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun courseDao(): CourseDao
    abstract fun weatherCacheDao(): WeatherCacheDao

    companion object {
        private const val DATABASE_NAME = "jadwalkuliahku.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
