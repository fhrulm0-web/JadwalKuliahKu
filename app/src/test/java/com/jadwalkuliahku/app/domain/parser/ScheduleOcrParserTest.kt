package com.jadwalkuliahku.app.domain.parser

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ScheduleOcrParserTest {

    private lateinit var ocrParser: ScheduleOcrParser
    private lateinit var textParser: ScheduleTextParser

    @Before
    fun setUp() {
        textParser = ScheduleTextParser()
        ocrParser = ScheduleOcrParser(textParser)
    }

    @Test
    fun clusterTextLinesToTable_groupsHorizontallyAlignedLinesCorrectly() {
        val ocrLines = listOf(
            OcrLineItem(text = "08:00 - 10:00", top = 105, left = 120),
            OcrLineItem(text = "Senin", top = 100, left = 10),
            OcrLineItem(text = "Lab Komputer 1", top = 102, left = 500),
            OcrLineItem(text = "Pemrograman Web", top = 98, left = 260),

            OcrLineItem(text = "R. 302", top = 205, left = 500),
            OcrLineItem(text = "Selasa", top = 200, left = 10),
            OcrLineItem(text = "13:00 - 15:30", top = 202, left = 120),
            OcrLineItem(text = "Basis Data", top = 198, left = 260)
        )

        val tableText = ocrParser.clusterTextLinesToTable(ocrLines)
        val candidates = ocrParser.parseFromClusteredLines(ocrLines, sourceIndex = 0)

        assertEquals(2, candidates.size)

        val c1 = candidates[0]
        assertEquals("Pemrograman Web", c1.courseName)
        assertEquals(1, c1.dayOfWeek)
        assertEquals(480, c1.startTimeMinutes)
        assertEquals(600, c1.endTimeMinutes)
        assertEquals("Lab Komputer 1", c1.room)
        assertEquals(0, c1.sourceIndex)

        val c2 = candidates[1]
        assertEquals("Basis Data", c2.courseName)
        assertEquals(2, c2.dayOfWeek)
        assertEquals(13 * 60, c2.startTimeMinutes)
        assertEquals(15 * 60 + 30, c2.endTimeMinutes)
        assertEquals("R. 302", c2.room)
    }

    @Test
    fun parseFromRawOcrText_extractsCoursesViaFallback() {
        val rawText = """
            Jadwal Kuliah Semester Ganjil
            Rabu 09.00 - 11.30 Rekayasa Perangkat Lunak Ruang Teori 4
        """.trimIndent()

        val candidates = ocrParser.parseFromRawText(rawText, sourceIndex = 1)

        assertEquals(1, candidates.size)
        assertEquals("Rekayasa Perangkat Lunak", candidates[0].courseName)
        assertEquals(3, candidates[0].dayOfWeek)
        assertEquals(1, candidates[0].sourceIndex)
    }

    @Test
    fun parseEmptyOcr_returnsEmptyList() {
        assertTrue(ocrParser.parseFromClusteredLines(emptyList()).isEmpty())
        assertTrue(ocrParser.parseFromRawText("").isEmpty())
    }

    @Test
    fun clusterTextLinesToTable_dynamicThreshold_handlesHighDpiDrift() {
        // High-DPI screenshot with 60px line height and 32px vertical drift across wide columns
        val ocrLines = listOf(
            OcrLineItem(text = "Senin", top = 100, left = 20, height = 60),
            OcrLineItem(text = "08:00 - 10:00", top = 130, left = 180, height = 60), // drift = 30px
            OcrLineItem(text = "Proyek Multimedia", top = 110, left = 450, height = 60),
            OcrLineItem(text = "LAB KOMPUTER 1", top = 132, left = 850, height = 60), // drift = 32px

            OcrLineItem(text = "Selasa", top = 300, left = 20, height = 60),
            OcrLineItem(text = "13:00 - 15:30", top = 328, left = 180, height = 60),
            OcrLineItem(text = "Basis Data", top = 305, left = 450, height = 60),
            OcrLineItem(text = "KELAS LT.2", top = 330, left = 850, height = 60)
        )

        val tableText = ocrParser.clusterTextLinesToTable(ocrLines)
        val candidates = ocrParser.parseFromClusteredLines(ocrLines, sourceIndex = 0)

        assertEquals(2, candidates.size)
        assertEquals("Proyek Multimedia", candidates[0].courseName)
        assertEquals("LAB KOMPUTER 1", candidates[0].room)
        assertEquals(1, candidates[0].dayOfWeek)

        assertEquals("Basis Data", candidates[1].courseName)
        assertEquals("KELAS LT.2", candidates[1].room)
        assertEquals(2, candidates[1].dayOfWeek)
    }
}
