package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.testing.FakeTalkCatalogRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkPlanningSettingsRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class CongregationTalksUseCasesTest {
    private val catalog = FakeTalkCatalogRepository(listOf(Talk(13, "B"), Talk(12, "A")))
    private val settingsRepository = FakeTalkPlanningSettingsRepository()
    private val policy = TalkSchedulePermissionPolicy()
    private val observe = ObserveCongregationTalksUseCase(
        ObserveTalkCatalogUseCase(catalog),
        ObserveTalkPlanningSettingsUseCase(settingsRepository, policy),
    )
    private val setDisabled = SetTalkDisabledUseCase(settingsRepository, policy)

    private val planner = AppUser(
        uid = "p",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val helper = planner.copy(uid = "h", roles = setOf(CongregationRole.TALK_HELPER))

    @Test
    fun `a talk switched off here is not available on any date`() {
        assertFalse(Talk(12, "T").copy(disabledHere = true).isAvailableOn(LocalDate(2027, 1, 1)))
        assertTrue(Talk(12, "T").copy(disabledHere = true).asOf(LocalDate(2027, 1, 1)).disabledHere)
    }

    @Test
    fun `congregation talks are marked from the settings`() = runBlocking {
        settingsRepository.settings.value = TalkPlanningSettings(disabledTalks = setOf(13))

        val talks = observe(planner).first()

        assertEquals(listOf(12, 13), talks.map { it.number })
        assertEquals(listOf(false, true), talks.map { it.disabledHere })
    }

    @Test
    fun `members without insight into the planning get the unmarked catalog`() = runBlocking {
        settingsRepository.settings.value = TalkPlanningSettings(disabledTalks = setOf(13))
        val member = planner.copy(uid = "m", roles = emptySet())

        assertEquals(listOf(false, false), observe(member).first().map { it.disabledHere })
    }

    @Test
    fun `switching a talk off keeps the stored cut-off dates`() = runBlocking {
        settingsRepository.settings.value = TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 1))

        setDisabled(planner, 13, true).getOrThrow()
        assertEquals(
            TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 1), disabledTalks = setOf(13)),
            settingsRepository.saved.last(),
        )

        setDisabled(planner, 13, false).getOrThrow()
        assertEquals(TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 1)), settingsRepository.saved.last())
    }

    @Test
    fun `a helper cannot switch talks`() = runBlocking {
        assertIs<TalkScheduleException.NotAllowed>(setDisabled(helper, 13, true).exceptionOrNull())
        assertIs<TalkScheduleException.NotAllowed>(
            setDisabled(planner.copy(congregation = null), 13, true).exceptionOrNull(),
        )
        assertTrue(settingsRepository.saved.isEmpty())
    }

    @Test
    fun `numbers outside the range are rejected`() = runBlocking {
        assertIs<IllegalArgumentException>(setDisabled(planner, 0, true).exceptionOrNull())
        assertIs<IllegalArgumentException>(setDisabled(planner, Talk.MAX_NUMBER + 1, true).exceptionOrNull())
        assertTrue(settingsRepository.saved.isEmpty())
    }
}
