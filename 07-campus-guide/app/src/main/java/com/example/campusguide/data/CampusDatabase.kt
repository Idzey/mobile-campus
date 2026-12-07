package com.example.campusguide.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [CampusSection::class, CampusNote::class, CampusPlace::class, DayTask::class, AppMeta::class], version = 1, exportSchema = true)
abstract class CampusDatabase : RoomDatabase() {
    abstract fun dao(): CampusDao

    companion object {
        @Volatile private var instance: CampusDatabase? = null
        fun get(context: Context): CampusDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, CampusDatabase::class.java, "campus-guide.db")
                .build().also { instance = it }
        }
    }
}
