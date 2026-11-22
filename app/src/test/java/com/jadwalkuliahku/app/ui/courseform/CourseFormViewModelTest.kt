package com.jadwalkuliahku.app.ui.courseform

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.usecase.ScheduleValidationResult
import com.jadwalkuliahku.app.domain.usecase.ValidateScheduleConflictUseCase
import com.jadwalkuliahku.app.service.alarm.CourseAlarmScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CourseFormViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val appDispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private val courseRepository: CourseRepository = mockk(relaxed = true)
    private val validateScheduleConflictUseCase: ValidateScheduleConflictUseCase = mockk()
    private val courseAlarmScheduler: CourseAlarmScheduler = mockk(relaxed = true)

    private lateinit var viewModel: CourseFormViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = CourseFormViewModel(
            courseRepository = courseRepository,
            validateScheduleConflictUseCase = validateScheduleConflictUseCase,
            courseAlarmScheduler = courseAlarmScheduler,
            dispatchers = appDispatchers
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `blank course name shows validation error`() = runTest(testDispatcher) {
        viewModel.onCourseNameChanged("   ")
        viewModel.onSaveClicked()
        advanceUntilIdle()

        assertEquals("Nama mata kuliah wajib diisi.", viewModel.uiState.value.validationError)
        assertFalse(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `endTime less than or equal to startTime shows validation error`() = runTest(testDispatcher) {
        viewModel.onCourseNameChanged("Algoritma")
        viewModel.onStartTimeChanged(600) // 10:00
        viewModel.onEndTimeChanged(540)   // 09:00
        viewModel.onSaveClicked()
        advanceUntilIdle()

        assertEquals("Waktu selesai harus lebih besar dari waktu mulai.", viewModel.uiState.value.validationError)
        assertFalse(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `conflict detected triggers conflict dialog`() = runTest(testDispatcher) {
        viewModel.onCourseNameChanged("Jaringan Komputer")
        viewModel.onDayOfWeekChanged(1)
        viewModel.onStartTimeChanged(480)
        viewModel.onEndTimeChanged(600)

        val conflictingCourse = Course(
            id = 5,
            courseName = "Sistem Operasi",
            dayOfWeek = 1,
            startTimeMinutes = 540,
            endTimeMinutes = 660
        )
        coEvery {
            validateScheduleConflictUseCase.invoke(
                dayOfWeek = 1,
                startTimeMinutes = 480,
                endTimeMinutes = 600,
                excludeCourseId = null
            )
        } returns ScheduleValidationResult.Conflict(listOf(conflictingCourse))

        viewModel.onSaveClicked()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.showConflictDialog)
        assertEquals(1, viewModel.uiState.value.conflictingCourses.size)
        assertFalse(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `valid course persists to repository and schedules alarm`() = runTest(testDispatcher) {
        viewModel.onCourseNameChanged("Basis Data")
        viewModel.onRoomChanged("Lab 1")
        viewModel.onDayOfWeekChanged(2)
        viewModel.onStartTimeChanged(480)
        viewModel.onEndTimeChanged(600)
        viewModel.onReminderOffsetChanged(45)

        coEvery {
            validateScheduleConflictUseCase.invoke(
                dayOfWeek = 2,
                startTimeMinutes = 480,
                endTimeMinutes = 600,
                excludeCourseId = null
            )
        } returns ScheduleValidationResult.Valid

        coEvery { courseRepository.insertCourse(any()) } returns 42L
        every { courseAlarmScheduler.scheduleCourseAlarm(any()) } returns true

        viewModel.onSaveClicked()
        advanceUntilIdle()

        coVerify {
            courseRepository.insertCourse(
                match {
                    it.courseName == "Basis Data" &&
                        it.room == "Lab 1" &&
                        it.dayOfWeek == 2 &&
                        it.startTimeMinutes == 480 &&
                        it.endTimeMinutes == 600 &&
                        it.reminderOffsetMinutes == 45 &&
                        it.isActive
                }
            )
        }
        coVerify {
            courseAlarmScheduler.scheduleCourseAlarm(
                match { it.id == 42 && it.courseName == "Basis Data" }
            )
        }
        assertTrue(viewModel.uiState.value.isSaved)
    }

    @Test
    fun `applyDurationPreset updates endTimeMinutes accurately based on startTimeMinutes`() = runTest(testDispatcher) {
        viewModel.onStartTimeChanged(480) // 08:00
        viewModel.applyDurationPreset(100) // 2 SKS = 100 minutes

        assertEquals(580, viewModel.uiState.value.endTimeMinutes) // 09:40
    }

    @Test
    fun `applyDurationPreset caps endTimeMinutes at 1439 if overflow occurs`() = runTest(testDispatcher) {
        viewModel.onStartTimeChanged(1380) // 23:00
        viewModel.applyDurationPreset(100) // 100 minutes would be 1480 -> capped at 1439

        assertEquals(1439, viewModel.uiState.value.endTimeMinutes)
    }

    @Test
    fun `time picker callback correctly updates startTimeMinutes and endTimeMinutes`() = runTest(testDispatcher) {
        viewModel.onStartTimeChanged(8 * 60 + 30) // 08:30
        assertEquals(510, viewModel.uiState.value.startTimeMinutes)

        viewModel.onEndTimeChanged(10 * 60 + 15) // 10:15
        assertEquals(615, viewModel.uiState.value.endTimeMinutes)
    }

    @Test
    fun `time picker callback handles midnight 00_00 and end of day 23_59 correctly`() = runTest(testDispatcher) {
        viewModel.onStartTimeChanged(0 * 60 + 0) // 00:00
        assertEquals(0, viewModel.uiState.value.startTimeMinutes)

        viewModel.onEndTimeChanged(23 * 60 + 59) // 23:59
        assertEquals(1439, viewModel.uiState.value.endTimeMinutes)
    }
}
