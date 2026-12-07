package com.example.roomrelations.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "students", indices = [Index(value = ["name"], unique = true)])
data class Student(
    @PrimaryKey(autoGenerate = true) val studentId: Long = 0,
    val name: String
)

@Entity(tableName = "courses", indices = [Index(value = ["title"], unique = true)])
data class Course(
    @PrimaryKey(autoGenerate = true) val courseId: Long = 0,
    val title: String
)

@Entity(
    tableName = "enrollments",
    primaryKeys = ["studentId", "courseId"],
    foreignKeys = [
        ForeignKey(
            entity = Student::class,
            parentColumns = ["studentId"], childColumns = ["studentId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Course::class,
            parentColumns = ["courseId"], childColumns = ["courseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("courseId")]
)
data class Enrollment(
    val studentId: Long,
    val courseId: Long,
    val enrolledAt: Long = System.currentTimeMillis()
)
