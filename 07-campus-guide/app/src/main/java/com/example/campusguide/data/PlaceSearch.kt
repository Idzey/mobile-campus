package com.example.campusguide.data

import java.util.Locale

object PlaceSearch {
    fun filter(
        places: List<CampusPlace>, sections: List<CampusSection>, sectionId: Long,
        category: String, query: String
    ): List<CampusPlace> {
        val sectionNames = sections.associate { it.id to it.title }
        val words = normalize(query).split(Regex("\\s+")).filter { it.isNotBlank() }
        return places.filter { place ->
            (sectionId == -1L || place.mapId == sectionId) &&
                (category.isBlank() || place.category == category) &&
                words.all { word ->
                    word in normalize("${place.name} ${place.description} ${place.category} ${sectionNames[place.mapId].orEmpty()}")
                }
        }
    }

    private fun normalize(text: String) = text.lowercase(Locale.ROOT).replace('ё', 'е').trim()
}
