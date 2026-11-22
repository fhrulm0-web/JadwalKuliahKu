package com.jadwalkuliahku.app.ui.importschedule

import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.model.CourseCandidate
import com.jadwalkuliahku.app.domain.parser.ScheduleDeduplicationEngine
import com.jadwalkuliahku.app.domain.parser.ScheduleOcrParser
import com.jadwalkuliahku.app.domain.parser.ScheduleTextParser
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.service.alarm.CourseAlarmScheduler
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ImportScheduleViewModelTest {

    private val courseRepository: CourseRepository = mockk(relaxed = true)
    private val alarmScheduler: CourseAlarmScheduler = mockk(relaxed = true)
    private val textParser: ScheduleTextParser = mockk()
    private val deduplicationEngine: ScheduleDeduplicationEngine = ScheduleDeduplicationEngine()
    private val ocrParser: ScheduleOcrParser = mockk()

    private val testDispatcher = StandardTestDispatcher()
    private val testDispatchers = object : AppDispatchers {
        override val io: CoroutineDispatcher = testDispatcher
        override val default: CoroutineDispatcher = testDispatcher
        override val main: CoroutineDispatcher = testDispatcher
    }

    private lateinit var viewModel: ImportScheduleViewModel

    @Before
    fun setUp() {
        every { courseRepository.getAllCoursesFlow() } returns flowOf(emptyList())

        viewModel = ImportScheduleViewModel(
            courseRepository = courseRepository,
            alarmScheduler = alarmScheduler,
            textParser = textParser,
            deduplicationEngine = deduplicationEngine,
            ocrParser = ocrParser,
            dispatchers = testDispatchers
        )
    }

    @Test
    fun parseRawText_extractsAndDeduplicatesCandidates() = runTest(testDispatcher) {
        val sampleText = "Senin 08:00 - 10:00 Pemrograman Web Lab 1"
        val candidate = CourseCandidate(
            courseName = "Pemrograman Web",
            room = "Lab 1",
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600
        )

        every { textParser.parse(sampleText) } returns listOf(candidate, candidate) // simulated duplicate

        viewModel.onRawTextChanged(sampleText)
        viewModel.parseRawText()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.candidates.size)
        assertTrue(state.candidates[0].isDuplicateMerged)
        assertEquals(1, state.mergedDuplicatesCount)
    }

    @Test
    fun toggleCandidateSelection_updatesIsSelectedState() = runTest(testDispatcher) {
        val candidate = CourseCandidate(
            tempId = "test-1",
            courseName = "Struktur Data",
            dayOfWeek = 2,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isSelected = true
        )
        every { textParser.parse(any()) } returns listOf(candidate)

        viewModel.onRawTextChanged("dummy")
        viewModel.parseRawText()
        advanceUntilIdle()

        viewModel.toggleCandidateSelection("test-1")
        assertFalse(viewModel.uiState.value.candidates[0].isSelected)

        viewModel.toggleCandidateSelection("test-1")
        assertTrue(viewModel.uiState.value.candidates[0].isSelected)
    }

    @Test
    fun confirmImport_savesSelectedCoursesAndSchedulesAlarms() = runTest(testDispatcher) {
        val candidate1 = CourseCandidate(
            tempId = "c1",
            courseName = "Kalkulus",
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isSelected = true
        )
        val candidate2 = CourseCandidate(
            tempId = "c2",
            courseName = "Fisika",
            dayOfWeek = 2,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isSelected = false // not selected
        )
        every { textParser.parse(any()) } returns listOf(candidate1, candidate2)

        coEvery { courseRepository.insertCourses(any()) } returns listOf(101L)
        coEvery { courseRepository.getActiveCourses() } returns listOf(
            Course(id = 101, courseName = "Kalkulus", dayOfWeek = 1, startTimeMinutes = 480, endTimeMinutes = 600)
        )

        viewModel.onRawTextChanged("dummy")
        viewModel.parseRawText()
        advanceUntilIdle()

        viewModel.confirmImport()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.isImportSuccess)
        assertEquals(1, state.importedCount)
        coVerify(exactly = 1) { courseRepository.insertCourses(match { it.size == 1 && it[0].courseName == "Kalkulus" }) }
        coVerify(exactly = 1) { alarmScheduler.scheduleCourseAlarms(any()) }
    }
}
