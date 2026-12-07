package com.example.campusguide.ui

import android.app.DatePickerDialog
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.example.campusguide.CampusViewModel
import com.example.campusguide.R
import com.example.campusguide.data.CampusSection
import com.example.campusguide.data.CampusNote
import com.example.campusguide.data.CampusPlace
import com.example.campusguide.data.CampusState
import com.example.campusguide.data.Dates
import com.example.campusguide.data.DayTask
import com.example.campusguide.databinding.DialogSectionEditorBinding
import com.example.campusguide.databinding.DialogNoteEditorBinding
import com.example.campusguide.databinding.DialogPlaceDetailsBinding
import com.example.campusguide.databinding.DialogPlaceEditorBinding
import com.example.campusguide.databinding.DialogTaskEditorBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import java.util.Locale

class CampusDialogs(
    private val host: AppCompatActivity,
    private val model: CampusViewModel,
    private val state: () -> CampusState,
    private val openNote: (Long) -> Unit,
    private val openPlace: (CampusPlace) -> Unit,
    private val openPlan: () -> Unit
) {
    private val dao get() = model.dao

    fun placeDetails(place: CampusPlace) {
        val view = DialogPlaceDetailsBinding.inflate(host.layoutInflater)
        view.textCategory.text = listOf(place.category, state().sections.find { it.id == place.mapId }?.title.orEmpty()).filter { it.isNotBlank() }.joinToString(" · ")
        view.textDescription.text = place.description.ifBlank { host.getString(R.string.no_description) }
        val note = state().notes.find { it.id == place.noteId }
        view.buttonOpenNote.isVisible = note != null
        val dialog = MaterialAlertDialogBuilder(host).setTitle(place.name).setView(view.root)
            .setNegativeButton(R.string.close, null).create()
        view.buttonOpenNote.setOnClickListener { dialog.dismiss(); note?.let { openNote(it.id) } }
        view.buttonAddTask.setOnClickListener { dialog.dismiss(); taskEditor(place = place) }
        view.buttonEdit.setOnClickListener { dialog.dismiss(); placeEditor(existing = place) }
        view.buttonDelete.setOnClickListener {
            confirm(host.getString(R.string.delete_place_message, place.name)) {
                model.mutate(R.string.deleted) { dao.deletePlace(place.id) }
                dialog.dismiss()
            }
        }
        dialog.show()
    }

    fun placeEditor(sectionId: Long? = null, existing: CampusPlace? = null) {
        val form = DialogPlaceEditorBinding.inflate(host.layoutInflater)
        val notes = state().notes
        val sections = state().sections
        if (sections.isEmpty()) return
        options(form.spinnerSection, sections.map { it.title }, sections.indexOfFirst { it.id == (existing?.mapId ?: sectionId) }.coerceAtLeast(0))
        options(form.spinnerCategory, Categories.places, Categories.places.indexOf(existing?.category).coerceAtLeast(0))
        options(form.spinnerNote, listOf(host.getString(R.string.no_linked_note)) + notes.map { it.title }, notes.indexOfFirst { it.id == existing?.noteId } + 1)
        form.editName.setText(existing?.name.orEmpty())
        form.editDescription.setText(existing?.description.orEmpty())
        val dialog = editor(if (existing == null) R.string.place_new else R.string.place_edit, form.root)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val name = form.editName.text?.toString()?.trim().orEmpty()
            if (name.isBlank()) { form.editNameLayout.error = host.getString(R.string.required); return@setOnClickListener }
            val category = Categories.places[form.spinnerCategory.selectedItemPosition]
            val description = form.editDescription.text?.toString()?.trim().orEmpty()
            val targetSectionId = sections[form.spinnerSection.selectedItemPosition].id
            val noteId = notes.getOrNull(form.spinnerNote.selectedItemPosition - 1)?.id
            model.mutate {
                if (existing == null) dao.savePlace(CampusPlace(mapId = targetSectionId, name = name, category = category, description = description, noteId = noteId))
                else dao.updatePlace(existing.id, name, category, description, targetSectionId, noteId)
            }
            dialog.dismiss()
        }
    }

    fun noteEditor(existing: CampusNote? = null) {
        val form = DialogNoteEditorBinding.inflate(host.layoutInflater)
        form.editTitle.setText(existing?.title.orEmpty())
        form.editBody.setText(existing?.body.orEmpty())
        options(form.spinnerCategory, Categories.notes, Categories.notes.indexOf(existing?.category).coerceAtLeast(0))
        val dialog = editor(if (existing == null) R.string.new_note else R.string.note_edit, form.root)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val title = form.editTitle.text?.toString()?.trim().orEmpty()
            val body = form.editBody.text?.toString()?.trim().orEmpty()
            form.editTitleLayout.error = if (title.isBlank()) host.getString(R.string.required) else null
            form.editBodyLayout.error = if (body.isBlank()) host.getString(R.string.required) else null
            if (title.isBlank() || body.isBlank()) return@setOnClickListener
            val category = Categories.notes[form.spinnerCategory.selectedItemPosition]
            model.mutate {
                if (existing == null) dao.saveNote(CampusNote(title = title, body = body, category = category))
                else dao.updateNote(existing.id, title, category, body, System.currentTimeMillis())
            }
            dialog.dismiss()
        }
    }

    fun noteMenu(note: CampusNote, deleted: () -> Unit) {
        MaterialAlertDialogBuilder(host).setTitle(note.title)
            .setItems(arrayOf(host.getString(R.string.edit), host.getString(R.string.delete))) { _, index ->
                if (index == 0) noteEditor(note) else confirm(host.getString(R.string.delete_note_message, note.title)) {
                    model.mutate(R.string.deleted) { dao.deleteNote(note.id) }
                    deleted()
                }
            }.setNegativeButton(R.string.cancel, null).show()
    }

    fun taskEditor(existing: DayTask? = null, place: CampusPlace? = null) {
        val form = DialogTaskEditorBinding.inflate(host.layoutInflater)
        val places = state().places.sortedBy { it.name }
        var date = existing?.date ?: Dates.today()
        fun renderDate() { form.buttonDate.text = if (date == Dates.today()) host.getString(R.string.today) + " · " + Dates.label(date) else Dates.label(date) }
        renderDate()
        form.buttonDate.setOnClickListener {
            val parts = date.split('-').map { it.toInt() }
            DatePickerDialog(host, { _, year, month, day ->
                date = String.format(Locale.ROOT, "%04d-%02d-%02d", year, month + 1, day)
                renderDate()
            }, parts[0], parts[1] - 1, parts[2]).show()
        }
        form.editTime.inputType = InputType.TYPE_CLASS_DATETIME or InputType.TYPE_DATETIME_VARIATION_TIME
        form.editTime.setText(existing?.time ?: "09:00")
        form.editTitle.setText(existing?.title.orEmpty())
        val selected = existing?.placeId ?: place?.id
        val labels = places.map { location ->
            val section = state().sections.find { it.id == location.mapId }
            "${location.name} · ${section?.title.orEmpty()}"
        }
        options(form.spinnerPlace, listOf(host.getString(R.string.no_place)) + labels, places.indexOfFirst { it.id == selected } + 1)
        val dialog = editor(if (existing == null) R.string.task_new else R.string.task_edit, form.root)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val title = form.editTitle.text?.toString()?.trim().orEmpty()
            val time = form.editTime.text?.toString()?.trim().orEmpty()
            form.editTitleLayout.error = if (title.isBlank()) host.getString(R.string.required) else null
            form.editTimeLayout.error = if (!Dates.validTime(time)) host.getString(R.string.invalid_time) else null
            if (title.isBlank() || !Dates.validTime(time)) return@setOnClickListener
            val location = places.getOrNull(form.spinnerPlace.selectedItemPosition - 1)
            model.mutate {
                if (existing == null) dao.saveTask(DayTask(title = title, date = date, time = time, placeId = location?.id, placeLabel = location?.name.orEmpty()))
                else dao.updateTask(existing.id, title, date, time, location?.id, location?.name.orEmpty())
            }
            dialog.dismiss()
            openPlan()
        }
    }

    fun taskMenu(task: DayTask) {
        val place = state().places.find { it.id == task.placeId }
        val actions = mutableListOf(host.getString(R.string.edit))
        if (place != null) actions += host.getString(R.string.open_place)
        actions += host.getString(R.string.delete)
        MaterialAlertDialogBuilder(host).setTitle(task.title).setItems(actions.toTypedArray()) { _, index ->
            when {
                index == 0 -> taskEditor(task)
                index == 1 && place != null -> openPlace(place)
                else -> confirm(host.getString(R.string.delete_task_message, task.title)) { model.mutate(R.string.deleted) { dao.deleteTask(task.id) } }
            }
        }.setNegativeButton(R.string.cancel, null).show()
    }

    fun sectionEditor(existing: CampusSection? = null) {
        val form = DialogSectionEditorBinding.inflate(host.layoutInflater)
        form.editTitle.setText(existing?.title.orEmpty())
        form.editSubtitle.setText(existing?.subtitle.orEmpty())
        val dialog = editor(if (existing == null) R.string.section_new else R.string.section_rename, form.root)
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
            val title = form.editTitle.text?.toString()?.trim().orEmpty()
            if (title.isBlank()) { form.editTitleLayout.error = host.getString(R.string.required); return@setOnClickListener }
            val subtitle = form.editSubtitle.text?.toString()?.trim().orEmpty()
            model.mutate {
                if (existing == null) dao.saveSection(CampusSection(title = title, subtitle = subtitle))
                else dao.renameSection(existing.id, title, subtitle)
            }
            dialog.dismiss()
        }
    }

    fun deleteSection(section: CampusSection) {
        confirm(host.getString(R.string.section_delete_message, section.title)) {
            model.mutate(R.string.deleted) { dao.deleteSection(section.id) }
        }
    }

    private fun editor(title: Int, view: android.view.View): AlertDialog = MaterialAlertDialogBuilder(host)
        .setTitle(title).setView(view).setNegativeButton(R.string.cancel, null).setPositiveButton(R.string.save, null).show()

    private fun options(spinner: Spinner, labels: List<String>, index: Int) {
        spinner.adapter = ArrayAdapter(host, android.R.layout.simple_spinner_item, labels).apply { setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item) }
        spinner.setSelection(index.coerceAtLeast(0))
    }

    private fun confirm(message: String, action: () -> Unit) {
        MaterialAlertDialogBuilder(host).setMessage(message).setNegativeButton(R.string.cancel, null)
            .setPositiveButton(R.string.delete) { _, _ -> action() }.show()
    }
}
