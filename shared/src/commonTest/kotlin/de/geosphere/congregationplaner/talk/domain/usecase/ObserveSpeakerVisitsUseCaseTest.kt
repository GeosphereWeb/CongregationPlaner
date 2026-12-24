package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.SpeakerVisits
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ObserveSpeakerVisitsUseCaseTest {
    private val day = LocalDate(2025, 3, 2)
    private val repository = FakeTalkScheduleRepository(
        listOf(
            TalkSlot(date = day, time = LocalTime(10, 0), speakerLastName = "Berg", externalSpeakerId = "e1"),
            TalkSlot(
                date = day.plusDays(7),
                time = LocalTime(10, 0),
                speakerLastName = "Muster",
                speakerMemberId = "m1",
            ),
        ),
    )
    private val useCase = ObserveSpeakerVisitsUseCase(repository)
    private val user = AppUser(uid = "u", approved = true, congregation = testCongregation)

    @Test
    fun `speaker visits cover externals and members`() = runTest {
        assertEquals(
            SpeakerVisitIndex(
                external = mapOf("e1" to SpeakerVisits(day, 1)),
                members = mapOf("m1" to SpeakerVisits(day.plusDays(7), 1)),
            ),
            useCase(user).first(),
        )
    }

    @Test
    fun `a user without congregation gets no visits`() = runBlocking {
        assertTrue(useCase(AppUser(uid = "u", approved = true)).toList().isEmpty())
    }

    private fun LocalDate.plusDays(days: Int) = LocalDate.fromEpochDays(toEpochDays() + days)
}
