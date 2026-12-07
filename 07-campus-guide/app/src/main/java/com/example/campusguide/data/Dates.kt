package com.example.campusguide.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Dates {
    fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(Date())
    fun label(date: String): String {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(date) ?: return date
        return SimpleDateFormat("d MMMM", Locale.forLanguageTag("ru")).format(parsed)
    }
    fun validTime(time: String): Boolean = Regex("(?:[01]\\d|2[0-3]):[0-5]\\d").matches(time)
}
