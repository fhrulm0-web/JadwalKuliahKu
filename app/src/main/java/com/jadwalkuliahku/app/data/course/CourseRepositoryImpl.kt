package com.jadwalkuliahku.app.data.course

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class CourseRepositoryImpl(
    private val courseDao: CourseDao,
    private val dispatchers: AppDispatchers
) : CourseRepository {

    override fun getAllCoursesFlow(): Flow<List<Course>> =
        courseDao.getAllCoursesFlow()
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatchers.io)

    override fun getCoursesByDayFlow(dayOfWeek: Int): Flow<List<Course>> =
        courseDao.getCoursesByDayFlow(dayOfWeek)
            .map { list -> list.map { it.toDomain() } }
            .flowOn(dispatchers.io)

    override suspend fun getCourseById(id: Int): Course? =
        withContext(dispatchers.io) {
            courseDao.getCourseById(id)?.toDomain()
        }

    override suspend fun getActiveCourses(): List<Course> =
        withContext(dispatchers.io) {
            courseDao.getActiveCourses().map { it.toDomain() }
        }

    override suspend fun getActiveCoursesByDay(dayOfWeek: Int): List<Course> =
        withContext(dispatchers.io) {
            courseDao.getActiveCoursesByDay(dayOfWeek).map { it.toDomain() }
        }

    override suspend fun insertCourse(course: Course): Long =
        withContext(dispatchers.io) {
            courseDao.insertCourse(course.toEntity())
        }

    override suspend fun insertCourses(courses: List<Course>): List<Long> =
        withContext(dispatchers.io) {
            courseDao.insertCourses(courses.map { it.toEntity() })
        }

    override suspend fun updateCourse(course: Course) =
        withContext(dispatchers.io) {
            courseDao.updateCourse(course.toEntity())
        }

    override suspend fun deleteCourseById(id: Int) =
        withContext(dispatchers.io) {
            courseDao.deleteCourseById(id)
            Unit
        }

    override suspend fun deleteAllCourses(): Int =
        withContext(dispatchers.io) {
            courseDao.deleteAllCourses()
        }
}

fun CourseEntity.toDomain(): Course = Course(
    id = id,
    courseName = courseName,
    room = room,
    dayOfWeek = dayOfWeek,
    startTimeMinutes = startTimeMinutes,
    endTimeMinutes = endTimeMinutes,
    reminderOffsetMinutes = reminderOffsetMinutes,
    isOfflineClass = isOfflineClass,
    isActive = isActive
)

fun Course.toEntity(): CourseEntity = CourseEntity(
    id = id,
    courseName = courseName,
    room = room,
    dayOfWeek = dayOfWeek,
    startTimeMinutes = startTimeMinutes,
    endTimeMinutes = endTimeMinutes,
    reminderOffsetMinutes = reminderOffsetMinutes,
    isOfflineClass = isOfflineClass,
    isActive = isActive
)
