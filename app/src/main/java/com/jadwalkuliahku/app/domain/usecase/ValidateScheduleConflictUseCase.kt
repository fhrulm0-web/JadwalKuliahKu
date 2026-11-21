package com.jadwalkuliahku.app.domain.usecase

import com.jadwalkuliahku.app.domain.model.Course
import com.jadwalkuliahku.app.domain.repository.CourseRepository

sealed interface ScheduleValidationResult {
    data object Valid : ScheduleValidationResult
    data class InvalidTimeRange(val message: String) : ScheduleValidationResult
    data class Conflict(val conflictingCourses: List<Course>) : ScheduleValidationResult
}

class ValidateScheduleConflictUseCase(
    private val courseRepository: CourseRepository
) {
    suspend operator fun invoke(
        dayOfWeek: Int,
        startTimeMinutes: Int,
        endTimeMinutes: Int,
        excludeCourseId: Int? = null
    ): ScheduleValidationResult {
        if (dayOfWeek !in 1..7) {
            return ScheduleValidationResult.InvalidTimeRange(
                "Hari kuliah harus antara 1 (Senin) sampai 7 (Minggu)."
            )
        }
        if (startTimeMinutes !in 0..1439) {
            return ScheduleValidationResult.InvalidTimeRange(
                "Waktu mulai harus dalam rentang 00:00 sampai 23:59."
            )
        }
        if (endTimeMinutes !in 1..1440) {
            return ScheduleValidationResult.InvalidTimeRange(
                "Waktu selesai harus dalam rentang 00:01 sampai 24:00."
            )
        }
        if (endTimeMinutes <= startTimeMinutes) {
            return ScheduleValidationResult.InvalidTimeRange(
                "Waktu selesai harus lebih besar dari waktu mulai."
            )
        }

        val existingCourses = courseRepository.getActiveCoursesByDay(dayOfWeek)
        val conflicting = existingCourses.filter { course ->
            course.isActive &&
                (excludeCourseId == null || course.id != excludeCourseId) &&
                startTimeMinutes < course.endTimeMinutes &&
                endTimeMinutes > course.startTimeMinutes
        }

        return if (conflicting.isNotEmpty()) {
            ScheduleValidationResult.Conflict(conflicting)
        } else {
            ScheduleValidationResult.Valid
        }
    }
}
