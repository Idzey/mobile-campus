package com.example.roomrelations.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Student::class, Course::class, Enrollment::class], version = 1, exportSchema = true)
abstract class CampusDatabase : RoomDatabase() {
    abstract fun campusDao(): CampusDao

    companion object {
        @Volatile private var instance: CampusDatabase? = null

        fun getInstance(context: Context): CampusDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                CampusDatabase::class.java,
                "campus.db"
            ).build().also { instance = it }
        }
    }
}
