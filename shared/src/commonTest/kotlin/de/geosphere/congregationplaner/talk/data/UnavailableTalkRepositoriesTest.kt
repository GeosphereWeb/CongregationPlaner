package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.PhoneContact
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
import de.geosphere.congregationplaner.talk.domain.repository.ScheduleWrite
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs

class UnavailableTalkRepositoriesTest {
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")
    private val slot = TalkSlot(LocalDate(2026, 10, 25), LocalTime(17, 30))

    @Test
    fun `unavailable talk schedule repository fails with the platform name`(): Unit = runBlocking {
        val repository = unavailableTalkScheduleRepository("iOS")

        assertFailsWith<UnsupportedOperationException> { repository.observeYear(congregation, 2026).first() }
        assertFailsWith<UnsupportedOperationException> { repository.observeAll(congregation).first() }
        assertFailsWith<UnsupportedOperationException> { repository.loadAll(congregation) }
        val save = repository.saveSlot(congregation, slot).exceptionOrNull()
        assertIs<UnsupportedOperationException>(save)
        assertEquals("Firestore is not configured for iOS.", save.message)
        assertIs<UnsupportedOperationException>(repository.deleteSlot(congregation, slot.date).exceptionOrNull())
        val create = repository.createMissingSlots(congregation, listOf(slot)).exceptionOrNull()
        assertIs<UnsupportedOperationException>(create)
    }

    @Test
    fun `unavailable speaker request repository fails with the platform name`(): Unit = runBlocking {
        val repository = unavailableSpeakerRequestRepository("iOS")

        assertFailsWith<UnsupportedOperationException> { repository.observeRequests(congregation).first() }
        val commit = repository.commit(congregation, ScheduleWrite()).exceptionOrNull()
        assertIs<UnsupportedOperationException>(commit)
        assertEquals("Firestore is not configured for iOS.", commit.message)
    }

    @Test
    fun `unavailable week event repository fails with the platform name`(): Unit = runBlocking {
        val repository = unavailableWeekEventRepository("iOS")

        assertFailsWith<UnsupportedOperationException> { repository.observeWeekEvents(congregation.country).first() }
        assertIs<UnsupportedOperationException>(
            repository.save(congregation.country, WeekEvent("", "Kongress")).exceptionOrNull(),
        )
        assertIs<UnsupportedOperationException>(repository.delete(congregation.country, "ev-1").exceptionOrNull())
    }

    @Test
    fun `unavailable external speaker directory repository fails with the platform name`(): Unit = runBlocking {
        val repository = unavailableExternalSpeakerDirectoryRepository("iOS")

        assertFailsWith<UnsupportedOperationException> { repository.observeCircuits(congregation).first() }
        assertFailsWith<UnsupportedOperationException> { repository.observeCongregations(congregation).first() }
        assertFailsWith<UnsupportedOperationException> { repository.observeSpeakers(congregation).first() }
        val save = repository.saveSpeaker(congregation, VisitingSpeaker("", "g1", "Extern")).exceptionOrNull()
        assertIs<UnsupportedOperationException>(save)
        assertEquals("Firestore is not configured for iOS.", save.message)
        assertIs<UnsupportedOperationException>(
            repository.saveCircuit(congregation, ExternalCircuit("", "Nord")).exceptionOrNull(),
        )
        assertIs<UnsupportedOperationException>(
            repository.saveCongregation(congregation, ExternalCongregation("", "c1", "Süd")).exceptionOrNull(),
        )
        assertIs<UnsupportedOperationException>(repository.deleteCircuit(congregation, "c1").exceptionOrNull())
        assertIs<UnsupportedOperationException>(repository.deleteCongregation(congregation, "g1").exceptionOrNull())
        assertIs<UnsupportedOperationException>(repository.deleteSpeaker(congregation, "s1").exceptionOrNull())
    }

    @Test
    fun `unavailable talk planning settings repository fails with the platform name`(): Unit = runBlocking {
        val repository = unavailableTalkPlanningSettingsRepository("iOS")

        assertFailsWith<UnsupportedOperationException> { repository.observe(congregation).first() }
        val save = repository.save(congregation, TalkPlanningSettings()).exceptionOrNull()
        assertIs<UnsupportedOperationException>(save)
        assertEquals("Firestore is not configured for iOS.", save.message)
    }

    @Test
    fun `unavailable talk catalog repository fails with the platform name`(): Unit = runBlocking {
        val repository = unavailableTalkCatalogRepository("iOS")

        assertFailsWith<UnsupportedOperationException> { repository.observeTalks(congregation.country).first() }
        assertIs<UnsupportedOperationException>(
            repository.save(congregation.country, Talk(1, "Titel")).exceptionOrNull(),
        )
        assertIs<UnsupportedOperationException>(repository.delete(congregation.country, 1).exceptionOrNull())
        assertIs<UnsupportedOperationException>(repository.setPause(congregation.country, 1, null).exceptionOrNull())
    }

    @Test
    fun `unavailable phone contacts cannot save`(): Unit = runBlocking {
        val repository = UnavailablePhoneContactsRepository
        val contact = PhoneContact("s1", "Lea", "Berg", null, null, null, null)

        assertFalse(repository.isAvailable)
        assertIs<UnsupportedOperationException>(repository.save(contact).exceptionOrNull())
    }
}
