package de.geosphere.congregationplaner.talk.presentation.directory

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_congregation_count
import congregationplaner.shared.generated.resources.directory_congregation_count_one
import congregationplaner.shared.generated.resources.directory_speaker_count
import congregationplaner.shared.generated.resources.directory_speaker_count_one
import congregationplaner.shared.generated.resources.filter_all_circuits
import congregationplaner.shared.generated.resources.filter_all_congregations
import congregationplaner.shared.generated.resources.filter_congregations_chosen
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import kotlin.test.Test
import kotlin.test.assertEquals

class ExternalDirectoryLabelsTest {
    private val north = ExternalCongregation("n", "c1", "Nord")
    private val south = ExternalCongregation("s", "c2", "Süd")
    private val directory = ExternalDirectory(
        circuits = listOf(ExternalCircuit("c1", "609a"), ExternalCircuit("c2", "610b")),
        congregations = listOf(north, south),
        speakers = listOf(
            VisitingSpeaker("1", "n", "Muster", "Max"),
            VisitingSpeaker("2", "n", "Berg"),
            VisitingSpeaker("3", "s", "Lind", "Eva"),
        ),
    )

    @Test
    fun `the congregation count uses the singular for one`() {
        assertEquals(UiText(Res.string.directory_congregation_count, listOf(0)), congregationCountLabel(0))
        assertEquals(UiText(Res.string.directory_congregation_count_one), congregationCountLabel(1))
        assertEquals(UiText(Res.string.directory_congregation_count, listOf(2)), congregationCountLabel(2))
        assertEquals(UiText(Res.string.directory_speaker_count, listOf(2)), speakerCountLabel(2))
        assertEquals(UiText(Res.string.directory_speaker_count_one), speakerCountLabel(1))
    }

    @Test
    fun `congregations and speakers are listed under their parent`() {
        assertEquals(listOf(north), directory.congregationsIn("c1"))
        assertEquals(listOf("1", "2"), directory.speakersIn("n").map { it.id })
        assertEquals(emptyList(), directory.speakersIn("unknown"))
    }

    @Test
    fun `speaker names leave out a missing first name`() {
        assertEquals("Muster, Max", directory.speakers[0].displayName())
        assertEquals("Berg", directory.speakers[1].displayName())
    }

    @Test
    fun `congregations are labelled with their circuit`() {
        assertEquals("Nord (609a)", directory.congregationLabel(north))
        assertEquals("Süd (610b)", directory.congregationLabel("s"))
        assertEquals("", directory.congregationLabel("unknown"))
        assertEquals("", directory.circuitName("unknown"))
    }

    @Test
    fun `filter summaries name the choice or count it`() {
        assertEquals(UiText(Res.string.filter_all_circuits), directory.circuitFilterSummary(DirectoryFilter()))
        assertEquals(
            UiText(Res.string.filter_all_congregations),
            directory.congregationFilterSummary(DirectoryFilter()),
        )

        val filter = DirectoryFilter(circuitIds = setOf("c1"), congregationIds = setOf("n", "s"))
        assertEquals(UiText(Res.string.raw_text, listOf("609a")), directory.circuitFilterSummary(filter))
        // With a selected circuit only its congregations count.
        assertEquals(UiText(Res.string.raw_text, listOf("Nord")), directory.congregationFilterSummary(filter))
        assertEquals(
            UiText(Res.string.filter_congregations_chosen, listOf(2)),
            directory.congregationFilterSummary(DirectoryFilter(congregationIds = setOf("n", "s"))),
        )
    }
}
