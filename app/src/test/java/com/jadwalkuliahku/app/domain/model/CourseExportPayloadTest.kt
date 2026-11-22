package com.jadwalkuliahku.app.domain.model

import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseExportPayloadTest {

    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true }

    @Test
    fun serializeAndDeserialize_maintainsIntegrity() {
        val original = CourseExportPayload(
            version = 1,
            campusName = "Universitas Indonesia",
            courses = listOf(
                ExportedCourseItem(
                    courseName = "Sistem Berkas",
                    room = "Lab 101",
                    dayOfWeek = 1,
                    startTimeMinutes = 480,
                    endTimeMinutes = 600,
                    reminderOffsetMinutes = 45,
                    isOfflineClass = true,
                    isActive = true
                )
            )
        )

        val encoded = json.encodeToString(original)
        assertTrue(encoded.contains("Sistem Berkas"))
        assertTrue(encoded.contains("Universitas Indonesia"))

        val decoded = json.decodeFromString<CourseExportPayload>(encoded)
        assertEquals(original.version, decoded.version)
        assertEquals(original.campusName, decoded.campusName)
        assertEquals(1, decoded.courses.size)
        assertEquals("Sistem Berkas", decoded.courses[0].courseName)

        val domain = decoded.courses[0].toDomain()
        assertEquals("Sistem Berkas", domain.courseName)
        assertEquals(480, domain.startTimeMinutes)
    }

    @Test
    fun courseToExportItem_mapsFieldsAccurately() {
        val course = Course(
            id = 99,
            courseName = "Jaringan Komputer",
            room = "Ruang 404",
            dayOfWeek = 3,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            reminderOffsetMinutes = 30,
            isOfflineClass = false,
            isActive = true
        )

        val item = course.toExportItem()
        assertEquals("Jaringan Komputer", item.courseName)
        assertEquals("Ruang 404", item.room)
        assertEquals(3, item.dayOfWeek)
        assertEquals(600, item.startTimeMinutes)
        assertEquals(720, item.endTimeMinutes)
        assertEquals(30, item.reminderOffsetMinutes)
        assertEquals(false, item.isOfflineClass)
        assertEquals(true, item.isActive)
    }
}
