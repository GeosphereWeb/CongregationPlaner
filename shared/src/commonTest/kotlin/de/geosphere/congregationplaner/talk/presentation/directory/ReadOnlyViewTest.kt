package de.geosphere.congregationplaner.talk.presentation.directory

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_circuit
import congregationplaner.shared.generated.resources.directory_circuit_line
import congregationplaner.shared.generated.resources.directory_congregation
import congregationplaner.shared.generated.resources.directory_congregation_line
import congregationplaner.shared.generated.resources.directory_email_line
import congregationplaner.shared.generated.resources.directory_excluded
import congregationplaner.shared.generated.resources.directory_landline_line
import congregationplaner.shared.generated.resources.directory_mobile_line
import congregationplaner.shared.generated.resources.directory_speaker
import congregationplaner.shared.generated.resources.directory_talks_line
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ReadOnlyViewTest {
    private val north = ExternalCircuit("c1", "Nord")
    private val altdorf = ExternalCongregation("g1", "c1", "Altdorf")
    private val directory = ExternalDirectory(listOf(north), listOf(altdorf), emptyList())

    @Test
    fun `a circuit shows its name`() {
        assertEquals(
            ReadOnlyView(UiText(Res.string.directory_circuit), listOf(UiText(Res.string.raw_text, listOf("Nord")))),
            readOnlyView(ExternalDirectoryEditor.Circuit(north, north), directory),
        )
    }

    @Test
    fun `a congregation shows its circuit`() {
        assertEquals(
            ReadOnlyView(
                UiText(Res.string.directory_congregation),
                listOf(
                    UiText(Res.string.raw_text, listOf("Altdorf")),
                    UiText(Res.string.directory_circuit_line, listOf("Nord")),
                ),
            ),
            readOnlyView(ExternalDirectoryEditor.Congregation(altdorf, altdorf), directory),
        )
    }

    @Test
    fun `speaker view carries the saved contact`() {
        val saved = VisitingSpeaker("s1", "g1", "Berg", mobilePhone = "0170 1234567", email = "lea@example.org")
        val edited = saved.copy(email = "neu@example.org")

        val view = readOnlyView(ExternalDirectoryEditor.Speaker(edited, "", saved), directory)

        assertEquals("mailto:lea@example.org", view.contact?.mailUri)
        assertEquals("tel:+491701234567", view.contact?.mobileCallUri)
        assertNull(readOnlyView(ExternalDirectoryEditor.Circuit(north, north), directory).contact)
    }

    @Test
    fun `a speaker shows every filled detail`() {
        val speaker = VisitingSpeaker(
            id = "s1",
            congregationId = "g1",
            lastName = "Berg",
            mobilePhone = "0170 1",
            landlinePhone = "08092 2",
            email = "lea@example.org",
        )

        val view = readOnlyView(ExternalDirectoryEditor.Speaker(speaker, "", speaker), directory)

        assertEquals(
            listOf(
                UiText(Res.string.raw_text, listOf("Berg")),
                UiText(Res.string.directory_congregation_line, listOf("Altdorf")),
                UiText(Res.string.directory_mobile_line, listOf("0170 1")),
                UiText(Res.string.directory_landline_line, listOf("08092 2")),
                UiText(Res.string.directory_email_line, listOf("lea@example.org")),
            ),
            view.lines,
        )
    }

    @Test
    fun `a speaker without details and congregation shows only the name`() {
        val speaker = VisitingSpeaker(id = "s1", congregationId = "unknown", lastName = "Berg")

        val view = readOnlyView(ExternalDirectoryEditor.Speaker(speaker, "", speaker), directory)

        assertEquals(listOf(UiText(Res.string.raw_text, listOf("Berg"))), view.lines)
    }

    @Test
    fun `a speaker shows only the filled details and never the rating`() {
        val speaker = VisitingSpeaker(
            id = "s1",
            congregationId = "g1",
            lastName = "Berg",
            firstName = "Lea",
            mobilePhone = "0170 1",
            talkNumbers = listOf(12, 45),
            ranking = 3,
        )

        val view = readOnlyView(ExternalDirectoryEditor.Speaker(speaker, "12, 45", speaker), directory)

        assertEquals(UiText(Res.string.directory_speaker), view.title)
        assertEquals(
            // The rating is the planner's own judgement; the read-only view (talk helpers) never shows it.
            listOf(
                UiText(Res.string.raw_text, listOf("Berg, Lea")),
                UiText(Res.string.directory_congregation_line, listOf("Altdorf")),
                UiText(Res.string.directory_mobile_line, listOf("0170 1")),
                UiText(Res.string.directory_talks_line, listOf("12, 45")),
            ),
            view.lines,
        )
    }

    @Test
    fun `an excluded speaker says so`() {
        val speaker = VisitingSpeaker(id = "s1", congregationId = "g1", lastName = "Berg", excludedFromPlanning = true)

        val view = readOnlyView(ExternalDirectoryEditor.Speaker(speaker, "", speaker), directory)

        assertEquals(
            listOf(
                UiText(Res.string.raw_text, listOf("Berg")),
                UiText(Res.string.directory_congregation_line, listOf("Altdorf")),
                UiText(Res.string.directory_excluded),
            ),
            view.lines,
        )
    }
}
