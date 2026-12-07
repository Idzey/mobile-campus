package com.example.roomrelations

import android.database.sqlite.SQLiteException
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.example.roomrelations.data.CampusDatabase
import com.example.roomrelations.data.Course
import com.example.roomrelations.data.Enrollment
import com.example.roomrelations.data.Student
import com.example.roomrelations.data.StudentDetails
import com.example.roomrelations.databinding.ActivityMainBinding
import com.google.android.material.snackbar.Snackbar
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val dao by lazy { CampusDatabase.getInstance(this).campusDao() }
    private var students = emptyList<StudentDetails>()
    private var courses = emptyList<Course>()
    private var selectedStudentId = -1L
    private var selectedCourseId = -1L
    private var busy = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime())
            view.setPadding(bars.left, bars.top, bars.right, maxOf(bars.bottom, ime.bottom))
            insets
        }
        selectedStudentId = savedInstanceState?.getLong("student", -1L) ?: -1L
        selectedCourseId = savedInstanceState?.getLong("course", -1L) ?: -1L
        binding.spinnerStudent.onItemSelectedListener = selectionListener { position ->
            selectedStudentId = students.getOrNull(position)?.student?.studentId ?: -1L
            renderOneToMany()
        }
        binding.spinnerCourse.onItemSelectedListener = selectionListener { position ->
            selectedCourseId = courses.getOrNull(position)?.courseId ?: -1L
        }
        binding.buttonDemo.setOnClickListener {
            mutate { dao.addDemoData(); message(R.string.demo_added) }
        }
        binding.buttonAddStudent.setOnClickListener { addStudent() }
        binding.buttonAddCourse.setOnClickListener { addCourse() }
        binding.buttonEnroll.setOnClickListener { changeEnrollment(enroll = true) }
        binding.buttonUnenroll.setOnClickListener { changeEnrollment(enroll = false) }
        updateButtons()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                combine(dao.observeStudentDetails(), dao.observeCourses()) { details, allCourses ->
                    details to allCourses
                }.catch { error ->
                    if (error is SQLiteException) message(R.string.db_error) else throw error
                }.collect { (details, allCourses) ->
                    students = details
                    courses = allCourses
                    render()
                }
            }
        }
    }

    private fun addStudent() {
        val name = binding.editStudent.text?.toString()?.trim().orEmpty()
        binding.inputStudent.error = if (name.isBlank()) getString(R.string.empty_name) else null
        if (name.isBlank()) return
        mutate {
            val id = dao.insertStudent(Student(name = name))
            if (id == -1L) message(R.string.duplicate_student) else {
                selectedStudentId = id
                binding.editStudent.text?.clear()
                message(R.string.student_added)
            }
        }
    }

    private fun addCourse() {
        val title = binding.editCourse.text?.toString()?.trim().orEmpty()
        binding.inputCourse.error = if (title.isBlank()) getString(R.string.empty_name) else null
        if (title.isBlank()) return
        mutate {
            val id = dao.insertCourse(Course(title = title))
            if (id == -1L) message(R.string.duplicate_course) else {
                selectedCourseId = id
                binding.editCourse.text?.clear()
                message(R.string.course_added)
            }
        }
    }

    private fun changeEnrollment(enroll: Boolean) {
        val studentId = selectedStudentId
        val courseId = selectedCourseId
        if (studentId == -1L || courseId == -1L) { message(R.string.select_both); return }
        mutate {
            if (enroll) {
                val inserted = dao.enroll(Enrollment(studentId, courseId))
                message(if (inserted == -1L) R.string.duplicate_enrollment else R.string.enrolled)
            } else {
                val deleted = dao.unenroll(studentId, courseId)
                message(if (deleted == 0) R.string.missing_enrollment else R.string.unenrolled)
            }
        }
    }

    private fun mutate(action: suspend () -> Unit) {
        if (busy) return
        lifecycleScope.launch {
            busy = true
            updateButtons()
            try {
                action()
            } catch (_: SQLiteException) {
                message(R.string.db_error)
            } finally {
                busy = false
                updateButtons()
            }
        }
    }

    private fun render() {
        binding.textSummary.text = getString(R.string.summary, students.size, courses.size, students.sumOf { it.enrollments.size })
        val studentIndex = students.indexOfFirst { it.student.studentId == selectedStudentId }.coerceAtLeast(0)
        val courseIndex = courses.indexOfFirst { it.courseId == selectedCourseId }.coerceAtLeast(0)
        selectedStudentId = students.getOrNull(studentIndex)?.student?.studentId ?: -1L
        selectedCourseId = courses.getOrNull(courseIndex)?.courseId ?: -1L
        setOptions(binding.spinnerStudent, students.map { it.student.name }, studentIndex)
        setOptions(binding.spinnerCourse, courses.map { it.title }, courseIndex)
        renderOneToMany()
        binding.textManyToMany.text = students.joinToString("\n\n") { details ->
            getString(R.string.student_courses, details.student.name,
                details.courses.sortedBy { it.courseId }.joinToString { it.title }.ifEmpty { getString(R.string.no_courses) })
        }.ifEmpty { getString(R.string.many_empty) }
        binding.textReverse.text = courses.joinToString("\n\n") { course ->
            val names = students.filter { details -> details.courses.any { it.courseId == course.courseId } }
                .joinToString { it.student.name }.ifEmpty { getString(R.string.no_students) }
            getString(R.string.course_students, course.title, names)
        }.ifEmpty { getString(R.string.many_empty) }
        updateButtons()
    }

    private fun renderOneToMany() {
        val details = students.find { it.student.studentId == selectedStudentId }
        binding.textOneToMany.text = if (details == null) getString(R.string.one_empty) else {
            val header = getString(R.string.one_header, details.student.name, details.enrollments.size)
            val rows = details.enrollments.sortedBy { it.courseId }.joinToString("\n\n") { enrollment ->
                val title = details.courses.find { it.courseId == enrollment.courseId }?.title.orEmpty()
                val date = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(enrollment.enrolledAt))
                getString(R.string.enrollment_row, enrollment.studentId, enrollment.courseId, title, date)
            }.ifEmpty { getString(R.string.no_enrollments) }
            "$header\n\n$rows"
        }
    }

    private fun setOptions(spinner: Spinner, labels: List<String>, position: Int) {
        val oldLabels = (0 until (spinner.adapter?.count ?: 0)).map { spinner.adapter.getItem(it).toString() }
        if (labels != oldLabels) {
            spinner.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, labels).apply {
                setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            }
        }
        if (labels.isNotEmpty()) spinner.setSelection(position)
    }

    private fun updateButtons() {
        binding.buttonDemo.isEnabled = !busy
        binding.buttonAddStudent.isEnabled = !busy
        binding.buttonAddCourse.isEnabled = !busy
        val canEnroll = !busy && students.isNotEmpty() && courses.isNotEmpty()
        binding.buttonEnroll.isEnabled = canEnroll
        binding.buttonUnenroll.isEnabled = canEnroll
    }

    private fun selectionListener(onSelected: (Int) -> Unit) = object : AdapterView.OnItemSelectedListener {
        override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) = onSelected(position)
        override fun onNothingSelected(parent: AdapterView<*>?) = Unit
    }

    private fun message(id: Int) = Snackbar.make(binding.root, id, Snackbar.LENGTH_LONG).show()

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putLong("student", selectedStudentId)
        outState.putLong("course", selectedCourseId)
        super.onSaveInstanceState(outState)
    }
}
