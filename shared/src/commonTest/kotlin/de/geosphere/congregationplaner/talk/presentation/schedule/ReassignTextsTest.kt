package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_reassign_banner
import congregationplaner.shared.generated.resources.planning_reassigned
import congregationplaner.shared.generated.resources.planning_swap_message
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class ReassignTextsTest {
    private val source = TalkSlot(
        LocalDate(2026, 11, 8),
        LocalTime(17, 30),
        talkNumber = 12,
        talkTitle = "Der Weg zum Glück",
        speakerMemberId = "m1",
        speakerLastName = "Muster",
        speakerFirstName = "Max",
    )
    private val target = TalkSlot(LocalDate(2026, 11, 15), LocalTime(17, 30), talkTitle = "Sondervortrag")

    @Test
    fun `texts name talk speaker and both days`() {
        assertEquals("Nr. 12 – Der Weg zum Glück · Muster, Max", slotAssignmentText(source))
        assertEquals(
            UiText(
                Res.string.planning_reassign_banner,
                listOf("Nr. 12 – Der Weg zum Glück · Muster, Max", source.date),
            ),
            reassignBannerText(source),
        )
        assertEquals(
            UiText(Res.string.planning_swap_message, listOf(target.date, "Sondervortrag", source.date)),
            swapQuestion(source, target),
        )
        assertEquals(
            UiText(Res.string.planning_reassigned, listOf(source.date, target.date)),
            reassignedMessage(source, target),
        )
    }
}
