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

    @Test
    fun parse_portalCardFeedFormat_extractsAllCoursesUnderMultipleDays() {
        val rawText = """
            Senin, 16 November 2026

            Proyek Multimedia 1 (5A)

            07:30 - 10:00 WITA


            Anton Topadang, S.Kom., M.Cs


            LAB REKAYASA KOMPUTER


            2 SKS


            Pertemuan ke 15

            check_circle
            Hadir (14 / 17)


            Augmented Reality (5A)

            11:10 - 12:00 WITA


            Subhan Hartanto, M.KOM


            LAB GRAFIKA


            1 SKS


            Pertemuan ke 15

            check_circle
            Kehadiran Belum Tercatat


            Praktek Augmented Reality (5A)

            12:40 - 15:10 WITA


            Subhan Hartanto, M.KOM


            LAB GRAFIKA


            2 SKS


            Pertemuan ke 15

            check_circle
            Kehadiran Belum Tercatat


            Selasa, 17 November 2026

            Pemrograman Perangkat Bergerak Multimedia (5A)

            07:30 - 08:20 WITA


            Tommy Bustomi, S.Kom., M.Kom


            LAB MULTIMEDIA


            1 SKS


            Pertemuan ke 15

            check_circle
            Hadir (13 / 17)


            Praktek Pemrograman Perangkat Bergerak Multimedia (5A)

            08:20 - 11:10 WITA


            Tommy Bustomi, S.Kom., M.Kom


            LAB MULTIMEDIA


            2 SKS


            Pertemuan ke 15

            check_circle
            Kehadiran Belum Tercatat


            Pengujian Aplikasi Multimedia (5A)

            13:30 - 14:20 WITA


            Muchamad Zainul Rohman, S.ST,. M.T


            LAB KOMPUTER 1


            1 SKS


            Pertemuan ke 15

            check_circle
            Hadir (12 / 17)


            Praktek Pengujian Aplikasi Multimedia (5A)

            14:20 - 17:10 WITA


            Muchamad Zainul Rohman, S.ST,. M.T


            LAB KOMPUTER 1


            2 SKS


            Pertemuan ke 15

            check_circle
            Hadir (11 / 17)


            Rabu, 18 November 2026

            Teknologi Blockchain (5A)

            07:30 - 08:20 WITA


            Muhammad Farman Andrijasa, S.Kom., M.Kom


            LAB CPS


            1 SKS


            Pertemuan ke 16

            check_circle
            Hadir (15 / 17)


            Praktek Teknologi Blockchain (5A)

            08:20 - 11:10 WITA


            Muhammad Farman Andrijasa, S.Kom., M.Kom


            LAB CPS


            2 SKS


            Pertemuan ke 16

            check_circle
            Kehadiran Belum Tercatat


            Kamis, 19 November 2026

            Pemrograman Simulator (5A)

            07:30 - 08:20 WITA


            Bambang Cahyono, S.Pd., M.T


            KELAS LT.2


            1 SKS


            Pertemuan ke 16

            check_circle
            Hadir (16 / 17)


            Praktek Pemrograman Simulator (5A)

            08:20 - 11:10 WITA


            Bambang Cahyono, S.Pd., M.T


            KELAS LT.2


            2 SKS


            Pertemuan ke 16

            check_circle
            Hadir (16 / 17)


            Kecerdasan Buatan (5A)

            11:10 - 12:00 WITA


            Muhammad Farman Andrijasa, S.Kom., M.Kom


            LAB REKAYASA KOMPUTER


            1 SKS


            Pertemuan ke 16

            check_circle
            Kehadiran Belum Tercatat


            Praktek Kecerdasan Buatan (5A)

            12:40 - 15:10 WITA


            Muhammad Farman Andrijasa, S.Kom., M.Kom


            LAB REKAYASA KOMPUTER


            2 SKS


            Pertemuan ke 16

            check_circle
            Kehadiran Belum Tercatat
        """.trimIndent()

        val results = parser.parse(rawText)

        // There are 13 classes total across Monday-Thursday:
        // Monday: 3, Tuesday: 4, Wednesday: 2, Thursday: 4
        assertEquals(13, results.size)

        // Verify Monday items
        val m1 = results[0]
        assertEquals("Proyek Multimedia 1", m1.courseName)
        assertEquals(1, m1.dayOfWeek)
        assertEquals(7 * 60 + 30, m1.startTimeMinutes)
        assertEquals(10 * 60, m1.endTimeMinutes)
        assertEquals("LAB REKAYASA KOMPUTER", m1.room)

        val m2 = results[1]
        assertEquals("Augmented Reality", m2.courseName)
        assertEquals(1, m2.dayOfWeek)
        assertEquals(11 * 60 + 10, m2.startTimeMinutes)
        assertEquals(12 * 60, m2.endTimeMinutes)
        assertEquals("LAB GRAFIKA", m2.room)

        val m3 = results[2]
        assertEquals("Praktek Augmented Reality", m3.courseName)
        assertEquals(1, m3.dayOfWeek)
        assertEquals(12 * 60 + 40, m3.startTimeMinutes)
        assertEquals(15 * 60 + 10, m3.endTimeMinutes)
        assertEquals("LAB GRAFIKA", m3.room)

        // Verify Tuesday item
        val t1 = results[3]
        assertEquals("Pemrograman Perangkat Bergerak Multimedia", t1.courseName)
        assertEquals(2, t1.dayOfWeek)
        assertEquals(7 * 60 + 30, t1.startTimeMinutes)
        assertEquals(8 * 60 + 20, t1.endTimeMinutes)
        assertEquals("LAB MULTIMEDIA", t1.room)

        // Verify Thursday item with KELAS LT.2 room
        val th1 = results[9]
        assertEquals("Pemrograman Simulator", th1.courseName)
        assertEquals(4, th1.dayOfWeek)
        assertEquals(7 * 60 + 30, th1.startTimeMinutes)
        assertEquals(8 * 60 + 20, th1.endTimeMinutes)
        assertEquals("KELAS LT.2", th1.room)
    }

    @Test
    fun parse_portalKrsTableFormat_extractsAllCoursesWithAtRoomNotation() {
        val rawText = """
            No	Kode	Mata Kuliah	Nama Kelas	SKS	Jadwal	Dosen Pengajar	Keterangan
            1	PTIM030	Pemrograman Simulator	5A	1	Kamis, 07:30 s.d 08:20 @ TI11	Bambang Cahyono, S.Pd., M.T	
            2	PTIM030P	Praktek Pemrograman Simulator	5A	2	Kamis, 08:20 s.d 11:10 @ TI11	Bambang Cahyono, S.Pd., M.T	
            3	PTIM031	Proyek Multimedia 1	5A	2	Senin, 07:30 s.d 10:00 @ TI18	Anton Topadang, S.Kom., M.Cs	
            4	PTIM032	Kecerdasan Buatan	5A	1	Kamis, 11:10 s.d 12:00 @ TI18	Muhammad Farman Andrijasa, S.Kom., M.Kom	
            5	PTIM032P	Praktek Kecerdasan Buatan	5A	2	Kamis, 12:40 s.d 15:10 @ TI18	Muhammad Farman Andrijasa, S.Kom., M.Kom	
            6	PTIM033	Pemrograman Perangkat Bergerak Multimedia	5A	1	Selasa, 07:30 s.d 08:20 @ TI13	Tommy Bustomi, S.Kom., M.Kom	
            7	PTIM033P	Praktek Pemrograman Perangkat Bergerak Multimedia	5A	2	Selasa, 08:20 s.d 11:10 @ TI13	Tommy Bustomi, S.Kom., M.Kom	
            8	PTIM034	Augmented Reality	5A	1	Senin, 11:10 s.d 12:00 @ TI14	Subhan Hartanto, M.KOM	
            9	PTIM034P	Praktek Augmented Reality	5A	2	Senin, 12:40 s.d 15:10 @ TI14	Subhan Hartanto, M.KOM	
            10	PTIM035	Teknologi Blockchain	5A	1	Rabu, 07:30 s.d 08:20 @ TI12	Muhammad Farman Andrijasa, S.Kom., M.Kom	
            11	PTIM035P	Praktek Teknologi Blockchain	5A	2	Rabu, 08:20 s.d 11:10 @ TI12	Muhammad Farman Andrijasa, S.Kom., M.Kom	
            12	PTIM036	Pengujian Aplikasi Multimedia	5A	1	Selasa, 13:30 s.d 14:20 @ TI6	Muchamad Zainul Rohman, S.ST,. M.T	
            13	PTIM036P	Praktek Pengujian Aplikasi Multimedia	5A	2	Selasa, 14:20 s.d 17:10 @ TI6	Muchamad Zainul Rohman, S.ST,. M.T	
            Total SKS	20	 
            Batas SKS	24	
        """.trimIndent()

        val results = parser.parse(rawText)

        assertEquals(13, results.size)

        val c1 = results[0]
        assertEquals("Pemrograman Simulator", c1.courseName)
        assertEquals(4, c1.dayOfWeek)
        assertEquals(7 * 60 + 30, c1.startTimeMinutes)
        assertEquals(8 * 60 + 20, c1.endTimeMinutes)
        assertEquals("TI11", c1.room)

        val c3 = results[2]
        assertEquals("Proyek Multimedia 1", c3.courseName)
        assertEquals(1, c3.dayOfWeek)
        assertEquals(7 * 60 + 30, c3.startTimeMinutes)
        assertEquals(10 * 60, c3.endTimeMinutes)
        assertEquals("TI18", c3.room)
    }
}
