package com.example.roomrelations

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.roomrelations.data.CampusDatabase
import com.example.roomrelations.data.Course
import com.example.roomrelations.data.Enrollment
import com.example.roomrelations.data.Student
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CampusDatabaseTest {
    private lateinit var database: CampusDatabase
    private val dao get() = database.campusDao()

    @Before
    fun createDatabase() {
        database = Room.inMemoryDatabaseBuilder(
            InstrumentationRegistry.getInstrumentation().targetContext,
            CampusDatabase::class.java
        ).build()
    }

    @After
    fun closeDatabase() = database.close()

    @Test
    fun oneStudentHasMultipleEnrollmentRows() = runBlocking {
        val student = dao.insertStudent(Student(name = "Анна"))
        val android = dao.insertCourse(Course(title = "Android"))
        val kotlin = dao.insertCourse(Course(title = "Kotlin"))
        dao.enroll(Enrollment(student, android))
        dao.enroll(Enrollment(student, kotlin))

        val result = dao.observeStudentDetails().first().single()
        assertEquals(2, result.enrollments.size)
        assertTrue(result.enrollments.all { it.studentId == student })
        assertEquals(setOf(android, kotlin), result.enrollments.map { it.courseId }.toSet())
    }

    @Test
    fun studentsAndCoursesHaveManyToManyRelationship() = runBlocking {
        val anna = dao.insertStudent(Student(name = "Анна"))
        val ivan = dao.insertStudent(Student(name = "Иван"))
        val android = dao.insertCourse(Course(title = "Android"))
        val kotlin = dao.insertCourse(Course(title = "Kotlin"))
        listOf(anna, ivan).forEach { student ->
            listOf(android, kotlin).forEach { course -> dao.enroll(Enrollment(student, course)) }
        }

        val results = dao.observeStudentDetails().first()
        assertEquals(2, results.size)
        results.forEach { assertEquals(setOf(android, kotlin), it.courses.map { course -> course.courseId }.toSet()) }
        assertEquals(2, results.count { it.courses.any { course -> course.courseId == android } })
    }

    @Test
    fun duplicateEnrollmentIsIgnoredAndUnenrollRemovesRelation() = runBlocking {
        val student = dao.insertStudent(Student(name = "Анна"))
        val course = dao.insertCourse(Course(title = "Android"))
        dao.enroll(Enrollment(student, course))
        assertEquals(-1L, dao.enroll(Enrollment(student, course)))
        assertEquals(1, dao.observeStudentDetails().first().single().courses.size)
        assertEquals(1, dao.unenroll(student, course))
        val result = dao.observeStudentDetails().first().single()
        assertTrue(result.courses.isEmpty())
        assertTrue(result.enrollments.isEmpty())
    }

    @Test
    fun foreignKeysRejectMissingParents() = runBlocking {
        try {
            dao.enroll(Enrollment(studentId = 999, courseId = 999))
            fail("Foreign key constraint must reject a missing student/course")
        } catch (_: SQLiteConstraintException) {

        }
    }

    @Test
    fun deletingParentsCascadesOnlyTheirEnrollments() = runBlocking {
        dao.addDemoData()
        val before = dao.observeStudentDetails().first()
        val anna = before.first { it.student.name == "Анна Смирнова" }.student.studentId
        val android = dao.courseIdByTitle("Android")
        dao.deleteStudent(anna)
        val afterStudentDelete = dao.observeStudentDetails().first()
        assertEquals(2, afterStudentDelete.size)
        assertEquals(3, afterStudentDelete.sumOf { it.enrollments.size })
        dao.deleteCourse(android)
        val afterCourseDelete = dao.observeStudentDetails().first()
        assertEquals(2, afterCourseDelete.sumOf { it.enrollments.size })
        assertTrue(afterCourseDelete.none { it.courses.any { course -> course.courseId == android } })
    }

    @Test
    fun demoDataCanBeAddedRepeatedlyWithoutDuplicates() = runBlocking {
        dao.addDemoData()
        dao.addDemoData()
        val students = dao.observeStudentDetails().first()
        assertEquals(3, students.size)
        assertEquals(3, dao.observeCourses().first().size)
        assertEquals(5, students.sumOf { it.enrollments.size })
    }
}
