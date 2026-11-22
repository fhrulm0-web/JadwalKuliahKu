package com.jadwalkuliahku.app.domain.usecase

import com.jadwalkuliahku.app.domain.repository.CourseRepository
import com.jadwalkuliahku.app.service.alarm.CourseAlarmScheduler

class DeleteAllCoursesUseCase(
    private val courseRepository: CourseRepository,
    private val courseAlarmScheduler: CourseAlarmScheduler
) {
    suspend operator fun invoke(): Int {
        val activeCourses = courseRepository.getActiveCourses()
        activeCourses.forEach { course ->
            courseAlarmScheduler.cancelCourseAlarm(course.id)
        }
        return courseRepository.deleteAllCourses()
    }
}
