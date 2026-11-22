package com.jadwalkuliahku.app.ui.weekly

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jadwalkuliahku.app.JadwalKuliahApp
import com.jadwalkuliahku.app.core.common.AppDispatchers
import com.jadwalkuliahku.app.core.common.DefaultAppDispatchers
import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.domain.usecase.DeleteAllCoursesUseCase
import com.jadwalkuliahku.app.service.alarm.CourseAlarmScheduler
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

data class WeeklyUiState(
    val selectedDayOfWeek: Int = 1, // 1 = Monday ... 7 = Sunday
    val courses: List<Course> = emptyList(),
    val coursesCountByDay: Map<Int, Int> = emptyMap(),
    val totalCoursesCount: Int = 0,
    val isDeleteAllDialogVisible: Boolean = false
)

@OptIn(ExperimentalCoroutinesApi::class)
class WeeklyViewModel(
    private val courseRepository: CourseRepository,
    private val courseAlarmScheduler: CourseAlarmScheduler,
    private val deleteAllCoursesUseCase: DeleteAllCoursesUseCase? = null,
    private val dispatchers: AppDispatchers = DefaultAppDispatchers(),
    initialDayOfWeek: Int = LocalDate.now().dayOfWeek.value
) : ViewModel() {

    constructor(
        courseRepository: CourseRepository,
        courseAlarmScheduler: CourseAlarmScheduler,
        dispatchers: AppDispatchers = DefaultAppDispatchers(),
        initialDayOfWeek: Int = LocalDate.now().dayOfWeek.value
    ) : this(
        courseRepository = courseRepository,
        courseAlarmScheduler = courseAlarmScheduler,
        deleteAllCoursesUseCase = null,
        dispatchers = dispatchers,
        initialDayOfWeek = initialDayOfWeek
    )

    private val _selectedDay = MutableStateFlow(initialDayOfWeek)
    private val _uiState = MutableStateFlow(WeeklyUiState(selectedDayOfWeek = initialDayOfWeek))
    val uiState: StateFlow<WeeklyUiState> = _uiState.asStateFlow()

    init {
        observeAllCoursesCount()
        observeCoursesForSelectedDay()
    }

    private fun observeAllCoursesCount() {
        viewModelScope.launch(dispatchers.default) {
            courseRepository.getAllCoursesFlow().collect { allCourses ->
                val counts = allCourses.groupBy { it.dayOfWeek }.mapValues { it.value.size }
                _uiState.update {
                    it.copy(
                        coursesCountByDay = counts,
                        totalCoursesCount = allCourses.size
                    )
                }
            }
        }
    }

    private fun observeCoursesForSelectedDay() {
        viewModelScope.launch(dispatchers.default) {
            _selectedDay.flatMapLatest { day ->
                _uiState.update { it.copy(selectedDayOfWeek = day) }
                courseRepository.getCoursesByDayFlow(day)
            }.collect { dayCourses ->
                val sorted = dayCourses.sortedBy { it.startTimeMinutes }
                _uiState.update { it.copy(courses = sorted) }
            }
        }
    }

    fun selectDay(dayOfWeek: Int) {
        if (dayOfWeek in 1..7) {
            _selectedDay.value = dayOfWeek
        }
    }

    fun toggleCourseActive(course: Course, isActive: Boolean) {
        viewModelScope.launch(dispatchers.io) {
            val updatedCourse = course.copy(isActive = isActive)
            courseRepository.updateCourse(updatedCourse)

            if (isActive) {
                courseAlarmScheduler.scheduleCourseAlarm(updatedCourse)
            } else {
                courseAlarmScheduler.cancelCourseAlarm(updatedCourse.id)
            }
        }
    }

    fun showDeleteAllDialog() {
        _uiState.update { it.copy(isDeleteAllDialogVisible = true) }
    }

    fun dismissDeleteAllDialog() {
        _uiState.update { it.copy(isDeleteAllDialogVisible = false) }
    }

    fun confirmDeleteAllCourses() {
        val useCase = deleteAllCoursesUseCase ?: return
        viewModelScope.launch(dispatchers.io) {
            useCase()
            _uiState.update { it.copy(isDeleteAllDialogVisible = false) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as JadwalKuliahApp
                val container = app.container
                WeeklyViewModel(
                    courseRepository = container.courseRepository,
                    courseAlarmScheduler = container.courseAlarmScheduler,
                    deleteAllCoursesUseCase = container.deleteAllCoursesUseCase,
                    dispatchers = container.dispatchers
                )
            }
        }
    }
}
