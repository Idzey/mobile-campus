package com.example.campusguide

import com.example.campusguide.data.CampusPlace
import com.example.campusguide.data.CampusSection
import com.example.campusguide.data.Dates
import com.example.campusguide.data.PlaceSearch
import org.junit.Assert.*
import org.junit.Test

class PlaceSearchTest {
    private val sections = listOf(
        CampusSection(1, "Главный кампус", "Сервисы"),
        CampusSection(2, "Корпус А · 1 этаж", "Аудитории")
    )
    private val places = listOf(
        CampusPlace(id = 1, mapId = 1, name = "Библиотека", category = "Сервисы", description = "Читальный зал"),
        CampusPlace(id = 2, mapId = 1, name = "Кофейня", category = "Отдых", description = "Кофе и встречи"),
        CampusPlace(id = 3, mapId = 2, name = "Аудитория А-101", category = "Учёба", description = "Проектор, HDMI")
    )

    @Test fun allSectionsPreserveAllPlacesAndTheirOrder() {
        assertEquals(places, PlaceSearch.filter(places, sections, -1, "", "  "))
    }

    @Test fun searchMatchesDescriptionIgnoringCase() {
        assertEquals(listOf(places[2]), PlaceSearch.filter(places, sections, -1, "", "hDmI"))
        assertEquals(listOf(places[0]), PlaceSearch.filter(places, sections, -1, "", "читальный"))
    }

    @Test fun searchUsesSectionNameAndTreatsYoAsYe() {
        assertEquals(listOf(places[2]), PlaceSearch.filter(places, sections, -1, "", "УЧЕБА  1 этаж"))
    }

    @Test fun sectionCategoryAndQueryAreAppliedTogether() {
        assertTrue(PlaceSearch.filter(places, sections, 1, "Учёба", "").isEmpty())
        assertEquals(listOf(places[2]), PlaceSearch.filter(places, sections, 2, "Учёба", "101"))
        assertTrue(PlaceSearch.filter(places, sections, -1, "", "нет такого места").isEmpty())
    }

    @Test fun taskTimeValidationRejectsInvalidHoursAndMinutes() {
        assertTrue(Dates.validTime("00:00"))
        assertTrue(Dates.validTime("23:59"))
        listOf("24:00", "12:60", "9:30", "10-00", "", "10:00x").forEach { assertFalse(it, Dates.validTime(it)) }
    }
}
