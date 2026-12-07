package com.example.campusguide.ui

import com.example.campusguide.R

object Categories {
    val places = listOf("Учёба", "Сервисы", "Отдых")
    val notes = places + "Личное"
    fun icon(category: String) = when (category) {
        "Учёба" -> R.drawable.ic_study
        "Сервисы" -> R.drawable.ic_services
        "Отдых" -> R.drawable.ic_leisure
        else -> R.drawable.ic_book
    }
    fun color(category: String) = when (category) {
        "Учёба" -> R.color.study
        "Сервисы" -> R.color.services
        "Отдых" -> R.color.leisure
        else -> R.color.primary
    }
}
