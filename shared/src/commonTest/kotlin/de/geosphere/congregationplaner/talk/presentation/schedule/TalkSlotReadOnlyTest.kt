package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_no_talk
import congregationplaner.shared.generated.resources.planning_ro_cancelled
import congregationplaner.shared.generated.resources.planning_ro_chairman
import congregationplaner.shared.generated.resources.planning_ro_event
import congregationplaner.shared.generated.resources.planning_ro_note
import congregationplaner.shared.generated.resources.planning_ro_speaker
import congregationplaner.shared.generated.resources.planning_ro_talk
import congregationplaner.shared.generated.resources.planning_ro_time
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TalkSlotReadOnlyTest {
    private val empty = TalkSlot(LocalDate(2026, 11, 8), LocalTime(17, 30))
    private val planned = empty.copy(
        talkNumber = 12,
        talkTitle = "Titel",
        speakerMemberId = "m1",
        speakerLastName = "Muster",
        speakerFirstName = "Max",
        chairmanMemberId = "m2",
        chairmanLastName = "Beispiel",
        chairmanFirstName = "Tim",
        weekEventName = "Besuch",
        note = "Unterlagen",
    )

    private fun lines(slot: TalkSlot) = slotReadOnlyLines(slot, "eigene Versammlung", "Redner noch offen")

    @Test
    fun `an empty slot shows time and open talk and speaker`() {
        assertEquals(
            listOf(
                UiText(Res.string.planning_ro_time, listOf("17:30")),
                UiText(Res.string.planning_no_talk),
                UiText(Res.string.planning_ro_speaker, listOf("Redner noch offen")),
            ),
            lines(empty),
        )
    }

    @Test
    fun `a planned slot shows every detail`() {
        assertEquals(
            listOf(
                UiText(Res.string.planning_ro_event, listOf("Besuch")),
                UiText(Res.string.planning_ro_time, listOf("17:30")),
                UiText(Res.string.planning_ro_talk, listOf("Nr. 12 – Titel")),
                UiText(Res.string.planning_ro_speaker, listOf("Muster, Max · eigene Versammlung")),
                UiText(Res.string.planning_ro_chairman, listOf("Beispiel, Tim")),
                UiText(Res.string.planning_ro_note, listOf("Unterlagen")),
            ),
            lines(planned),
        )
    }

    @Test
    fun `a cancelled talk hides the speaker line`() {
        assertEquals(
            listOf(UiText(Res.string.planning_ro_time, listOf("17:30")), UiText(Res.string.planning_ro_cancelled)),
            lines(empty.copy(talkCancelled = true)),
        )
    }

    @Test
    fun `informed is possible only for a held talk with a speaker`() {
        assertTrue(planned.canBeInformed)
        assertFalse(empty.canBeInformed)
        assertFalse(planned.copy(talkCancelled = true).canBeInformed)
        assertFalse(planned.copy(speakerMemberId = null, speakerLastName = null, speakerFirstName = null).canBeInformed)
        // Without the member id the name is a speaker entered freely, who can be informed as well.
        assertTrue(planned.copy(speakerMemberId = null).canBeInformed)
    }
}
