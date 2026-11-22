package com.jadwalkuliahku.app.domain.model

import java.util.UUID

data class CourseCandidate(
    val tempId: String = UUID.randomUUID().toString(),
    val courseName: String,
    val room: String? = null,
    val dayOfWeek: Int,
    val startTimeMinutes: Int,
    val endTimeMinutes: Int,
    val isOfflineClass: Boolean = true,
    val reminderOffsetMinutes: Int = 45,
    val isSelected: Boolean = true,
    val sourceIndex: Int = 0,
    val isDuplicateMerged: Boolean = false,
    val mergedFromCount: Int = 1,
    val hasDatabaseConflict: Boolean = false,
    val conflictCourseName: String? = null
) {
    fun toCourse(): Course = Course(
        id = 0,
        courseName = courseName,
        room = room,
        dayOfWeek = dayOfWeek,
        startTimeMinutes = startTimeMinutes,
        endTimeMinutes = endTimeMinutes,
        reminderOffsetMinutes = reminderOffsetMinutes,
        isOfflineClass = isOfflineClass,
        isActive = true
    )
}
