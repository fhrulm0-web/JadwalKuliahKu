package com.jadwalkuliahku.app.data.course

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "courses",
    indices = [
        Index(value = ["dayOfWeek", "startTimeMinutes"]),
        Index(value = ["isActive", "dayOfWeek", "startTimeMinutes"])
    ]
)
data class CourseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val courseName: String,
    val room: String? = null,
    val dayOfWeek: Int,                  // 1 = Monday, 7 = Sunday
    val startTimeMinutes: Int,          // Minutes from 00:00 (e.g. 08:30 -> 510)
    val endTimeMinutes: Int,            // Minutes from 00:00 (e.g. 10:10 -> 610)
    val reminderOffsetMinutes: Int = 45,// Default 45 minutes
    val isOfflineClass: Boolean,        // true = In-person, false = Online
    val isActive: Boolean = true        // Reminder enabled/disabled
)
