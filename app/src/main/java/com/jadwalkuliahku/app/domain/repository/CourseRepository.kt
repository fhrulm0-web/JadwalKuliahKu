package com.jadwalkuliahku.app.domain.repository

import com.jadwalkuliahku.app.domain.model.Course
import kotlinx.coroutines.flow.Flow

interface CourseRepository {
    fun getAllCoursesFlow(): Flow<List<Course>>
    fun getCoursesByDayFlow(dayOfWeek: Int): Flow<List<Course>>
    suspend fun getCourseById(id: Int): Course?
    suspend fun getActiveCourses(): List<Course>
    suspend fun getActiveCoursesByDay(dayOfWeek: Int): List<Course>
    suspend fun insertCourse(course: Course): Long
    suspend fun insertCourses(courses: List<Course>): List<Long>
    suspend fun updateCourse(course: Course)
    suspend fun deleteCourseById(id: Int)
    suspend fun deleteAllCourses(): Int
}
