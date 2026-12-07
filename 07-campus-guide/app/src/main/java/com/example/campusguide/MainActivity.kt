package com.example.campusguide

import android.content.res.ColorStateList
import android.graphics.Paint
import android.os.Bundle
import android.text.Editable
import android.text.SpannableString
import android.text.Spanned
import android.text.TextWatcher
import android.text.style.StyleSpan
import androidx.activity.OnBackPressedCallback
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.campusguide.data.CampusPlace
import com.example.campusguide.data.CampusState
import com.example.campusguide.data.PlaceSearch
import com.example.campusguide.data.Dates
import com.example.campusguide.databinding.ActivityMainBinding
import com.example.campusguide.databinding.ItemPlaceBinding
import com.example.campusguide.databinding.ItemTaskBinding
import com.example.campusguide.ui.CampusDialogs
import com.example.campusguide.ui.Categories
import com.example.campusguide.ui.NotesAdapter
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.snackbar.Snackbar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private val model: CampusViewModel by viewModels()
    private lateinit var binding: ActivityMainBinding
    private lateinit var dialogs: CampusDialogs
    private lateinit var notesAdapter: NotesAdapter
    private val preferences by lazy { getSharedPreferences("navigation", MODE_PRIVATE) }
    private var state = CampusState()
    private var selectedSectionId = -1L
    private var tab = R.id.navPlaces
    private var openNoteId = -1L
    private var noteReturnTab = R.id.navNotes
    private var placeCategory = ""
    private var noteCategory = ""
    private var allDays = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            WindowInsetsCompat.CONSUMED
        }
        selectedSectionId = savedInstanceState?.getLong("section", -1L) ?: preferences.getLong("section", -1L)
        tab = savedInstanceState?.getInt("tab", R.id.navPlaces) ?: R.id.navPlaces
        if (tab !in setOf(R.id.navPlaces, R.id.navNotes, R.id.navPlan)) tab = R.id.navPlaces
        openNoteId = savedInstanceState?.getLong("note", -1L) ?: -1L
        noteReturnTab = savedInstanceState?.getInt("note_return", R.id.navNotes) ?: R.id.navNotes
        placeCategory = savedInstanceState?.getString("place_category").orEmpty()
        noteCategory = savedInstanceState?.getString("note_category").orEmpty()
        allDays = savedInstanceState?.getBoolean("all_days") ?: false
        dialogs = CampusDialogs(this, model, { state }, ::openNote, ::openPlaceInCatalog) { selectTab(R.id.navPlan) }
        configureNavigation()
        configurePlaces(savedInstanceState)
        configureNotes(savedInstanceState)
        configurePlan()
        binding.buttonHelp.setOnClickListener {
            MaterialAlertDialogBuilder(this).setTitle(R.string.help_title).setMessage(R.string.help_body).setPositiveButton(R.string.close, null).show()
        }
        binding.buttonRetry.setOnClickListener { model.load() }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                when {
                    openNoteId != -1L -> closeNote()
                    tab != R.id.navPlaces -> selectTab(R.id.navPlaces)
                    else -> finish()
                }
            }
        })
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { model.state.collect { newState -> state = newState; render() } }
                launch { model.messages.collect { message(it) } }
            }
        }
    }

    private fun configureNavigation() {
        binding.navigation.selectedItemId = tab
        binding.navigation.setOnItemSelectedListener { item ->
            tab = item.itemId
            openNoteId = -1L
            updateScreens()
            true
        }
        updateScreens()
    }

    private fun configurePlaces(savedInstanceState: Bundle?) = with(binding.placesScreen) {
        categoryChips.check(when (placeCategory) {
            "Учёба" -> R.id.chipPlaceStudy; "Сервисы" -> R.id.chipPlaceServices
            "Отдых" -> R.id.chipPlaceLeisure; else -> R.id.chipPlaceAll
        })
        categoryChips.setOnCheckedStateChangeListener { _, ids ->
            placeCategory = when (ids.firstOrNull()) {
                R.id.chipPlaceStudy -> getString(R.string.study)
                R.id.chipPlaceServices -> getString(R.string.services)
                R.id.chipPlaceLeisure -> getString(R.string.leisure)
                else -> ""
            }
            renderPlaces()
        }
        editPlaceSearch.setText(savedInstanceState?.getString("place_search").orEmpty())
        editPlaceSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderPlaces() }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        buttonChooseSection.setOnClickListener { chooseSection() }
        textSectionTitle.setOnClickListener { chooseSection() }
        buttonSectionMenu.setOnClickListener { sectionMenu() }
        buttonAddPlace.setOnClickListener { dialogs.placeEditor(selectedSectionId.takeIf { it != -1L }) }
    }

    private fun configureNotes(savedInstanceState: Bundle?) = with(binding.notesScreen) {
        notesAdapter = NotesAdapter({ openNote(it.id) }, { note -> model.mutate(0) { model.dao.toggleFavorite(note.id) } })
        noteList.layoutManager = LinearLayoutManager(this@MainActivity)
        noteList.adapter = notesAdapter
        editSearch.setText(savedInstanceState?.getString("search").orEmpty())
        editSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) { renderNotes() }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        noteChips.check(when (noteCategory) {
            "favorites" -> R.id.chipNoteFavorites; "Учёба" -> R.id.chipNoteStudy; "Сервисы" -> R.id.chipNoteServices
            "Отдых" -> R.id.chipNoteLeisure; "Личное" -> R.id.chipNotePersonal; else -> R.id.chipNoteAll
        })
        noteChips.setOnCheckedStateChangeListener { _, ids ->
            noteCategory = when (ids.firstOrNull()) {
                R.id.chipNoteFavorites -> "favorites"; R.id.chipNoteStudy -> getString(R.string.study)
                R.id.chipNoteServices -> getString(R.string.services); R.id.chipNoteLeisure -> getString(R.string.leisure)
                R.id.chipNotePersonal -> getString(R.string.personal); else -> ""
            }
            renderNotes()
        }
        buttonNewNote.setOnClickListener { dialogs.noteEditor() }
        binding.readerScreen.buttonBack.setOnClickListener { closeNote() }
        binding.readerScreen.buttonFavorite.setOnClickListener {
            val id = openNoteId
            if (id != -1L) model.mutate(0) { model.dao.toggleFavorite(id) }
        }
        binding.readerScreen.buttonNoteMenu.setOnClickListener {
            state.notes.find { it.id == openNoteId }?.let { note -> dialogs.noteMenu(note) { closeNote() } }
        }
    }

    private fun configurePlan() = with(binding.planScreen) {
        dayChips.check(if (allDays) R.id.chipAllDays else R.id.chipToday)
        dayChips.setOnCheckedStateChangeListener { _, ids -> allDays = ids.firstOrNull() == R.id.chipAllDays; renderPlan() }
        buttonNewTask.setOnClickListener { dialogs.taskEditor() }
    }

    private fun render() {
        binding.loadingPanel.isVisible = !state.ready
        binding.progressLoading.isVisible = !state.error
        binding.buttonRetry.isVisible = state.error
        binding.textLoading.setText(if (state.error) R.string.operation_error else R.string.loading)
        if (!state.ready) return
        renderPlaces()
        renderNotes()
        renderPlan()
        renderReader()
        updateScreens()
    }

    private fun renderPlaces() = with(binding.placesScreen) {
        if (!state.ready) return@with
        val section = state.sections.find { it.id == selectedSectionId }
        if (selectedSectionId != -1L && section == null) {
            selectedSectionId = -1L
            preferences.edit().remove("section").apply()
        }
        val visiblePlaces = PlaceSearch.filter(
            state.places, state.sections, selectedSectionId, placeCategory,
            editPlaceSearch.text?.toString().orEmpty()
        )
        textSectionTitle.text = section?.title ?: getString(R.string.all_sections)
        textSectionSubtitle.text = section?.subtitle?.substringBefore(" · учебная схема")
            ?: getString(R.string.section_filter_hint)
        textPlacesCount.text = getString(R.string.catalog_found, visiblePlaces.size)
        buttonAddPlace.isEnabled = state.sections.isNotEmpty()
        buttonChooseSection.isEnabled = state.sections.isNotEmpty()
        placeList.removeAllViews()
        visiblePlaces.forEach { place -> placeList.addView(placeRow(place, ::openPlace)) }
        textPlacesEmpty.isVisible = visiblePlaces.isEmpty()
        textPlacesEmpty.setText(if (state.sections.isEmpty()) R.string.catalog_no_sections else R.string.catalog_empty)
    }

    private fun openPlace(place: CampusPlace) { dialogs.placeDetails(place) }

    private fun placeRow(place: CampusPlace, action: (CampusPlace) -> Unit): android.view.View {
        val row = ItemPlaceBinding.inflate(layoutInflater, binding.placesScreen.placeList, false)
        row.textName.text = place.name
        row.textCategory.text = listOf(place.category, state.sections.find { it.id == place.mapId }?.title.orEmpty()).filter { it.isNotBlank() }.joinToString(" · ")
        row.imageCategory.setImageResource(Categories.icon(place.category))
        row.imageCategory.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, Categories.color(place.category)))
        row.root.setOnClickListener { action(place) }
        return row.root
    }

    private fun renderNotes() {
        if (!::notesAdapter.isInitialized) return
        val query = binding.notesScreen.editSearch.text?.toString()?.trim().orEmpty()
        val notes = state.notes.filter {
            (noteCategory.isBlank() || (noteCategory == "favorites" && it.favorite) || it.category == noteCategory) &&
                (query.isBlank() || it.title.contains(query, ignoreCase = true) || it.body.contains(query, ignoreCase = true))
        }
        notesAdapter.submitList(notes)
        binding.notesScreen.textNotesEmpty.isVisible = notes.isEmpty()
        binding.notesScreen.textNotesFound.text = getString(R.string.notes_found, notes.size)
    }

    private fun renderReader() = with(binding.readerScreen) {
        if (openNoteId == -1L) return@with
        val note = state.notes.find { it.id == openNoteId } ?: run { closeNote(); return@with }
        textNoteTitle.text = note.title
        val date = SimpleDateFormat("d MMM yyyy", Locale.forLanguageTag("ru")).format(Date(note.updatedAt))
        textNoteMeta.text = getString(R.string.note_meta, note.category, date)
        val formatted = SpannableString(note.body)
        var index = 0
        note.body.split("\n\n").forEach { paragraph ->
            if (paragraph.length < 55 && !paragraph.contains('\n') && !paragraph.endsWith('.')) {
                formatted.setSpan(StyleSpan(android.graphics.Typeface.BOLD), index, index + paragraph.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            index += paragraph.length + 2
        }
        textNoteBody.text = formatted
        buttonFavorite.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this@MainActivity, if (note.favorite) R.color.services else R.color.muted))
        buttonFavorite.setBackgroundResource(android.R.color.transparent)
        buttonFavorite.setImageResource(if (note.favorite) R.drawable.ic_star_filled else R.drawable.ic_star)
        buttonFavorite.contentDescription = getString(if (note.favorite) R.string.favorite_remove else R.string.favorite_add)
        linkedPlaces.removeAllViews()
        val places = state.places.filter { it.noteId == note.id }
        places.forEach { place -> linkedPlaces.addView(placeRow(place, ::openPlaceInCatalog)) }
        textLinksEmpty.isVisible = places.isEmpty()
    }

    private fun renderPlan() = with(binding.planScreen) {
        val tasks = state.tasks.filter { allDays || it.date == Dates.today() }
        val done = tasks.count { it.done }
        textToday.text = if (allDays) getString(R.string.all_days) else getString(R.string.today) + " · " + Dates.label(Dates.today())
        textProgress.text = getString(R.string.plan_progress, done, tasks.size)
        planProgress.progress = if (tasks.isEmpty()) 0 else done * 100 / tasks.size
        textPlanEmpty.isVisible = tasks.isEmpty()
        taskList.removeAllViews()
        tasks.forEach { task ->
            val row = ItemTaskBinding.inflate(layoutInflater, taskList, false)
            row.textTitle.text = task.title
            row.textTitle.paintFlags = if (task.done) row.textTitle.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG else row.textTitle.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            val place = state.places.find { it.id == task.placeId }
            row.textPlace.text = place?.name ?: if (task.placeLabel.isBlank()) getString(R.string.no_place) else task.placeLabel + " · " + getString(R.string.task_location_missing)
            row.textTime.text = "${task.time} · ${Dates.label(task.date)}"
            row.checkDone.isChecked = task.done
            row.checkDone.setOnCheckedChangeListener { _, checked -> model.mutate(0) { model.dao.setTaskDone(task.id, checked) } }
            row.buttonMore.setOnClickListener { dialogs.taskMenu(task) }
            row.root.setOnClickListener { if (place != null) openPlaceInCatalog(place) else dialogs.taskMenu(task) }
            row.root.alpha = if (task.done) .65f else 1f
            taskList.addView(row.root)
        }
    }

    private fun chooseSection() {
        val sections = state.sections
        val labels = listOf(getString(R.string.all_sections)) + sections.map { it.title }
        MaterialAlertDialogBuilder(this).setTitle(R.string.choose_section)
            .setSingleChoiceItems(labels.toTypedArray(), sections.indexOfFirst { it.id == selectedSectionId } + 1) { dialog, index ->
                selectedSectionId = sections.getOrNull(index - 1)?.id ?: -1L
                preferences.edit().putLong("section", selectedSectionId).apply()
                renderPlaces()
                dialog.dismiss()
            }.setNeutralButton(R.string.section_new) { _, _ -> dialogs.sectionEditor() }
            .setNegativeButton(R.string.cancel, null).show()
    }

    private fun sectionMenu() {
        val section = state.sections.find { it.id == selectedSectionId }
        val actions = mutableListOf(getString(R.string.section_new))
        if (section != null) actions += listOf(getString(R.string.section_rename), getString(R.string.section_delete))
        MaterialAlertDialogBuilder(this).setTitle(section?.title ?: getString(R.string.section_actions))
            .setItems(actions.toTypedArray()) { _, index ->
                when (index) {
                    0 -> dialogs.sectionEditor()
                    1 -> section?.let { dialogs.sectionEditor(it) }
                    2 -> section?.let { dialogs.deleteSection(it) }
                }
            }.setNegativeButton(R.string.cancel, null).show()
    }

    private fun openNote(id: Long) {
        noteReturnTab = tab
        openNoteId = id
        renderReader()
        binding.readerScreen.root.scrollTo(0, 0)
        updateScreens()
    }

    private fun closeNote() { openNoteId = -1L; tab = noteReturnTab; updateScreens() }

    private fun openPlaceInCatalog(place: CampusPlace) {
        selectedSectionId = place.mapId
        preferences.edit().putLong("section", selectedSectionId).apply()
        placeCategory = ""
        binding.placesScreen.editPlaceSearch.text?.clear()
        binding.placesScreen.categoryChips.check(R.id.chipPlaceAll)
        selectTab(R.id.navPlaces)
        renderPlaces()
        binding.placesScreen.root.scrollTo(0, 0)
        dialogs.placeDetails(place)
    }

    private fun selectTab(id: Int) {
        tab = id
        openNoteId = -1L
        binding.navigation.selectedItemId = id
        updateScreens()
    }

    private fun updateScreens() {
        val reading = openNoteId != -1L
        binding.placesScreen.root.isVisible = !reading && tab == R.id.navPlaces
        binding.notesScreen.root.isVisible = !reading && tab == R.id.navNotes
        binding.planScreen.root.isVisible = !reading && tab == R.id.navPlan
        binding.readerScreen.root.isVisible = reading
    }

    private fun message(id: Int) = Snackbar.make(binding.root, id, Snackbar.LENGTH_LONG).setAnchorView(binding.navigation).show()

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("section", selectedSectionId)
        outState.putInt("tab", tab)
        outState.putLong("note", openNoteId)
        outState.putInt("note_return", noteReturnTab)
        outState.putString("place_category", placeCategory)
        outState.putString("note_category", noteCategory)
        outState.putString("place_search", binding.placesScreen.editPlaceSearch.text?.toString())
        outState.putString("search", binding.notesScreen.editSearch.text?.toString())
        outState.putBoolean("all_days", allDays)
        super.onSaveInstanceState(outState)
    }
}
