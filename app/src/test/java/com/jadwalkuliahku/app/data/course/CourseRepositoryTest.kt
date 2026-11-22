package com.jadwalkuliahku.app.data.course

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.domain.model.Course
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CourseRepositoryTest {

    private val courseDao: CourseDao = mockk(relaxed = true)
    private val testDispatcher = StandardTestDispatcher()

    private val testDispatchers = object : AppDispatchers {
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
        override val main: CoroutineDispatcher = testDispatcher
    }

    private lateinit var repository: CourseRepositoryImpl

    private val sampleEntity = CourseEntity(
        id = 1,
        courseName = "Pemrograman Berorientasi Objek",
        room = "Lab 3",
        dayOfWeek = 1,
        startTimeMinutes = 480,
        endTimeMinutes = 600,
        reminderOffsetMinutes = 45,
        isOfflineClass = true,
        isActive = true
    )

    private val sampleCourse = Course(
        id = 1,
        courseName = "Pemrograman Berorientasi Objek",
        room = "Lab 3",
        dayOfWeek = 1,
        startTimeMinutes = 480,
        endTimeMinutes = 600,
        reminderOffsetMinutes = 45,
        isOfflineClass = true,
        isActive = true
    )

    @Before
    fun setUp() {
        repository = CourseRepositoryImpl(
            courseDao = courseDao,
            dispatchers = testDispatchers
        )
    }

    @Test
    fun getAllCoursesFlow_emitsMappedDomainCourses() = runTest(testDispatcher) {
        every { courseDao.getAllCoursesFlow() } returns flowOf(listOf(sampleEntity))

        val result = repository.getAllCoursesFlow().first()

        assertEquals(1, result.size)
        assertEquals(sampleCourse, result[0])
        coVerify(exactly = 1) { courseDao.getAllCoursesFlow() }
    }

    @Test
    fun getCoursesByDayFlow_emitsFilteredAndMappedDomainCourses() = runTest(testDispatcher) {
        every { courseDao.getCoursesByDayFlow(1) } returns flowOf(listOf(sampleEntity))

        val result = repository.getCoursesByDayFlow(1).first()

        assertEquals(1, result.size)
        assertEquals(sampleCourse, result[0])
        coVerify(exactly = 1) { courseDao.getCoursesByDayFlow(1) }
    }

    @Test
    fun getCourseById_whenFound_returnsMappedCourse() = runTest(testDispatcher) {
        coEvery { courseDao.getCourseById(1) } returns sampleEntity

        val result = repository.getCourseById(1)

        assertNotNull(result)
        assertEquals(sampleCourse, result)
        coVerify(exactly = 1) { courseDao.getCourseById(1) }
    }

    @Test
    fun getCourseById_whenNotFound_returnsNull() = runTest(testDispatcher) {
        coEvery { courseDao.getCourseById(99) } returns null

        val result = repository.getCourseById(99)

        assertNull(result)
        coVerify(exactly = 1) { courseDao.getCourseById(99) }
    }

    @Test
    fun getActiveCourses_returnsMappedActiveCourses() = runTest(testDispatcher) {
        coEvery { courseDao.getActiveCourses() } returns listOf(sampleEntity)

        val result = repository.getActiveCourses()

        assertEquals(1, result.size)
        assertEquals(sampleCourse, result[0])
        coVerify(exactly = 1) { courseDao.getActiveCourses() }
    }

    @Test
    fun getActiveCoursesByDay_returnsMappedActiveCoursesForDay() = runTest(testDispatcher) {
        coEvery { courseDao.getActiveCoursesByDay(1) } returns listOf(sampleEntity)

        val result = repository.getActiveCoursesByDay(1)

        assertEquals(1, result.size)
        assertEquals(sampleCourse, result[0])
        coVerify(exactly = 1) { courseDao.getActiveCoursesByDay(1) }
    }

    @Test
    fun insertCourse_mapsDomainToEntityAndDelegatesToDao() = runTest(testDispatcher) {
        val entitySlot = slot<CourseEntity>()
        coEvery { courseDao.insertCourse(capture(entitySlot)) } returns 42L

        val id = repository.insertCourse(sampleCourse)

        assertEquals(42L, id)
        assertEquals(sampleEntity, entitySlot.captured)
        coVerify(exactly = 1) { courseDao.insertCourse(any()) }
    }

    @Test
    fun updateCourse_mapsDomainToEntityAndDelegatesToDao() = runTest(testDispatcher) {
        val entitySlot = slot<CourseEntity>()
        coEvery { courseDao.updateCourse(capture(entitySlot)) } returns Unit

        repository.updateCourse(sampleCourse)

        assertEquals(sampleEntity, entitySlot.captured)
        coVerify(exactly = 1) { courseDao.updateCourse(any()) }
    }

    @Test
    fun deleteCourseById_delegatesToDao() = runTest(testDispatcher) {
        coEvery { courseDao.deleteCourseById(1) } returns 1

        repository.deleteCourseById(1)

        coVerify(exactly = 1) { courseDao.deleteCourseById(1) }
    }

    @Test
    fun deleteAllCourses_delegatesToDao() = runTest(testDispatcher) {
        coEvery { courseDao.deleteAllCourses() } returns 5

        val result = repository.deleteAllCourses()

        assertEquals(5, result)
        coVerify(exactly = 1) { courseDao.deleteAllCourses() }
    }

    @Test
    fun toDomainAndToEntity_bidirectionalMappingIntegrity() {
        val entity = CourseEntity(
            id = 5,
            courseName = "Kalkulus Lanjut",
            room = null,
            dayOfWeek = 3,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            reminderOffsetMinutes = 30,
            isOfflineClass = false,
            isActive = false
        )

        val domain = entity.toDomain()
        assertEquals(entity.id, domain.id)
        assertEquals(entity.courseName, domain.courseName)
        assertEquals(entity.room, domain.room)
        assertEquals(entity.dayOfWeek, domain.dayOfWeek)
        assertEquals(entity.startTimeMinutes, domain.startTimeMinutes)
        assertEquals(entity.endTimeMinutes, domain.endTimeMinutes)
        assertEquals(entity.reminderOffsetMinutes, domain.reminderOffsetMinutes)
        assertEquals(entity.isOfflineClass, domain.isOfflineClass)
        assertEquals(entity.isActive, domain.isActive)

        val mappedBackEntity = domain.toEntity()
        assertEquals(entity, mappedBackEntity)
    }

    @Test
    fun insertCourses_delegatesToDaoWithMappedEntities() = runTest(testDispatcher) {
        val domainCourses = listOf(
            sampleCourse.copy(id = 0, courseName = "Course 1"),
            sampleCourse.copy(id = 0, courseName = "Course 2")
        )
        coEvery { courseDao.insertCourses(any()) } returns listOf(10L, 11L)

        val resultIds = repository.insertCourses(domainCourses)

        assertEquals(listOf(10L, 11L), resultIds)
        coVerify(exactly = 1) {
            courseDao.insertCourses(match<List<CourseEntity>> {
                it.size == 2 && it[0].courseName == "Course 1" && it[1].courseName == "Course 2"
            })
        }
    }
}
