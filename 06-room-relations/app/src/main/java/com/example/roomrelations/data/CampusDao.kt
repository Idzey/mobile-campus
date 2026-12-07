package com.example.roomrelations.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
abstract class CampusDao {
    @Transaction
    @Query("SELECT * FROM students ORDER BY studentId")
    abstract fun observeStudentDetails(): Flow<List<StudentDetails>>

    @Query("SELECT * FROM courses ORDER BY courseId")
    abstract fun observeCourses(): Flow<List<Course>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertStudent(student: Student): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun insertCourse(course: Course): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun enroll(enrollment: Enrollment): Long

    @Query("DELETE FROM enrollments WHERE studentId = :studentId AND courseId = :courseId")
    abstract suspend fun unenroll(studentId: Long, courseId: Long): Int

    @Query("DELETE FROM students WHERE studentId = :studentId")
    abstract suspend fun deleteStudent(studentId: Long): Int

    @Query("DELETE FROM courses WHERE courseId = :courseId")
    abstract suspend fun deleteCourse(courseId: Long): Int

    @Query("SELECT studentId FROM students WHERE name = :name LIMIT 1")
    abstract suspend fun studentIdByName(name: String): Long

    @Query("SELECT courseId FROM courses WHERE title = :title LIMIT 1")
    abstract suspend fun courseIdByTitle(title: String): Long

    @Transaction
    open suspend fun addDemoData() {
        val studentNames = listOf("Анна Смирнова", "Иван Петров", "Мария Орлова")
        val courseTitles = listOf("Android", "Базы данных", "Kotlin")
        studentNames.forEach { insertStudent(Student(name = it)) }
        courseTitles.forEach { insertCourse(Course(title = it)) }
        val students = studentNames.map { studentIdByName(it) }
        val courses = courseTitles.map { courseIdByTitle(it) }
        enroll(Enrollment(students[0], courses[0]))
        enroll(Enrollment(students[0], courses[1]))
        enroll(Enrollment(students[1], courses[0]))
        enroll(Enrollment(students[1], courses[2]))
        enroll(Enrollment(students[2], courses[1]))
    }
}
