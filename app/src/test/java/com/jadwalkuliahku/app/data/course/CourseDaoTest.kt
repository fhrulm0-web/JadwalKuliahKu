package com.jadwalkuliahku.app.data.course

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jadwalkuliahku.app.core.database.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.IOException

@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class CourseDaoTest {

    private lateinit var database: AppDatabase
    private lateinit var courseDao: CourseDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        courseDao = database.courseDao()
    }

    @After
    @Throws(IOException::class)
    fun closeDb() {
        database.close()
    }

    @Test
    fun insertAndGetCourseById() = runTest {
        val course = CourseEntity(
            courseName = "Struktur Data",
            room = "Lab Komputer 2",
            dayOfWeek = 1,
            startTimeMinutes = 480, // 08:00
            endTimeMinutes = 600,   // 10:00
            reminderOffsetMinutes = 45,
            isOfflineClass = true,
            isActive = true
        )

        val id = courseDao.insertCourse(course)
        val fetched = courseDao.getCourseById(id.toInt())

        assertNotNull(fetched)
        assertEquals("Struktur Data", fetched?.courseName)
        assertEquals("Lab Komputer 2", fetched?.room)
        assertEquals(1, fetched?.dayOfWeek)
        assertEquals(480, fetched?.startTimeMinutes)
        assertEquals(600, fetched?.endTimeMinutes)
        assertEquals(45, fetched?.reminderOffsetMinutes)
        assertTrue(fetched?.isOfflineClass == true)
        assertTrue(fetched?.isActive == true)
    }

    @Test
    fun updateCourseUpdatesFieldsCorrectly() = runTest {
        val course = CourseEntity(
            courseName = "Algoritma Pemrograman",
            room = "Ruang 101",
            dayOfWeek = 2,
            startTimeMinutes = 540,
            endTimeMinutes = 660,
            reminderOffsetMinutes = 30,
            isOfflineClass = true,
            isActive = true
        )
        val id = courseDao.insertCourse(course).toInt()
        val original = courseDao.getCourseById(id)
        assertNotNull(original)

        val updated = original!!.copy(
            courseName = "Algoritma dan Pemrograman Lanjut",
            room = "Ruang 201",
            isActive = false
        )
        courseDao.updateCourse(updated)

        val retrieved = courseDao.getCourseById(id)
        assertNotNull(retrieved)
        assertEquals("Algoritma dan Pemrograman Lanjut", retrieved?.courseName)
        assertEquals("Ruang 201", retrieved?.room)
        assertEquals(false, retrieved?.isActive)
    }

    @Test
    fun deleteCourseByIdRemovesEntry() = runTest {
        val course = CourseEntity(
            courseName = "Fisika Dasar",
            room = "Lab Fisika",
            dayOfWeek = 4,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isOfflineClass = true,
            isActive = true
        )
        val id = courseDao.insertCourse(course).toInt()
        courseDao.deleteCourseById(id)

        val afterDelete = courseDao.getCourseById(id)
        assertNull(afterDelete)
    }

    @Test
    fun deleteAllCoursesRemovesAllEntries() = runTest {
        val course1 = CourseEntity(
            courseName = "Fisika Dasar",
            room = "Lab Fisika",
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isOfflineClass = true
        )
        val course2 = CourseEntity(
            courseName = "Kimia Dasar",
            room = "Lab Kimia",
            dayOfWeek = 2,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isOfflineClass = true
        )
        courseDao.insertCourse(course1)
        courseDao.insertCourse(course2)

        val deletedCount = courseDao.deleteAllCourses()
        assertEquals(2, deletedCount)

        val remaining = courseDao.getAllCoursesFlow().first()
        assertTrue(remaining.isEmpty())
    }

    @Test
    fun getCoursesByDayFlowFiltersAndSortsCorrectly() = runTest {
        val course1 = CourseEntity(
            courseName = "Basis Data",
            room = "Lab 1",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isOfflineClass = true
        )
        val course2 = CourseEntity(
            courseName = "Matematika Diskrit",
            room = "Ruang 102",
            dayOfWeek = 1,
            startTimeMinutes = 480,
            endTimeMinutes = 580,
            isOfflineClass = true
        )
        val courseOtherDay = CourseEntity(
            courseName = "Bahasa Inggris",
            room = "Daring",
            dayOfWeek = 2,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isOfflineClass = false
        )

        courseDao.insertCourse(course1)
        courseDao.insertCourse(course2)
        courseDao.insertCourse(courseOtherDay)

        val mondayCourses = courseDao.getCoursesByDayFlow(1).first()
        assertEquals(2, mondayCourses.size)
        assertEquals("Matematika Diskrit", mondayCourses[0].courseName)
        assertEquals("Basis Data", mondayCourses[1].courseName)
    }

    @Test
    fun getAllCoursesFlowReturnsAllCoursesSorted() = runTest {
        val courseTue = CourseEntity(
            courseName = "Jaringan Komputer",
            room = "Lab Jaringan",
            dayOfWeek = 2,
            startTimeMinutes = 540,
            endTimeMinutes = 660,
            isOfflineClass = true
        )
        val courseMon = CourseEntity(
            courseName = "Sistem Operasi",
            room = "Ruang 204",
            dayOfWeek = 1,
            startTimeMinutes = 600,
            endTimeMinutes = 720,
            isOfflineClass = true
        )

        courseDao.insertCourse(courseTue)
        courseDao.insertCourse(courseMon)

        val allCourses = courseDao.getAllCoursesFlow().first()
        assertEquals(2, allCourses.size)
        assertEquals("Sistem Operasi", allCourses[0].courseName)
        assertEquals("Jaringan Komputer", allCourses[1].courseName)
    }

    @Test
    fun getActiveCoursesReturnsOnlyActiveCourses() = runTest {
        val activeCourse = CourseEntity(
            courseName = "Kecerdasan Buatan",
            room = "Lab AI",
            dayOfWeek = 5,
            startTimeMinutes = 480,
            endTimeMinutes = 600,
            isOfflineClass = true,
            isActive = true
        )
        val inactiveCourse = CourseEntity(
            courseName = "Pancasila",
            room = "Ruang 105",
            dayOfWeek = 5,
            startTimeMinutes = 620,
            endTimeMinutes = 700,
            isOfflineClass = false,
            isActive = false
        )

        courseDao.insertCourse(activeCourse)
        courseDao.insertCourse(inactiveCourse)

        val activeList = courseDao.getActiveCourses()
        assertEquals(1, activeList.size)
        assertEquals("Kecerdasan Buatan", activeList[0].courseName)
    }

    @Test
    fun insertCourses_insertsMultipleCoursesAtomically() = runTest {
        val courses = listOf(
            CourseEntity(courseName = "Course 1", room = "Room 1", dayOfWeek = 1, startTimeMinutes = 480, endTimeMinutes = 600, isOfflineClass = true),
            CourseEntity(courseName = "Course 2", room = "Room 2", dayOfWeek = 2, startTimeMinutes = 540, endTimeMinutes = 660, isOfflineClass = false)
        )
        val ids = courseDao.insertCourses(courses)
        assertEquals(2, ids.size)
        val all = courseDao.getAllCoursesFlow().first()
        assertEquals(2, all.size)
    }
}
