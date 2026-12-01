package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.PhoneContact
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactSaved
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.model.toPhoneContact
import de.geosphere.congregationplaner.talk.testing.FakePhoneContactsRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SaveSpeakerToPhoneContactsUseCaseTest {
    @Test
    fun `speaker is mapped with trimmed fields and the congregation as company`() {
        val speaker = VisitingSpeaker(
            "s1",
            "c1",
            " Berg ",
            "Lea",
            mobilePhone = "0170 1",
            landlinePhone = "",
            email = "lea@x.de",
        )

        assertEquals(
            PhoneContact("s1", "Lea", "Berg", "0170 1", null, "lea@x.de", "Nord"),
            speaker.toPhoneContact("Nord"),
        )
    }

    @Test
    fun `speaker without phone and email still becomes a contact`() {
        val contact = VisitingSpeaker("s1", "c1", "Berg").toPhoneContact(" ")

        assertEquals(PhoneContact("s1", "", "Berg", null, null, null, null), contact)
    }

    @Test
    fun `use case saves the mapped contact and passes the outcome on`() = runTest {
        val repository = FakePhoneContactsRepository().apply { result = Result.success(PhoneContactSaved.UPDATED) }

        val outcome = SaveSpeakerToPhoneContactsUseCase(repository)(VisitingSpeaker("s1", "c1", "Berg"), "Nord")

        assertEquals(PhoneContactSaved.UPDATED, outcome.getOrNull())
        assertEquals("s1", repository.saved.single().speakerId)
    }

    @Test
    fun `unsaved speaker without id is refused`() = runTest {
        val repository = FakePhoneContactsRepository()

        val unsaved = VisitingSpeaker(congregationId = "c1", lastName = "Berg")

        val outcome = SaveSpeakerToPhoneContactsUseCase(repository)(unsaved, null)

        assertTrue(outcome.isFailure)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `availability comes from the phone book`() {
        val useCase = SaveSpeakerToPhoneContactsUseCase(FakePhoneContactsRepository(isAvailable = false))

        assertEquals(false, useCase.isAvailable)
    }
}
