package com.example.campusguide.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "campus_maps")
data class CampusSection(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val subtitle: String,

    val preset: String = "campus",
    val imageFile: String? = null
)

@Entity(tableName = "notes")
data class CampusNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val body: String,
    val favorite: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "places",
    foreignKeys = [
        ForeignKey(entity = CampusSection::class, parentColumns = ["id"], childColumns = ["mapId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = CampusNote::class, parentColumns = ["id"], childColumns = ["noteId"], onDelete = ForeignKey.SET_NULL)
    ],
    indices = [Index("mapId"), Index("noteId")]
)
data class CampusPlace(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mapId: Long,
    val name: String,
    val category: String,
    val description: String,

    val x: Float = 0f,
    val y: Float = 0f,
    val noteId: Long? = null
)

@Entity(
    tableName = "day_tasks",
    foreignKeys = [ForeignKey(entity = CampusPlace::class, parentColumns = ["id"], childColumns = ["placeId"], onDelete = ForeignKey.SET_NULL)],
    indices = [Index("placeId")]
)
data class DayTask(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val date: String,
    val time: String,
    val placeId: Long? = null,
    val placeLabel: String = "",
    val done: Boolean = false
)

@Entity(tableName = "app_meta")
data class AppMeta(@PrimaryKey val key: String, val value: String)

data class CampusState(
    val sections: List<CampusSection> = emptyList(),
    val places: List<CampusPlace> = emptyList(),
    val notes: List<CampusNote> = emptyList(),
    val tasks: List<DayTask> = emptyList(),
    val ready: Boolean = false,
    val error: Boolean = false
)
