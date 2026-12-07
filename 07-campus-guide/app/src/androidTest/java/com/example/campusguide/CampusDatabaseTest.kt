package com.example.campusguide

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.campusguide.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CampusDatabaseTest {
    private lateinit var database: CampusDatabase
    private lateinit var repository: CampusRepository
    private val dao get() = database.dao()

    @Before fun create() {
        database = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, CampusDatabase::class.java).build()
        repository = CampusRepository(database)
    }
    @After fun close() = database.close()

    @Test fun demoIsSeededOnlyOnce() = runBlocking {
        repository.seed()
        repository.seed()
        assertEquals(2, dao.observeSections().first().size)
        assertEquals(7, dao.observePlaces().first().size)
        assertEquals(4, dao.observeNotes().first().size)
        assertEquals(3, dao.observeTasks().first().size)
    }

    @Test fun deletingSectionRemovesPlacesButPreservesNotesAndTasks() = runBlocking {
        repository.seed()
        val campus = dao.observeSections().first().first()
        dao.deleteSection(campus.id)
        assertEquals(3, dao.observePlaces().first().size)
        assertEquals(4, dao.observeNotes().first().size)
        val tasks = dao.observeTasks().first()
        assertEquals(3, tasks.size)
        val libraryTask = tasks.first { it.title == "Забрать учебники" }
        assertNull(libraryTask.placeId)
        assertEquals("Библиотека", libraryTask.placeLabel)
    }

    @Test fun deletingNoteUnlinksPlaceWithoutDeletingIt() = runBlocking {
        repository.seed()
        val place = dao.observePlaces().first().first { it.name == "Библиотека" }
        dao.deleteNote(place.noteId!!)
        val retained = dao.observePlaces().first().first { it.id == place.id }
        assertNull(retained.noteId)
        assertEquals(7, dao.observePlaces().first().size)
    }

    @Test fun editingNoteKeepsLinksAndFavorite() = runBlocking {
        repository.seed()
        val note = dao.observeNotes().first().first { it.title == "Всё о библиотеке" }
        dao.updateNote(note.id, "Новое название", note.category, "Обновлённый текст", 12345L)
        val updated = dao.observeNotes().first().first { it.id == note.id }
        assertTrue(updated.favorite)
        assertEquals("Обновлённый текст", updated.body)
        assertTrue(dao.observePlaces().first().any { it.noteId == note.id })
        dao.toggleFavorite(note.id)
        assertFalse(dao.observeNotes().first().first { it.id == note.id }.favorite)
    }

    @Test fun deletedAllSectionsAreNotReseeded() = runBlocking {
        repository.seed()
        dao.observeSections().first().forEach { dao.deleteSection(it.id) }
        repository.seed()
        assertTrue(dao.observeSections().first().isEmpty())
    }

    @Test fun completingAndEditingTaskPreservesDoneState() = runBlocking {
        repository.seed()
        val task = dao.observeTasks().first().first()
        dao.setTaskDone(task.id, true)
        dao.updateTask(task.id, "Другое дело", task.date, "14:20", task.placeId, task.placeLabel)
        val changed = dao.observeTasks().first().first { it.id == task.id }
        assertTrue(changed.done)
        assertEquals("14:20", changed.time)
        dao.deleteTask(task.id)
        assertEquals(2, dao.observeTasks().first().size)
    }

    @Test fun movingPlaceToAnotherSectionKeepsNoteAndTaskLinks() = runBlocking {
        repository.seed()
        val library = dao.observePlaces().first().first { it.name == "Библиотека" }
        val floor = dao.observeSections().first().last()
        dao.updatePlace(library.id, library.name, library.category, library.description, floor.id, library.noteId)
        val moved = dao.observePlaces().first().first { it.id == library.id }
        assertEquals(floor.id, moved.mapId)
        assertEquals(library.noteId, moved.noteId)
        assertTrue(dao.observeTasks().first().any { it.placeId == moved.id })
        assertEquals(4, dao.observeNotes().first().size)
    }
}
