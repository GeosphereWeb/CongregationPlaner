package de.geosphere.congregationplaner.presentation.navigation

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import kotlin.test.Test
import kotlin.test.assertEquals

class AreaHeaderTest {
    private val congregation = SelectedCongregation(
        ref = CongregationRef("emea", "europe", "central", "de", "609a", "berlin-mitte"),
        name = "Berlin-Mitte",
    )

    @Test
    fun `home header shows the congregation in capitals`() {
        val header = homeHeader(congregation, "Sonntag, 1. November", "Diese Woche")
        assertEquals(AreaHeader("BERLIN-MITTE", listOf("Sonntag, 1. November"), "Diese Woche"), header)
    }

    @Test
    fun `congregation header shows circuit and name`() {
        assertEquals(
            AreaHeader("KREIS 609a", listOf("Versammlung"), "Berlin-Mitte"),
            congregationHeader(congregation, "Versammlung", "KREIS 609a"),
        )
    }

    @Test
    fun `global admin without congregation gets empty lines`() {
        assertEquals("", homeHeader(null, "Sonntag, 1. November", "Diese Woche").stepLabel)
        assertEquals(AreaHeader("", listOf("Versammlung"), ""), congregationHeader(null, "Versammlung", ""))
    }

    @Test
    fun `global header has no previous line`() {
        assertEquals(
            AreaHeader("GLOBAL", emptyList(), "Globale Verwaltung"),
            globalHeader("Globale Verwaltung", "GLOBAL"),
        )
    }
}
