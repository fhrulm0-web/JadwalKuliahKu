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
    private val SHORT_MONTH_NAMES = arrayOf("Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des")
    private val FULL_MONTH_NAMES = arrayOf(
        "Januari", "Februari", "Maret", "April", "Mei", "Juni",
        "Juli", "Agustus", "September", "Oktober", "November", "Desember"
    )

    fun getDayName(dayOfWeek: Int): String {
        return if (dayOfWeek in 1..7) DAY_NAMES[dayOfWeek - 1] else "Hari"
    }

    fun getMonthName(month: Int): String {
        return if (month in 1..12) SHORT_MONTH_NAMES[month - 1] else ""
    }

    fun getFullMonthName(month: Int): String {
        return if (month in 1..12) FULL_MONTH_NAMES[month - 1] else ""
    }

    fun formatCurrentDate(dayOfWeek: Int, dayOfMonth: Int, month: Int): String {
        val dayName = getDayName(dayOfWeek)
        val monthName = getMonthName(month)
        return "$dayName, $dayOfMonth $monthName"
    }

    fun formatDateFull(date: LocalDate): String {
        val dayName = getDayName(date.dayOfWeek.value)
        val monthName = getFullMonthName(date.monthValue)
        return "$dayName, ${date.dayOfMonth} $monthName ${date.year}"
    }
}
