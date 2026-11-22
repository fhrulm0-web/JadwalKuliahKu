package com.jadwalkuliahku.app.domain.parser

import com.jadwalkuliahku.app.domain.model.CourseCandidate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ScheduleDeduplicationEngineTest {

    private lateinit var engine: ScheduleDeduplicationEngine

    @Before
    fun setUp() {
        engine = ScheduleDeduplicationEngine()
    }

    @Test
    fun exactDuplicateFromTwoScreenshots_mergesIntoSingleCourse() {
        val c1 = CourseCandidate(
            courseName = "Pemrograman Web",
            room = "Lab 1",
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            sourceIndex = 0
        )
        val c2 = CourseCandidate(
            courseName = "Pemrograman Web",
            room = "Lab 1",
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            sourceIndex = 1
        )

        val results = engine.deduplicateAndMerge(listOf(c1, c2))

        assertEquals(1, results.size)
        val merged = results[0]
        assertEquals("Pemrograman Web", merged.courseName)
        assertEquals("Lab 1", merged.room)
        assertTrue(merged.isDuplicateMerged)
        assertEquals(2, merged.mergedFromCount)
    }

    @Test
    fun overlappingScreenshot_enrichMissingAttributes() {
        val c1 = CourseCandidate(
            courseName = "Basis Data Lanjut",
            room = null, // cropped in screenshot 1
            dayOfWeek = 2,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            sourceIndex = 0
        )
        val c2 = CourseCandidate(
            courseName = "Basis Data",
            room = "Ruang 304", // captured in screenshot 2
            dayOfWeek = 2,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            sourceIndex = 1
        )

        val results = engine.deduplicateAndMerge(listOf(c1, c2))

        assertEquals(1, results.size)
        val merged = results[0]
        assertEquals("Basis Data Lanjut", merged.courseName) // prefers longer/more complete
        assertEquals("Ruang 304", merged.room) // fills missing room
        assertTrue(merged.isDuplicateMerged)
    }

    @Test
    fun minorTimeDifferenceWithinTolerance_merges() {
        val c1 = CourseCandidate(
            courseName = "Algoritma Pemrograman",
            room = "Ruang 101",
            dayOfWeek = 3,
            startTimeMinutes = 480, // 08:00
            endTimeMinutes = 600,
            sourceIndex = 0
        )
        val c2 = CourseCandidate(
            courseName = "Algoritma Pemrograman",
            room = "Ruang 101",
            dayOfWeek = 3,
            startTimeMinutes = 485, // 08:05 (diff 5 mins <= 15)
            endTimeMinutes = 600,
            sourceIndex = 1
        )

        val results = engine.deduplicateAndMerge(listOf(c1, c2))

        assertEquals(1, results.size)
        assertTrue(results[0].isDuplicateMerged)
    }

    @Test
    fun differentTimeOrDay_doesNotMerge() {
        val c1 = CourseCandidate(
            courseName = "Jaringan Komputer",
            room = "Lab Jaringan",
            dayOfWeek = 4,
            startTimeMinutes = 480,
            endTimeMinutes = 600
        )
        val c2 = CourseCandidate(
            courseName = "Jaringan Komputer",
            room = "Lab Jaringan",
            dayOfWeek = 4,
            startTimeMinutes = 630, // distinct afternoon class
            endTimeMinutes = 750
        )

        val results = engine.deduplicateAndMerge(listOf(c1, c2))

        assertEquals(2, results.size)
        assertFalse(results[0].isDuplicateMerged)
        assertFalse(results[1].isDuplicateMerged)
    }

    @Test
    fun fuzzyTitleSimilarity_mergesVariants() {
        val c1 = CourseCandidate(
            courseName = "Kecerdasan Buatan (AI)",
            room = "Lab AI",
            dayOfWeek = 5,
            startTimeMinutes = 540,
            endTimeMinutes = 660
        )
        val c2 = CourseCandidate(
            courseName = "Kecerdasan Buatan",
            room = "Lab AI",
            dayOfWeek = 5,
            startTimeMinutes = 540,
            endTimeMinutes = 660
        )

        val results = engine.deduplicateAndMerge(listOf(c1, c2))

        assertEquals(1, results.size)
        assertEquals("Kecerdasan Buatan (AI)", results[0].courseName)
        assertTrue(results[0].isDuplicateMerged)
    }
}
