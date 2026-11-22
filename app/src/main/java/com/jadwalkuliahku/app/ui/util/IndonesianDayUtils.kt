package com.jadwalkuliahku.app.ui.util

import java.time.LocalDate

object IndonesianDayUtils {
    val DAYS: List<Pair<Int, String>> = listOf(
        1 to "Senin",
        2 to "Selasa",
        3 to "Rabu",
        4 to "Kamis",
        5 to "Jumat",
        6 to "Sabtu",
        7 to "Minggu"
    )

    private val DAY_NAMES = arrayOf("Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu", "Minggu")
    private val FULL_MONTH_NAMES = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    fun getDayName(dayOfWeek: Int): String {
        return if (dayOfWeek in 1..7) DAY_NAMES[dayOfWeek - 1] else "Hari"
    }

    fun getFullMonthName(month: Int): String {
        return if (month in 1..12) FULL_MONTH_NAMES[month - 1] else ""
    }

    fun formatDateFull(date: LocalDate): String {
        val dayName = getDayName(date.dayOfWeek.value)
        val monthName = getFullMonthName(date.monthValue)
        return "$dayName, ${date.dayOfMonth} $monthName ${date.year}"
    }
}
