package com.example.campusguide

import android.app.Application
import android.database.sqlite.SQLiteException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.campusguide.data.CampusDatabase
import com.example.campusguide.data.CampusRepository
import com.example.campusguide.data.CampusState
import java.io.IOException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class CampusViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CampusRepository(CampusDatabase.get(application))
    val dao get() = repository.dao
    private val mutableState = MutableStateFlow(CampusState())
    val state = mutableState.asStateFlow()
    private val notices = Channel<Int>(Channel.BUFFERED)
    val messages = notices.receiveAsFlow()
    private var loading: Job? = null

    init { load() }

    fun load() {
        loading?.cancel()
        loading = viewModelScope.launch {
            mutableState.value = CampusState()
            try {
                repository.seed()
                repository.state.collect { mutableState.value = it }
            } catch (_: SQLiteException) {
                mutableState.value = CampusState(error = true)
            }
        }
    }

    fun mutate(message: Int = R.string.saved, operation: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operation()
                if (message != 0) notices.send(message)
            } catch (_: SQLiteException) {
                notices.send(R.string.operation_error)
            } catch (_: IOException) {
                notices.send(R.string.operation_error)
            }
        }
    }
}
