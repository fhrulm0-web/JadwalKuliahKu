package com.jadwalkuliahku.app.domain.model

import kotlinx.serialization.Serializable

@Serializable
data class CourseExportPayload(
    val version: Int = 1,
    val campusName: String? = null,
    val exportedAtEpochMillis: Long = System.currentTimeMillis(),
    val courses: List<ExportedCourseItem>
)

@Serializable
data class ExportedCourseItem(
    val courseName: String,
    val room: String? = null,
    val dayOfWeek: Int,
    val startTimeMinutes: Int,
    val endTimeMinutes: Int,
    val reminderOffsetMinutes: Int = 45,
    val isOfflineClass: Boolean = true,
    val isActive: Boolean = true
) {
    fun toDomain(): Course = Course(
        id = 0,
        courseName = courseName,
        room = room,
        dayOfWeek = dayOfWeek,
        startTimeMinutes = startTimeMinutes,
        endTimeMinutes = endTimeMinutes,
        reminderOffsetMinutes = reminderOffsetMinutes,
        isOfflineClass = isOfflineClass,
        isActive = isActive
    )
}

fun Course.toExportItem(): ExportedCourseItem = ExportedCourseItem(
    courseName = courseName,
    room = room,
    dayOfWeek = dayOfWeek,
    startTimeMinutes = startTimeMinutes,
    endTimeMinutes = endTimeMinutes,
    reminderOffsetMinutes = reminderOffsetMinutes,
    isOfflineClass = isOfflineClass,
    isActive = isActive
)
