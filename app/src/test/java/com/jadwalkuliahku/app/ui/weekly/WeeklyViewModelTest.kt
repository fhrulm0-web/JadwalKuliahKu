package com.jadwalkuliahku.app.ui.weekly

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.usecase.DeleteAllCoursesUseCase
import com.jadwalkuliahku.app.service.alarm.CourseAlarmScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WeeklyViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private val appDispatchers = object : AppDispatchers {
        override val main: CoroutineDispatcher = testDispatcher
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
    }

    private val courseRepository: CourseRepository = mockk(relaxed = true)
    private val courseAlarmScheduler: CourseAlarmScheduler = mockk(relaxed = true)
    private val deleteAllCoursesUseCase: DeleteAllCoursesUseCase = mockk(relaxed = true)

    private lateinit var viewModel: WeeklyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        val mondayCourse = Course(
            id = 1,
            courseName = "Sistem Operasi",
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isActive = true
        )
        val tuesdayCourse = Course(
            id = 2,
            courseName = "Rekayasa Perangkat Lunak",
            dayOfWeek = 2,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isActive = true
        )

        every { courseRepository.getAllCoursesFlow() } returns flowOf(listOf(mondayCourse, tuesdayCourse))
        every { courseRepository.getCoursesByDayFlow(1) } returns flowOf(listOf(mondayCourse))
        every { courseRepository.getCoursesByDayFlow(2) } returns flowOf(listOf(tuesdayCourse))
        every { courseRepository.getCoursesByDayFlow(3) } returns flowOf(emptyList())

        viewModel = WeeklyViewModel(
            courseRepository = courseRepository,
            courseAlarmScheduler = courseAlarmScheduler,
            deleteAllCoursesUseCase = deleteAllCoursesUseCase,
            dispatchers = appDispatchers,
            initialDayOfWeek = 1
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial day loads Monday courses and counts correctly`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.selectedDayOfWeek)
        assertEquals(1, state.courses.size)
        assertEquals("Sistem Operasi", state.courses.first().courseName)
        assertEquals(1, state.coursesCountByDay[1])
        assertEquals(1, state.coursesCountByDay[2])
        assertEquals(2, state.totalCoursesCount)
    }

    @Test
    fun `selectDay switches day and loads corresponding courses`() = runTest(testDispatcher) {
        advanceUntilIdle()

        viewModel.selectDay(2)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2, state.selectedDayOfWeek)
        assertEquals(1, state.courses.size)
        assertEquals("Rekayasa Perangkat Lunak", state.courses.first().courseName)

        viewModel.selectDay(3)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.courses.isEmpty())
    }

    @Test
    fun `toggleCourseActive updates repository and adjusts alarm`() = runTest(testDispatcher) {
        advanceUntilIdle()

        val course = Course(
            id = 10,
            courseName = "Kecerdasan Buatan",
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isActive = true
        )

        // Disable active
        viewModel.toggleCourseActive(course, false)
        advanceUntilIdle()

        coVerify { courseRepository.updateCourse(match { it.id == 10 && !it.isActive }) }
        coVerify { courseAlarmScheduler.cancelCourseAlarm(10) }

        // Enable active
        viewModel.toggleCourseActive(course, true)
        advanceUntilIdle()

        coVerify { courseRepository.updateCourse(match { it.id == 10 && it.isActive }) }
        coVerify { courseAlarmScheduler.scheduleCourseAlarm(match { it.id == 10 && it.isActive }) }
    }

    @Test
    fun `showDeleteAllDialog and dismissDeleteAllDialog toggle state correctly`() = runTest(testDispatcher) {
        assertFalse(viewModel.uiState.value.isDeleteAllDialogVisible)

        viewModel.showDeleteAllDialog()
        assertTrue(viewModel.uiState.value.isDeleteAllDialogVisible)

        viewModel.dismissDeleteAllDialog()
        assertFalse(viewModel.uiState.value.isDeleteAllDialogVisible)
    }

    @Test
    fun `confirmDeleteAllCourses invokes useCase and closes dialog`() = runTest(testDispatcher) {
        coEvery { deleteAllCoursesUseCase.invoke() } returns 2

        viewModel.showDeleteAllDialog()
        assertTrue(viewModel.uiState.value.isDeleteAllDialogVisible)

        viewModel.confirmDeleteAllCourses()
        advanceUntilIdle()

        coVerify(exactly = 1) { deleteAllCoursesUseCase.invoke() }
        assertFalse(viewModel.uiState.value.isDeleteAllDialogVisible)
    }

    @Test
    fun `confirmDeleteAllCourses does nothing when useCase is null`() = runTest(testDispatcher) {
        val vmWithoutUseCase = WeeklyViewModel(
            courseRepository = courseRepository,
            courseAlarmScheduler = courseAlarmScheduler,
            deleteAllCoursesUseCase = null,
            dispatchers = appDispatchers
        )

        vmWithoutUseCase.showDeleteAllDialog()
        vmWithoutUseCase.confirmDeleteAllCourses()
        advanceUntilIdle()

        assertTrue(vmWithoutUseCase.uiState.value.isDeleteAllDialogVisible)
    }
}
