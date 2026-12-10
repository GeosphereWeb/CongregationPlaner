package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class RequestTargetDraftTest {
    private val today = LocalDate(2026, 12, 1)
    private val talks =
        listOf(Talk(12, "Der Weg zum Glück"), Talk(7, listOf(TalkVersion("Alt", validTo = LocalDate(2000, 1, 1)))))
    private val externals = listOf(ExternalSpeaker("e1", "Berg", "Lea", "Nord"))
    private val members = listOf(MemberRef("m1", "Muster", "Max"))

    @Test
    fun `draft takes the external speaker and the talk`() {
        val draft = draftFor(RequestTarget(12, externalSpeakerId = "e1"), members, externals, talks, today)

        assertEquals(today, draft.date)
        assertEquals("e1", draft.externalSpeakerId)
        assertEquals("Berg", draft.speakerLastName)
        assertEquals(12, draft.talkNumber)
        assertEquals("Der Weg zum Glück", draft.talkTitle)
    }

    @Test
    fun `draft takes an own speaker`() {
        val draft = draftFor(RequestTarget(12, memberId = "m1"), members, externals, talks, today)

        assertEquals("m1", draft.speakerMemberId)
        assertEquals("Muster", draft.speakerLastName)
    }

    @Test
    fun `an unknown speaker or inactive talk stays empty in the draft`() {
        val draft = draftFor(RequestTarget(7, externalSpeakerId = "gone"), members, externals, talks, today)

        assertEquals(TalkSlot(today, LocalTime(0, 0)), draft)
    }
}
