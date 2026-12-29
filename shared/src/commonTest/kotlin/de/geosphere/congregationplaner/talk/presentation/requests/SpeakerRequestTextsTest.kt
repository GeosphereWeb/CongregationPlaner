package de.geosphere.congregationplaner.talk.presentation.requests

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.contact_kind_call
import congregationplaner.shared.generated.resources.contact_result_not_reached_inline
import congregationplaner.shared.generated.resources.raw_text
import congregationplaner.shared.generated.resources.request_accepted_for
import congregationplaner.shared.generated.resources.request_day_short
import congregationplaner.shared.generated.resources.request_decline_question
import congregationplaner.shared.generated.resources.request_decline_question_day
import congregationplaner.shared.generated.resources.request_deferred_since
import congregationplaner.shared.generated.resources.request_remind_on_date
import congregationplaner.shared.generated.resources.request_revert_contacted
import congregationplaner.shared.generated.resources.request_revert_date
import congregationplaner.shared.generated.resources.request_revert_title
import congregationplaner.shared.generated.resources.request_since
import congregationplaner.shared.generated.resources.request_step_attempts
import congregationplaner.shared.generated.resources.request_step_confirmed
import congregationplaner.shared.generated.resources.request_step_contacted
import congregationplaner.shared.generated.resources.request_step_date
import congregationplaner.shared.generated.resources.request_step_day
import congregationplaner.shared.generated.resources.request_step_one_attempt
import congregationplaner.shared.generated.resources.request_step_open
import congregationplaner.shared.generated.resources.request_step_reached
import congregationplaner.shared.generated.resources.request_three_parts
import congregationplaner.shared.generated.resources.request_two_parts
import congregationplaner.shared.generated.resources.request_undo_contacted
import congregationplaner.shared.generated.resources.request_undo_date
import de.geosphere.congregationplaner.presentation.text.ShortWeekday
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.StepState
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.assignableSlots
import de.geosphere.congregationplaner.ui.list.CardHighlight
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource
import kotlin.test.Test
import kotlin.test.assertEquals

class SpeakerRequestTextsTest {
    private val today = LocalDate(2026, 11, 24)

    private fun day(date: LocalDate, short: String) =
        UiText(Res.string.request_day_short, listOf(ShortWeekday(date), short))

    private val slot = TalkSlot(LocalDate(2026, 12, 6), LocalTime(10, 0), speakerLastName = "Gast", requestId = "r1")
    private val request = SpeakerRequest(
        "r1",
        LocalDate(2026, 11, 10),
        contactAttempts = listOf(ContactAttempt(LocalDate(2026, 11, 12), ContactKind.CALL, ContactResult.NOT_REACHED)),
    )

    @Test
    fun `a draft becomes an undated request`() {
        val draft = TalkSlot(
            today,
            LocalTime(0, 0),
            talkNumber = 12,
            talkTitle = "Zwölf",
            externalSpeakerId = "e1",
            speakerLastName = "Extern",
            speakerFirstName = "Eva",
            speakerCongregation = "Nord",
        )

        assertEquals(
            SpeakerRequest(
                id = "",
                createdOn = today,
                note = "Frühjahr",
                externalSpeakerId = "e1",
                speakerLastName = "Extern",
                speakerFirstName = "Eva",
                speakerCongregation = "Nord",
                talkNumber = 12,
                talkTitle = "Zwölf",
            ),
            requestFromDraft(draft, "Frühjahr", today),
        )
    }

    @Test
    fun `follow up and passed days and due reminders are highlighted`() {
        assertEquals(CardHighlight.Warning, requestHighlight(OpenRequest(request, slot, true, false)))
        assertEquals(CardHighlight.Warning, requestHighlight(OpenRequest(request, slot, false, true)))
        assertEquals(CardHighlight.None, requestHighlight(OpenRequest(request, slot, false, false)))
        assertEquals(
            CardHighlight.Warning,
            requestHighlight(OpenRequest(request, slot, false, false, reminderDue = true)),
        )
        // A reminder not yet due replaces the 7-day follow-up.
        val later = request.copy(remindOn = LocalDate(2026, 12, 1))
        assertEquals(CardHighlight.None, requestHighlight(OpenRequest(later, slot, true, false)))
    }

    @Test
    fun `a focused request is highlighted as info even when it needs follow up`() {
        assertEquals(CardHighlight.Info, requestHighlight(OpenRequest(request, slot, true, true), focused = true))
        assertEquals(CardHighlight.Info, requestHighlight(OpenRequest(request, slot, false, false), focused = true))
    }

    @Test
    fun `steps carry their labels and details`() {
        val reached = ContactAttempt(LocalDate(2026, 12, 15), ContactKind.CALL, ContactResult.REACHED)
        val done =
            OpenRequest(
                request.copy(contactAttempts = listOf(reached)),
                slot.copy(date = LocalDate(2027, 1, 17)),
                false,
                false,
            )
        val contacted = StepState(RequestStep.CONTACTED, done = true)
        val dated = StepState(RequestStep.DATE_ASSIGNED, done = true)
        val confirmed = StepState(RequestStep.CONFIRMED, done = false)

        assertEquals(Res.string.request_step_contacted, stepLabel(RequestStep.CONTACTED))
        assertEquals(Res.string.request_step_date, stepLabel(RequestStep.DATE_ASSIGNED))
        assertEquals(Res.string.request_step_confirmed, stepLabel(RequestStep.CONFIRMED))
        assertEquals(
            UiText(Res.string.request_step_reached, listOf(UiText(Res.string.contact_kind_call), "15.12.")),
            stepDetail(done, contacted),
        )
        assertEquals(
            UiText(Res.string.request_step_day, listOf(ShortWeekday(LocalDate(2027, 1, 17)), "17.01.")),
            stepDetail(done, dated),
        )
        assertEquals(UiText(Res.string.request_step_open), stepDetail(done, confirmed))
    }

    @Test
    fun `open steps show attempts or open`() {
        val two = OpenRequest(
            request.copy(contactAttempts = request.contactAttempts + request.contactAttempts),
            null,
            false,
            false,
        )
        val open = StepState(RequestStep.CONTACTED, done = false)
        assertEquals(UiText(Res.string.request_step_attempts, listOf("2")), stepDetail(two, open))
        assertEquals(
            UiText(Res.string.request_step_one_attempt),
            stepDetail(OpenRequest(request, null, false, false), open),
        )
        val none = OpenRequest(request.copy(contactAttempts = emptyList()), null, false, false)
        assertEquals(UiText(Res.string.request_step_open), stepDetail(none, open))
        assertEquals(
            UiText(Res.string.request_step_open),
            stepDetail(none, StepState(RequestStep.DATE_ASSIGNED, done = false)),
        )
        // CONFIRMED only shows "offen" while it is the open step.
        assertEquals(null, stepDetail(none, StepState(RequestStep.CONFIRMED, done = false)))
    }

    @Test
    fun `subtitle and attempt line and accepted text`() {
        val withCongregation = OpenRequest(request.copy(speakerCongregation = "Bad Wiessee"), null, false, false)
        val since = UiText(Res.string.request_since, listOf("10.11."))
        fun parts(vararg values: Any) = UiText(Res.string.request_two_parts, values.toList())
        assertEquals(parts("Bad Wiessee", since), requestSubtitle(withCongregation))
        assertEquals(since, requestSubtitle(OpenRequest(request, null, false, false)))
        assertEquals(
            parts("Holzkirchen", since),
            requestSubtitle(OpenRequest(request, slot.copy(speakerCongregation = "Holzkirchen"), false, false)),
        )
        assertEquals(
            UiText(
                Res.string.request_three_parts,
                listOf(
                    "15.12.",
                    UiText(Res.string.contact_kind_call),
                    UiText(Res.string.contact_result_not_reached_inline),
                ),
            ),
            attemptLine(ContactAttempt(LocalDate(2026, 12, 15), ContactKind.CALL, ContactResult.NOT_REACHED)),
        )
        val huber = slot.copy(
            date = LocalDate(2027, 1, 17),
            speakerMemberId = "m1",
            speakerLastName = "Huber",
            speakerFirstName = "Stefan",
        )
        assertEquals(
            UiText(Res.string.request_accepted_for, listOf("Huber, Stefan", day(LocalDate(2027, 1, 17), "17.01."))),
            acceptedText(OpenRequest(request, huber, false, false)),
        )
    }

    @Test
    fun `the button of the open step is the primary one`() {
        val reached = request.copy(
            contactAttempts = listOf(ContactAttempt(today, ContactKind.CALL, ContactResult.REACHED)),
        )
        assertEquals(RequestAction.CONTACT, primaryAction(OpenRequest(request, null, false, false)))
        // Skipped contact: contacting stays primary although a day is assigned.
        assertEquals(RequestAction.CONTACT, primaryAction(OpenRequest(request, slot, false, false)))
        assertEquals(RequestAction.ASSIGN, primaryAction(OpenRequest(reached, null, false, false)))
        assertEquals(RequestAction.ACCEPT, primaryAction(OpenRequest(reached, slot, false, false)))
    }

    @Test
    fun `the history shows the newest attempt first`() {
        val older = ContactAttempt(LocalDate(2026, 12, 15), ContactKind.CALL, ContactResult.NOT_REACHED)
        val newer = ContactAttempt(LocalDate(2026, 12, 16), ContactKind.WHATSAPP, ContactResult.MESSAGE_SENT)
        assertEquals(listOf(newer, older), attemptHistory(request.copy(contactAttempts = listOf(older, newer))))
    }

    @Test
    fun `the contact page names speaker and congregation`() {
        val burger = slot.copy(
            speakerMemberId = "m1",
            speakerLastName = "Burger",
            speakerFirstName = "Marc",
            speakerCongregation = "Bad Wiessee",
        )
        assertEquals(
            UiText(Res.string.request_two_parts, listOf("Burger, Marc", "Bad Wiessee")),
            contactSubtitle(OpenRequest(request, burger, false, false)),
        )
        assertEquals(
            UiText(Res.string.raw_text, listOf("Gast")),
            contactSubtitle(OpenRequest(request, slot, false, false)),
        )
    }

    @Test
    fun `a contact form needs a result and knows its changes`() {
        val opened = ContactForm.opened(ContactKind.CALL, today)
        assertEquals(false, opened.isDirty)
        assertEquals(false, opened.canSave)
        assertEquals(true, opened.copy(result = ContactResult.REACHED).canSave)
        assertEquals(true, opened.copy(kind = ContactKind.EMAIL).isDirty)
        assertEquals(true, opened.copy(note = "Rückruf").isDirty)
        assertEquals(true, opened.copy(remindOn = today).isDirty)
    }

    @Test
    fun `the decline question names speaker and day`() {
        assertEquals(
            UiText(Res.string.request_decline_question_day, listOf("Gast", LocalDate(2026, 12, 6))),
            declineQuestion(OpenRequest(request, slot, false, false)),
        )
        val undated = OpenRequest(request.copy(speakerLastName = "Huber", speakerFirstName = ""), null, false, false)
        assertEquals(UiText(Res.string.request_decline_question, listOf("Huber")), declineQuestion(undated))
    }

    @Test
    fun `an attempt note is cut to its limit`() {
        assertEquals(SpeakerRequest.MAX_ATTEMPT_NOTE_LENGTH, limitAttemptNote("x".repeat(250)).length)
        assertEquals("kurz", limitAttemptNote("kurz"))
    }

    @Test
    fun `only free future days with a talk can be assigned`() {
        val free = TalkSlot(LocalDate(2026, 12, 13), LocalTime(10, 0))
        val slots = listOf(
            free,
            TalkSlot(LocalDate(2026, 11, 1), LocalTime(10, 0)),
            TalkSlot(LocalDate(2026, 12, 20), LocalTime(10, 0), talkCancelled = true),
            slot,
            TalkSlot(LocalDate(2026, 11, 29), LocalTime(10, 0)),
        )

        assertEquals(
            listOf(LocalDate(2026, 11, 29), LocalDate(2026, 12, 13)),
            assignableSlots(slots, today).map { it.date },
        )
    }

    @Test
    fun `a new request is unsaved once draft or note change`() {
        val opened = RequestDialog.New(TalkSlot(date = LocalDate(2026, 12, 20), time = LocalTime(10, 0)))

        assertEquals(false, opened.isDirty)
        assertEquals(true, opened.copy(note = "ab März").isDirty)
        assertEquals(true, opened.copy(draft = opened.draft.copy(talkNumber = 12)).isDirty)
    }

    @Test
    fun `revert questions and undo messages name the step and the speaker`() {
        val huber = slot.copy(
            date = LocalDate(2027, 1, 17),
            speakerMemberId = "m1",
            speakerLastName = "Huber",
            speakerFirstName = "Stefan",
        )
        val open = OpenRequest(request, huber, false, false)

        fun title(step: StringResource) = UiText(Res.string.request_revert_title, listOf(UiText(step)))
        assertEquals(title(Res.string.request_step_contacted), revertTitle(RequestStep.CONTACTED))
        assertEquals(title(Res.string.request_step_date), revertTitle(RequestStep.DATE_ASSIGNED))
        assertEquals(
            UiText(Res.string.request_revert_contacted),
            revertMessage(open, RequestStep.CONTACTED),
        )
        assertEquals(
            UiText(Res.string.request_revert_date, listOf(day(LocalDate(2027, 1, 17), "17.01."))),
            revertMessage(open, RequestStep.DATE_ASSIGNED),
        )
        assertEquals(acceptedText(open), undoText(RequestUndo.Accepted(open)))
        assertEquals(
            UiText(
                Res.string.request_undo_contacted,
                listOf(UiText(Res.string.request_step_contacted), "Huber, Stefan"),
            ),
            undoText(RequestUndo.ContactReverted(open)),
        )
        assertEquals(
            UiText(Res.string.request_undo_date, listOf("Huber, Stefan", day(LocalDate(2027, 1, 17), "17.01."))),
            undoText(RequestUndo.DateReleased(open, request)),
        )
    }

    @Test
    fun `a deferred request offers resume and says since when`() {
        val day = LocalDate(2026, 12, 28)
        val open = OpenRequest(
            SpeakerRequest("d1", LocalDate(2026, 11, 29), speakerLastName = "Huber", deferredOn = day),
            slot = null,
            needsFollowUp = false,
            datePassed = false,
        )

        assertEquals(RequestAction.RESUME, primaryAction(open))
        assertEquals(UiText(Res.string.request_deferred_since, listOf(day)), requestSubtitle(open))
    }

    @Test
    fun `the deferral hint lists date reminder and note`() {
        val since = LocalDate(2026, 12, 28)
        val remind = LocalDate(2027, 6, 1)
        val plain = SpeakerRequest("d1", since, deferredOn = since)
        val sinceText = UiText(Res.string.request_deferred_since, listOf(since))

        assertEquals(sinceText, deferredHint(plain))
        assertEquals(
            UiText(
                Res.string.request_three_parts,
                listOf(sinceText, UiText(Res.string.request_remind_on_date, listOf(remind)), "Sommer"),
            ),
            deferredHint(plain.copy(remindOn = remind, note = "Sommer")),
        )
    }

    @Test
    fun `the card of a deferred request shows reminder and note`() {
        val request = SpeakerRequest(
            "d1",
            LocalDate(2026, 11, 29),
            note = "Sommer",
            speakerLastName = "Huber",
            speakerCongregation = "Nord",
            remindOn = LocalDate(2027, 6, 1),
            deferredOn = LocalDate(2026, 12, 28),
        )
        val open = OpenRequest(request, slot = null, needsFollowUp = false, datePassed = false)

        assertEquals(
            UiText(Res.string.request_two_parts, listOf("Nord", deferredHint(request))),
            requestSubtitle(open),
        )
    }
}
