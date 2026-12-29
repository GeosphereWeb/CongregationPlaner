package de.geosphere.congregationplaner.talk.domain.model

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class RequestProgressTest {
    private val today = LocalDate(2026, 11, 24)
    private val reached = ContactAttempt(LocalDate(2026, 11, 14), ContactKind.CALL, ContactResult.REACHED)
    private val missed = ContactAttempt(LocalDate(2026, 11, 12), ContactKind.CALL, ContactResult.NOT_REACHED)

    private fun open(vararg attempts: ContactAttempt, withSlot: Boolean) = OpenRequest(
        SpeakerRequest("r", LocalDate(2026, 11, 10), contactAttempts = attempts.toList(), speakerLastName = "Huber"),
        if (withSlot) {
            TalkSlot(
                LocalDate(2026, 12, 6),
                LocalTime(10, 0),
                speakerLastName = "Huber",
                requestId = "r",
            )
        } else {
            null
        },
        needsFollowUp = false,
        datePassed = false,
    )

    private fun StepState.text() = "${step.name}${if (done) "+" else ""}"

    @Test
    fun `steps keep the base order when contacted first`() {
        val open = open(reached, withSlot = false)
        assertEquals(listOf("CONTACTED+", "DATE_ASSIGNED", "CONFIRMED"), open.steps().map { it.text() })
        assertEquals(RequestStep.DATE_ASSIGNED, open.openStep)
    }

    @Test
    fun `a skipped contact moves behind the assigned date`() {
        val open = open(missed, withSlot = true)
        assertEquals(listOf("DATE_ASSIGNED+", "CONTACTED", "CONFIRMED"), open.steps().map { it.text() })
        assertEquals(RequestStep.CONTACTED, open.openStep)
    }

    @Test
    fun `both done keep the base order`() {
        val open = open(reached, withSlot = true)
        assertEquals(listOf("CONTACTED+", "DATE_ASSIGNED+", "CONFIRMED"), open.steps().map { it.text() })
        assertEquals(RequestStep.CONFIRMED, open.openStep)
    }

    @Test
    fun `nothing done opens contact`() {
        val open = open(withSlot = false)
        assertEquals(listOf("CONTACTED", "DATE_ASSIGNED", "CONFIRMED"), open.steps().map { it.text() })
        assertEquals(RequestStep.CONTACTED, open.openStep)
    }

    @Test
    fun `filters and counts follow the open step`() {
        val contact = open(missed, withSlot = false)
        val date = open(reached, withSlot = false)
        val confirm = open(reached, withSlot = true)
        val items = listOf(contact, date, confirm)
        assertEquals(
            mapOf(
                RequestFilter.ALL to 3,
                RequestFilter.CONTACT to 1,
                RequestFilter.DATE to 1,
                RequestFilter.CONFIRM to 1,
                RequestFilter.DEFERRED to 0,
            ),
            filterCounts(items),
        )
        assertEquals(listOf(date), items.filter { RequestFilter.DATE.matches(it) })
        assertEquals(listOf(confirm), items.filter { RequestFilter.CONFIRM.matches(it) })
        assertEquals(items, items.filter { RequestFilter.ALL.matches(it) })
    }

    @Test
    fun `openRequestsOf marks due reminders`() {
        val due = SpeakerRequest("a", today, speakerLastName = "A", remindOn = LocalDate(2026, 11, 23))
        val later = SpeakerRequest("b", today, speakerLastName = "B", remindOn = LocalDate(2026, 11, 25))
        val open = openRequestsOf(listOf(due, later), emptyList(), today).associateBy { it.request.id }
        assertTrue(open.getValue("a").reminderDue)
        assertFalse(open.getValue("b").reminderDue)
    }

    @Test
    fun `only done steps before the confirmation can be reverted`() {
        val both = open(reached, withSlot = true)
        assertTrue(both.canRevert(RequestStep.CONTACTED))
        assertTrue(both.canRevert(RequestStep.DATE_ASSIGNED))
        assertFalse(both.canRevert(RequestStep.CONFIRMED))
        assertFalse(open(missed, withSlot = false).canRevert(RequestStep.CONTACTED))
        assertFalse(open(reached, withSlot = false).canRevert(RequestStep.DATE_ASSIGNED))
    }
}
