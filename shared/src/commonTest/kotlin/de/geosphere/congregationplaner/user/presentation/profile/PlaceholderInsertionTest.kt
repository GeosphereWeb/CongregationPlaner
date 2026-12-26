package de.geosphere.congregationplaner.user.presentation.profile

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import de.geosphere.congregationplaner.user.domain.model.MessagePlaceholder
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class PlaceholderInsertionTest {
    @Test
    fun insertsAtTheCursorAndPutsTheCursorBehindIt() {
        val value = TextFieldValue("Hallo , bis bald", TextRange(6))

        val result = value.withPlaceholder("{Vorname}")

        assertEquals("Hallo {Vorname}, bis bald", result.text)
        assertEquals(TextRange(15), result.selection)
    }

    @Test
    fun replacesTheSelectedText() {
        val value = TextFieldValue("am DATUM um 10 Uhr", TextRange(3, 8))

        val result = value.withPlaceholder("{Datum}")

        assertEquals("am {Datum} um 10 Uhr", result.text)
        assertEquals(TextRange(10), result.selection)
    }

    @Test
    fun replacesASelectionMadeBackwards() {
        val value = TextFieldValue("am DATUM", TextRange(8, 3))

        assertEquals("am {Datum}", value.withPlaceholder("{Datum}").text)
    }

    @Test
    fun keepsTheCursorWhenTheTextIsUnchanged() {
        val value = TextFieldValue("Hallo", TextRange(2))

        assertSame(value, value.syncedWith("Hallo"))
    }

    @Test
    fun takesOverTextChangedElsewhereAndKeepsTheCursorInside() {
        val value = TextFieldValue("Hallo Welt", TextRange(10))

        val result = value.syncedWith("Hallo")

        assertEquals("Hallo", result.text)
        assertEquals(TextRange(5), result.selection)
    }

    @Test
    fun helpTextListsEveryPlaceholderOnItsOwnLine() {
        val lines = placeholderHelpText(MessagePlaceholder.entries.map { it.name }).lines()

        assertEquals(MessagePlaceholder.entries.size, lines.size)
        assertEquals(
            "${MessagePlaceholder.entries.first().key} – ${MessagePlaceholder.entries.first().name}",
            lines.first(),
        )
    }
}
