package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeaker
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.talk.domain.model.SpeakerVisits
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class FindPotentialSpeakersUseCaseTest {
    private val find = FindPotentialSpeakersUseCase()

    private fun external(id: String, lastName: String, talks: List<Int> = listOf(12), excluded: Boolean = false) =
        ExternalSpeaker(id, lastName, "Eva", "Nord", talkNumbers = talks, excludedFromPlanning = excluded)

    @Test
    fun `only speakers offering the talk are listed`() {
        val result =
            find(12, listOf(external("e1", "Berg"), external("e2", "Alt", listOf(7))), emptyList(), SpeakerVisitIndex())

        assertEquals(listOf("e1"), result.external.map { it.target.externalSpeakerId })
    }

    @Test
    fun `excluded external speakers are left out`() {
        val result = find(12, listOf(external("e1", "Berg", excluded = true)), emptyList(), SpeakerVisitIndex())

        assertTrue(result.external.isEmpty())
    }

    @Test
    fun `never visited speakers come first and then the longest ago`() {
        val visits = SpeakerVisitIndex(
            external = mapOf(
                "old" to SpeakerVisits(LocalDate(2024, 5, 5), 1),
                "new" to SpeakerVisits(LocalDate(2026, 5, 3), 3),
            ),
        )

        val result =
            find(12, listOf(external("new", "A"), external("old", "B"), external("never", "C")), emptyList(), visits)

        assertEquals(listOf("never", "old", "new"), result.external.map { it.target.externalSpeakerId })
    }

    @Test
    fun `same visit sorts by name`() {
        val result = find(12, listOf(external("e1", "Zorn"), external("e2", "Alt")), emptyList(), SpeakerVisitIndex())

        assertEquals(listOf("Alt, Eva", "Zorn, Eva"), result.external.map { it.name })
    }

    @Test
    fun `own speakers are listed separately with their visits`() {
        val member = MemberRef("m1", "Muster", "Max", mobilePhone = "0170 1", talkNumbers = listOf(12))
        val visits = SpeakerVisitIndex(members = mapOf("m1" to SpeakerVisits(LocalDate(2025, 1, 5), 2)))

        val result = find(12, emptyList(), listOf(member), visits)

        assertEquals(
            listOf(
                PotentialSpeaker(
                    RequestTarget(12, memberId = "m1"),
                    "Muster, Max",
                    null,
                    LocalDate(2025, 1, 5),
                    2,
                    0,
                    SpeakerContact(mobilePhone = "0170 1"),
                ),
            ),
            result.members,
        )
        assertTrue(result.external.isEmpty())
    }

    @Test
    fun `no speaker offering the talk gives an empty result`() {
        assertTrue(find(99, listOf(external("e1", "Berg")), emptyList(), SpeakerVisitIndex()).isEmpty)
    }

    @Test
    fun `external speakers carry congregation ranking and contact`() {
        val speaker = external("e1", "Berg").copy(ranking = 7, email = "eva@x.de")

        val result = find(12, listOf(speaker), emptyList(), SpeakerVisitIndex()).external.single()

        assertEquals(RequestTarget(12, externalSpeakerId = "e1"), result.target)
        assertEquals("Nord", result.congregation)
        assertEquals(7, result.ranking)
        assertEquals(SpeakerContact(email = "eva@x.de"), result.contact)
        assertEquals(null, result.lastVisit)
        assertEquals(0, result.visitCount)
    }
}
