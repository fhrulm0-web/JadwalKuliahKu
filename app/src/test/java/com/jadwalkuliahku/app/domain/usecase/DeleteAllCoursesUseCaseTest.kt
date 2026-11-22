package com.jadwalkuliahku.app.domain.usecase

import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.service.alarm.CourseAlarmScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class DeleteAllCoursesUseCaseTest {

    private val courseRepository: CourseRepository = mockk()
    private val courseAlarmScheduler: CourseAlarmScheduler = mockk()
    private lateinit var useCase: DeleteAllCoursesUseCase

    @Before
    fun setUp() {
        useCase = DeleteAllCoursesUseCase(
            courseRepository = courseRepository,
            courseAlarmScheduler = courseAlarmScheduler
        )
    }

    @Test
    fun `invoke with active courses cancels alarms for each active course and deletes all courses`() = runTest {
        val activeCourse1 = Course(
            id = 101,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isActive = true
        )
        val activeCourse2 = Course(
            id = 102,
            courseName = "Struktur Data",
            dayOfWeek = 3,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = true
        )

        coEvery { courseRepository.getActiveCourses() } returns listOf(activeCourse1, activeCourse2)
        every { courseAlarmScheduler.cancelCourseAlarm(any()) } just runs
        coEvery { courseRepository.deleteAllCourses() } returns 5

        val result = useCase()

        assertEquals(5, result)
        coVerify(exactly = 1) { courseAlarmScheduler.cancelCourseAlarm(101) }
        coVerify(exactly = 1) { courseAlarmScheduler.cancelCourseAlarm(102) }
        coVerify(exactly = 1) { courseRepository.deleteAllCourses() }
    }

    @Test
    fun `invoke with no active courses skips alarm cancellation and deletes all courses`() = runTest {
        coEvery { courseRepository.getActiveCourses() } returns emptyList()
        coEvery { courseRepository.deleteAllCourses() } returns 0

        val result = useCase()

        assertEquals(0, result)
        coVerify(exactly = 0) { courseAlarmScheduler.cancelCourseAlarm(any()) }
        coVerify(exactly = 1) { courseRepository.deleteAllCourses() }
    }
}
