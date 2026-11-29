package me.calebjones.spacelaunchnow.ui.testing

import java.lang.reflect.Modifier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TestTagsTest {

    private val values: List<Pair<String, String>> =
        TestTags::class.java.declaredFields
            .filter { Modifier.isStatic(it.modifiers) && it.type == String::class.java }
            .map { it.isAccessible = true; it.name to it.get(null) as String }

    @Test
    fun constantsExist() {
        assertTrue(values.size > 50, "expected the TestTags constants, found ${values.size}")
    }

    @Test
    fun valuesAreUnique() {
        val duplicates = values.groupBy { it.second }.filterValues { it.size > 1 }
        assertTrue(duplicates.isEmpty(), "duplicate tag values: $duplicates")
    }

    @Test
    fun valuesAreNonBlankSnakeCase() {
        val snake = Regex("^[a-z][a-z0-9]*(_[a-z0-9]+)*$")
        val bad = values.filter { !snake.matches(it.second) }
        assertTrue(bad.isEmpty(), "tags not in snake_case: $bad")
    }

    @Test
    fun dynamicHelpersAreStable() {
        assertEquals("settings_notifications_agency_44", TestTags.settingsNotificationsAgency(44))
        assertEquals("settings_notifications_location_7", TestTags.settingsNotificationsLocation(7))
    }
}
