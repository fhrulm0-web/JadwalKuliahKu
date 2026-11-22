package com.jadwalkuliahku.app.data.course

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface CourseDao {
    @Upsert
    suspend fun insertCourse(course: CourseEntity): Long

    @Upsert
    suspend fun insertCourses(courses: List<CourseEntity>): List<Long>

    @Update
    suspend fun updateCourse(course: CourseEntity)

    @Query("DELETE FROM courses WHERE id = :id")
    suspend fun deleteCourseById(id: Int): Int

    @Query("DELETE FROM courses")
    suspend fun deleteAllCourses(): Int

    @Query("SELECT * FROM courses WHERE id = :id")
    suspend fun getCourseById(id: Int): CourseEntity?

    @Query("SELECT * FROM courses ORDER BY dayOfWeek ASC, startTimeMinutes ASC")
    fun getAllCoursesFlow(): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE dayOfWeek = :dayOfWeek ORDER BY startTimeMinutes ASC")
    fun getCoursesByDayFlow(dayOfWeek: Int): Flow<List<CourseEntity>>

    @Query("SELECT * FROM courses WHERE isActive = 1 ORDER BY dayOfWeek ASC, startTimeMinutes ASC")
    suspend fun getActiveCourses(): List<CourseEntity>

    @Query("SELECT * FROM courses WHERE dayOfWeek = :dayOfWeek AND isActive = 1 ORDER BY startTimeMinutes ASC")
    suspend fun getActiveCoursesByDay(dayOfWeek: Int): List<CourseEntity>
}
