package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.testing.FakeTalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ObservePlanningSlotsUseCaseTest {
    private val old = LocalDate(2023, 3, 5)
    private val talkCutoff = LocalDate(2024, 1, 14)
    private val speakerCutoff = LocalDate(2025, 11, 2)
    private val schedule = FakeTalkScheduleRepository(
        listOf(old, talkCutoff, speakerCutoff).map { TalkSlot(it, LocalTime(10, 0)) },
    )
    private val settings = FakeTalkPlanningSettingsRepository(TalkPlanningSettings(speakerCutoff, talkCutoff))
    private val observe = ObservePlanningSlotsUseCase(
        schedule,
        ObserveTalkPlanningSettingsUseCase(settings, TalkSchedulePermissionPolicy()),
    )
    private val planner = AppUser(
        uid = "p",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )

    @Test
    fun `only slots from the earlier cut-off date on are loaded`() = runTest {
        assertEquals(listOf(talkCutoff, speakerCutoff), observe(planner).first().map { it.date })
        assertEquals(listOf<LocalDate?>(talkCutoff), schedule.requestedFrom)
    }

    @Test
    fun `a missing cut-off date loads all years`() = runTest {
        settings.settings.value = TalkPlanningSettings(speakerFreeSince = speakerCutoff)

        assertEquals(3, observe(planner).first().size)
    }

    @Test
    fun `only a changed cut-off date loads again`() = runTest(UnconfinedTestDispatcher()) {
        val states = mutableListOf<List<TalkSlot>>()
        backgroundScope.launch { observe(planner).toList(states) }

        settings.settings.value = settings.settings.value.copy(talkPauses = mapOf(1 to TalkPause()))
        assertEquals(listOf<LocalDate?>(talkCutoff), schedule.requestedFrom)

        settings.settings.value = settings.settings.value.copy(talkFreeSince = old)
        assertEquals(listOf<LocalDate?>(talkCutoff, old), schedule.requestedFrom)
        assertEquals(3, states.last().size)
    }

    @Test
    fun `nothing is loaded without a congregation`() = runTest {
        assertTrue(observe(planner.copy(congregation = null)).toList().isEmpty())
    }
}
