package com.example.campusguide.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CampusDao {
    @Query("SELECT * FROM campus_maps ORDER BY id") fun observeSections(): Flow<List<CampusSection>>
    @Query("SELECT * FROM places ORDER BY id") fun observePlaces(): Flow<List<CampusPlace>>
    @Query("SELECT * FROM notes ORDER BY favorite DESC, updatedAt DESC, id DESC") fun observeNotes(): Flow<List<CampusNote>>
    @Query("SELECT * FROM day_tasks ORDER BY date, time, id") fun observeTasks(): Flow<List<DayTask>>

    @Insert suspend fun saveSection(section: CampusSection): Long
    @Insert suspend fun saveNote(note: CampusNote): Long
    @Insert suspend fun savePlace(place: CampusPlace): Long
    @Insert suspend fun saveTask(task: DayTask): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun saveMeta(meta: AppMeta)

    @Query("SELECT value FROM app_meta WHERE `key` = :key") suspend fun getMeta(key: String): String?
    @Query("UPDATE campus_maps SET title = :title, subtitle = :subtitle WHERE id = :id") suspend fun renameSection(id: Long, title: String, subtitle: String)
    @Query("UPDATE places SET name=:name, category=:category, description=:description, mapId=:sectionId, noteId=:noteId WHERE id=:id")
    suspend fun updatePlace(id: Long, name: String, category: String, description: String, sectionId: Long, noteId: Long?)
    @Query("UPDATE notes SET title=:title, category=:category, body=:body, updatedAt=:updatedAt WHERE id=:id")
    suspend fun updateNote(id: Long, title: String, category: String, body: String, updatedAt: Long)
    @Query("UPDATE notes SET favorite = NOT favorite WHERE id = :id") suspend fun toggleFavorite(id: Long)
    @Query("UPDATE day_tasks SET done = :done WHERE id = :id") suspend fun setTaskDone(id: Long, done: Boolean)
    @Query("UPDATE day_tasks SET title=:title, date=:date, time=:time, placeId=:placeId, placeLabel=:placeLabel WHERE id=:id")
    suspend fun updateTask(id: Long, title: String, date: String, time: String, placeId: Long?, placeLabel: String)
    @Query("DELETE FROM campus_maps WHERE id = :id") suspend fun deleteSection(id: Long)
    @Query("DELETE FROM places WHERE id = :id") suspend fun deletePlace(id: Long)
    @Query("DELETE FROM notes WHERE id = :id") suspend fun deleteNote(id: Long)
    @Query("DELETE FROM day_tasks WHERE id = :id") suspend fun deleteTask(id: Long)
}
