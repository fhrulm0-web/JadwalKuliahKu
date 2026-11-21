package com.jadwalkuliahku.app.ui.courseform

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
import com.jadwalkuliahku.app.domain.usecase.ScheduleValidationResult
import com.jadwalkuliahku.app.domain.usecase.ValidateScheduleConflictUseCase
import com.jadwalkuliahku.app.service.alarm.CourseAlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CourseFormUiState(
    val courseId: Int = 0,
    val courseName: String = "",
    val room: String = "",
    val dayOfWeek: Int = 1,                 // 1 = Monday, 7 = Sunday
    val startTimeMinutes: Int = 480,        // 08:00
    val endTimeMinutes: Int = 600,          // 10:00
    val reminderOffsetMinutes: Int = 45,    // Default 45 mins
    val isOfflineClass: Boolean = true,     // true = In-person, false = Online
    val isActive: Boolean = true,
    val validationError: String? = null,
    val conflictingCourses: List<Course> = emptyList(),
    val showConflictDialog: Boolean = false,
    val isSaved: Boolean = false,
    val isDeleted: Boolean = false,
    val isLoading: Boolean = false
)

class CourseFormViewModel(
    private val courseRepository: CourseRepository,
    private val validateScheduleConflictUseCase: ValidateScheduleConflictUseCase,
    private val courseAlarmScheduler: CourseAlarmScheduler,
    private val dispatchers: AppDispatchers = DefaultAppDispatchers()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CourseFormUiState())
    val uiState: StateFlow<CourseFormUiState> = _uiState.asStateFlow()

    fun loadCourse(courseId: Int) {
        if (courseId <= 0) return
        viewModelScope.launch(dispatchers.io) {
            _uiState.update { it.copy(isLoading = true) }
            val course = courseRepository.getCourseById(courseId)
            if (course != null) {
                _uiState.update {
                    it.copy(
                        courseId = course.id,
                        courseName = course.courseName,
                        room = course.room ?: "",
                        dayOfWeek = course.dayOfWeek,
                        startTimeMinutes = course.startTimeMinutes,
                        endTimeMinutes = course.endTimeMinutes,
                        reminderOffsetMinutes = course.reminderOffsetMinutes,
                        isOfflineClass = course.isOfflineClass,
                        isActive = course.isActive,
                        isLoading = false
                    )
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
            }
        }
    }

    fun onCourseNameChanged(name: String) {
        _uiState.update { it.copy(courseName = name, validationError = null) }
    }

    fun onRoomChanged(room: String) {
        _uiState.update { it.copy(room = room) }
    }

    fun onDayOfWeekChanged(day: Int) {
        _uiState.update { it.copy(dayOfWeek = day) }
    }

    fun onStartTimeChanged(minutes: Int) {
        _uiState.update { it.copy(startTimeMinutes = minutes, validationError = null) }
    }

    fun onEndTimeChanged(minutes: Int) {
        _uiState.update { it.copy(endTimeMinutes = minutes, validationError = null) }
    }

    fun applyDurationPreset(durationMinutes: Int) {
        val newEndTime = (_uiState.value.startTimeMinutes + durationMinutes).coerceAtMost(1439)
        _uiState.update { it.copy(endTimeMinutes = newEndTime, validationError = null) }
    }

    fun onReminderOffsetChanged(offset: Int) {
        _uiState.update { it.copy(reminderOffsetMinutes = offset) }
    }

    fun onClassTypeChanged(isOffline: Boolean) {
        _uiState.update { it.copy(isOfflineClass = isOffline) }
    }

    fun onIsOfflineClassChanged(isOffline: Boolean) {
        onClassTypeChanged(isOffline)
    }

    fun onActiveChanged(isActive: Boolean) {
        _uiState.update { it.copy(isActive = isActive) }
    }

    fun onSaveClicked() {
        val state = _uiState.value
        val trimmedName = state.courseName.trim()

        if (trimmedName.isEmpty()) {
            _uiState.update { it.copy(validationError = "Nama mata kuliah wajib diisi.") }
            return
        }

        if (state.endTimeMinutes <= state.startTimeMinutes) {
            _uiState.update { it.copy(validationError = "Waktu selesai harus lebih besar dari waktu mulai.") }
            return
        }

        viewModelScope.launch(dispatchers.io) {
            val validation = validateScheduleConflictUseCase(
                dayOfWeek = state.dayOfWeek,
                startTimeMinutes = state.startTimeMinutes,
                endTimeMinutes = state.endTimeMinutes,
                excludeCourseId = if (state.courseId > 0) state.courseId else null
            )

            when (validation) {
                is ScheduleValidationResult.InvalidTimeRange -> {
                    _uiState.update { it.copy(validationError = validation.message) }
                }
                is ScheduleValidationResult.Conflict -> {
                    _uiState.update {
                        it.copy(
                            conflictingCourses = validation.conflictingCourses,
                            showConflictDialog = true,
                            validationError = null
                        )
                    }
                }
                is ScheduleValidationResult.Valid -> {
                    persistAndScheduleCourse()
                }
            }
        }
    }

    fun onConfirmSaveDespiteConflict() {
        _uiState.update { it.copy(showConflictDialog = false) }
        persistAndScheduleCourse()
    }

    fun onDismissConflictDialog() {
        _uiState.update { it.copy(showConflictDialog = false) }
    }

    fun deleteCourse() {
        val courseId = _uiState.value.courseId
        if (courseId > 0) {
            viewModelScope.launch(dispatchers.io) {
                courseAlarmScheduler.cancelAlarm(courseId)
                courseRepository.deleteCourseById(courseId)
                _uiState.update { it.copy(isDeleted = true) }
            }
        }
    }

    private fun persistAndScheduleCourse() {
        val state = _uiState.value
        val courseToSave = Course(
            id = state.courseId,
            courseName = state.courseName.trim(),
            room = state.room.trim().ifEmpty { null },
            dayOfWeek = state.dayOfWeek,
            startTimeMinutes = state.startTimeMinutes,
            endTimeMinutes = state.endTimeMinutes,
            reminderOffsetMinutes = state.reminderOffsetMinutes,
            isOfflineClass = state.isOfflineClass,
            isActive = state.isActive
        )

        viewModelScope.launch(dispatchers.io) {
            val savedCourse = if (courseToSave.id > 0) {
                courseRepository.updateCourse(courseToSave)
                courseToSave
            } else {
                val generatedId = courseRepository.insertCourse(courseToSave).toInt()
                courseToSave.copy(id = generatedId)
            }

            if (savedCourse.isActive) {
                courseAlarmScheduler.scheduleCourseAlarm(savedCourse)
            } else {
                courseAlarmScheduler.cancelAlarm(savedCourse.id)
            }

            _uiState.update { it.copy(isSaved = true) }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY] as JadwalKuliahApp
                val container = app.container
                CourseFormViewModel(
                    courseRepository = container.courseRepository,
                    validateScheduleConflictUseCase = container.validateScheduleConflictUseCase,
                    courseAlarmScheduler = container.courseAlarmScheduler,
                    dispatchers = container.dispatchers
                )
            }
        }
    }
}
