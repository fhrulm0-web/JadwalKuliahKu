package com.jadwalkuliahku.app.ui.util

import java.util.Locale

data class AcademicDurationPreset(
    val sks: Int,
    val durationMinutes: Int,
    val label: String,
    val description: String
)

val AcademicPresets = listOf(
    AcademicDurationPreset(sks = 1, durationMinutes = 50, label = "1 SKS", description = "50 mnt"),
    AcademicDurationPreset(sks = 2, durationMinutes = 100, label = "2 SKS", description = "100 mnt"),
    AcademicDurationPreset(sks = 3, durationMinutes = 150, label = "3 SKS", description = "150 mnt"),
    AcademicDurationPreset(sks = 4, durationMinutes = 200, label = "4 SKS", description = "200 mnt")
)

fun formatMinutesToTime(totalMinutes: Int): String {
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return String.format(Locale.ROOT, "%02d:%02d", hours, minutes)
}

fun formatDurationText(durationMinutes: Int): String {
    if (durationMinutes <= 0) return "0 menit"
    val hours = durationMinutes / 60
    val mins = durationMinutes % 60
    return buildString {
        if (hours > 0) append("$hours jam ")
        if (mins > 0) append("$mins menit")
        if (hours == 0 && mins == 0) append("0 menit")
    }.trim()
}

fun formatShortDuration(durationMinutes: Int): String {
    if (durationMinutes <= 0) return "--"
    val hours = durationMinutes / 60
    val mins = durationMinutes % 60
    return if (hours > 0 && mins > 0) {
        "${hours}j ${mins}m"
    } else if (hours > 0) {
        "${hours} jam"
    } else {
        "$mins mnt"
    }
}

fun getAcademicSksLabel(durationMinutes: Int): String? {
    return AcademicPresets.firstOrNull { it.durationMinutes == durationMinutes }?.label
}
