package com.example.roomrelations.data

import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class StudentDetails(
    @Embedded val student: Student,

    @Relation(parentColumn = "studentId", entityColumn = "studentId")
    val enrollments: List<Enrollment>,

    @Relation(
        parentColumn = "studentId",
        entityColumn = "courseId",
        associateBy = Junction(Enrollment::class)
    )
    val courses: List<Course>
)
