package com.example.internalstorage

import android.content.Context

class NoteStorage(private val context: Context) {
    val file get() = context.getFileStreamPath(FILE_NAME)

    fun write(text: String) {
        context.openFileOutput(FILE_NAME, Context.MODE_PRIVATE).use { output ->
            output.write(text.toByteArray(Charsets.UTF_8))
        }
    }

    fun read(): String = context.openFileInput(FILE_NAME)
        .bufferedReader(Charsets.UTF_8).use { it.readText() }

    companion object {
        const val FILE_NAME = "notes.txt"
    }
}
