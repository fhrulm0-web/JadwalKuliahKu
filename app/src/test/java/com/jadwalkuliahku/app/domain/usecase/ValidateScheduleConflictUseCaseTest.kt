package com.jadwalkuliahku.app.domain.usecase

import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ValidateScheduleConflictUseCaseTest {

    private lateinit var courseRepository: CourseRepository
    private lateinit var useCase: ValidateScheduleConflictUseCase

    @Before
    fun setUp() {
        courseRepository = mockk()
        useCase = ValidateScheduleConflictUseCase(courseRepository)
    }

    @Test
    fun invalidTimeRange_whenEndTimeEqualsStartTime_returnsInvalid() = runTest {
        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 600
        )
        assertTrue(result is ScheduleValidationResult.InvalidTimeRange)
    }

    @Test
    fun invalidTimeRange_whenEndTimeLessThanStartTime_returnsInvalid() = runTest {
        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 540
        )
        assertTrue(result is ScheduleValidationResult.InvalidTimeRange)
    }

    @Test
    fun invalidTimeRange_whenDayOfWeekLessThan1_returnsInvalid() = runTest {
        val result = useCase(
            dayOfWeek = 0,
            startTimeMinutes = 480,
            endTimeMinutes = 600
        )
        assertTrue(result is ScheduleValidationResult.InvalidTimeRange)
    }

    @Test
    fun invalidTimeRange_whenDayOfWeekGreaterThan7_returnsInvalid() = runTest {
        val result = useCase(
            dayOfWeek = 8,
            startTimeMinutes = 480,
            endTimeMinutes = 600
        )
        assertTrue(result is ScheduleValidationResult.InvalidTimeRange)
    }

    @Test
    fun invalidTimeRange_whenStartTimeNegative_returnsInvalid() = runTest {
        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = -1,
            endTimeMinutes = 600
        )
        assertTrue(result is ScheduleValidationResult.InvalidTimeRange)
    }

    @Test
    fun invalidTimeRange_whenStartTimeExceedsMaxDayMinutes_returnsInvalid() = runTest {
        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 1440,
            endTimeMinutes = 1500
        )
        assertTrue(result is ScheduleValidationResult.InvalidTimeRange)
    }

    @Test
    fun invalidTimeRange_whenEndTimeLessThan1_returnsInvalid() = runTest {
        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 0,
            endTimeMinutes = 0
        )
        assertTrue(result is ScheduleValidationResult.InvalidTimeRange)
    }

    @Test
    fun invalidTimeRange_whenEndTimeExceedsMaxDayMinutes_returnsInvalid() = runTest {
        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 1441
        )
        assertTrue(result is ScheduleValidationResult.InvalidTimeRange)
    }

    @Test
    fun valid_whenNoExistingCourses_returnsValid() = runTest {
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns emptyList()

        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600
        )
        assertTrue(result is ScheduleValidationResult.Valid)
    }

    @Test
    fun valid_whenIntervalIsEdgeAdjacentBefore_returnsValid() = runTest {
        // Target: 480..600, Existing: 600..720 (adjacent at 600)
        val existing = Course(
            id = 1,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = true
        )
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns listOf(existing)

        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600
        )
        assertTrue(result is ScheduleValidationResult.Valid)
    }

    @Test
    fun valid_whenIntervalIsEdgeAdjacentAfter_returnsValid() = runTest {
        // Target: 720..840, Existing: 600..720 (adjacent at 720)
        val existing = Course(
            id = 1,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = true
        )
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns listOf(existing)

        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 720,
            endTimeMinutes = 840
        )
        assertTrue(result is ScheduleValidationResult.Valid)
    }

    @Test
    fun conflict_whenPartialOverlapStart_returnsConflict() = runTest {
        // Target: 540..660, Existing: 600..720
        val existing = Course(
            id = 1,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = true
        )
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns listOf(existing)

        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 540,
            endTimeMinutes = 660
        )
        assertTrue(result is ScheduleValidationResult.Conflict)
        val conflict = result as ScheduleValidationResult.Conflict
        assertEquals(1, conflict.conflictingCourses.size)
        assertEquals(1, conflict.conflictingCourses[0].id)
    }

    @Test
    fun conflict_whenPartialOverlapEnd_returnsConflict() = runTest {
        // Target: 660..780, Existing: 600..720
        val existing = Course(
            id = 1,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = true
        )
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns listOf(existing)

        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 660,
            endTimeMinutes = 780
        )
        assertTrue(result is ScheduleValidationResult.Conflict)
        val conflict = result as ScheduleValidationResult.Conflict
        assertEquals(1, conflict.conflictingCourses.size)
    }

    @Test
    fun conflict_whenFullyEnclosingInterval_returnsConflict() = runTest {
        // Target: 500..800, Existing: 600..720
        val existing = Course(
            id = 1,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = true
        )
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns listOf(existing)

        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 500,
            endTimeMinutes = 800
        )
        assertTrue(result is ScheduleValidationResult.Conflict)
    }

    @Test
    fun conflict_whenFullyContainedInterval_returnsConflict() = runTest {
        // Target: 630..690, Existing: 600..720
        val existing = Course(
            id = 1,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = true
        )
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns listOf(existing)

        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 630,
            endTimeMinutes = 690
        )
        assertTrue(result is ScheduleValidationResult.Conflict)
    }

    @Test
    fun conflict_whenExactSameInterval_returnsConflict() = runTest {
        // Target: 600..720, Existing: 600..720
        val existing = Course(
            id = 1,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = true
        )
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns listOf(existing)

        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720
        )
        assertTrue(result is ScheduleValidationResult.Conflict)
    }

    @Test
    fun valid_whenConflictWithSelfOnEdit_returnsValid() = runTest {
        // Target: 600..720, Existing course ID 1: 600..720, excludeCourseId = 1
        val existing = Course(
            id = 1,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = true
        )
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns listOf(existing)

        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            excludeCourseId = 1
        )
        assertTrue(result is ScheduleValidationResult.Valid)
    }

    @Test
    fun valid_whenExistingCourseIsInactive_returnsValid() = runTest {
        // Inactive course should not conflict
        val existing = Course(
            id = 1,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = false
        )
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns listOf(existing)

        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720
        )
        assertTrue(result is ScheduleValidationResult.Valid)
    }

    @Test
    fun conflict_multipleConflicts_returnsAllConflictingCourses() = runTest {
        val course1 = Course(
            id = 1,
            courseName = "Algoritma",
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isActive = true
        )
        val course2 = Course(
            id = 2,
            courseName = "Struktur Data",
            dayOfWeek = 1,
            startTimeMinutes = 660,
            endTimeMinutes = 780,
            isActive = true
        )
        coEvery { courseRepository.getActiveCoursesByDay(1) } returns listOf(course1, course2)

        // Target: 540..720 overlaps both course 1 and course 2
        val result = useCase(
            dayOfWeek = 1,
            startTimeMinutes = 540,
            endTimeMinutes = 720
        )
        assertTrue(result is ScheduleValidationResult.Conflict)
        val conflict = result as ScheduleValidationResult.Conflict
        assertEquals(2, conflict.conflictingCourses.size)
    }
}
