package com.jadwalkuliahku.app.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ScheduleTextParserTest {

    private lateinit var parser: ScheduleTextParser

    @Before
    fun setUp() {
        parser = ScheduleTextParser()
    }

    @Test
    fun parse_tabSeparatedTable_extractsCoursesCorrectly() {
        val rawText = """
            No	Kode	Mata Kuliah	SKS	Hari	Jam	Ruangan
            1	IF210	Pemrograman Web	3	Senin	08.00 - 10.30	Lab Komputer 2
            2	IF215	Basis Data Lanjut	3	Selasa	13:00 - 15:30	R. 304
        """.trimIndent()

        val results = parser.parse(rawText)

        assertEquals(2, results.size)

        val c1 = results[0]
        assertEquals("Pemrograman Web", c1.courseName)
        assertEquals(1, c1.dayOfWeek)
        assertEquals(8 * 60, c1.startTimeMinutes)
        assertEquals(10 * 60 + 30, c1.endTimeMinutes)
        assertEquals("Lab Komputer 2", c1.room)
        assertTrue(c1.isOfflineClass)

        val c2 = results[1]
        assertEquals("Basis Data Lanjut", c2.courseName)
        assertEquals(2, c2.dayOfWeek)
        assertEquals(13 * 60, c2.startTimeMinutes)
        assertEquals(15 * 60 + 30, c2.endTimeMinutes)
        assertEquals("R. 304", c2.room)
    }

    @Test
    fun parse_multiLineCardLayout_extractsCourses() {
        val rawText = """
            Senin
            07:30 - 10:00
            Algoritma & Struktur Data
            Gedung A 201

            Rabu
            10.15 - 12.45
            Kecerdasan Buatan
            Lab AI
        """.trimIndent()

        val results = parser.parse(rawText)

        assertEquals(2, results.size)
        assertEquals("Algoritma & Struktur Data", results[0].courseName)
        assertEquals(1, results[0].dayOfWeek)
        assertEquals(7 * 60 + 30, results[0].startTimeMinutes)
        assertEquals(10 * 60, results[0].endTimeMinutes)

        assertEquals("Kecerdasan Buatan", results[1].courseName)
        assertEquals(3, results[1].dayOfWeek)
        assertEquals(10 * 60 + 15, results[1].startTimeMinutes)
        assertEquals(12 * 60 + 45, results[1].endTimeMinutes)
    }

    @Test
    fun parse_onlineClass_detectsOfflineFlagAsFalse() {
        val rawText = "Kamis 09:00 - 11:30 Etika Profesi Kuliah Daring via Zoom"

        val results = parser.parse(rawText)

        assertEquals(1, results.size)
        assertEquals("Etika Profesi", results[0].courseName)
        assertEquals(4, results[0].dayOfWeek)
        assertFalse(results[0].isOfflineClass)
    }

    @Test
    fun parse_abbreviatedDayAndSdTime_extractsCorrectly() {
        val rawText = "Jum, 13.30 s/d 15.10 | Grafika Komputer | Ruang 402"

        val results = parser.parse(rawText)

        assertEquals(1, results.size)
        assertEquals("Grafika Komputer", results[0].courseName)
        assertEquals(5, results[0].dayOfWeek)
        assertEquals(13 * 60 + 30, results[0].startTimeMinutes)
        assertEquals(15 * 60 + 10, results[0].endTimeMinutes)
        assertEquals("Ruang 402", results[0].room)
    }

    @Test
    fun parse_emptyOrGarbageText_returnsEmptyList() {
        assertTrue(parser.parse("").isEmpty())
        assertTrue(parser.parse("   \n\t  ").isEmpty())
        assertTrue(parser.parse("Selamat datang di sistem informasi akademik").isEmpty())
    }
}
