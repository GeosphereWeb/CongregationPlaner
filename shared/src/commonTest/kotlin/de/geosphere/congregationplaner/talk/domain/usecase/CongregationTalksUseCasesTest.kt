package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.testing.FakeTalkCatalogRepository
import de.geosphere.congregationplaner.talk.testing.FakeTalkPlanningSettingsRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class CongregationTalksUseCasesTest {
    private val catalog = FakeTalkCatalogRepository(listOf(Talk(13, "B"), Talk(12, "A")))
    private val settingsRepository = FakeTalkPlanningSettingsRepository()
    private val policy = TalkSchedulePermissionPolicy()
    private val observe = ObserveCongregationTalksUseCase(
        ObserveTalkCatalogUseCase(catalog),
        ObserveTalkPlanningSettingsUseCase(settingsRepository, policy),
    )
    private val setPause = SetTalkPauseUseCase(settingsRepository, policy)

    private val planner = AppUser(
        uid = "p",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val helper = planner.copy(uid = "h", roles = setOf(CongregationRole.TALK_HELPER))
    private val pause = TalkPause(from = LocalDate(2027, 3, 1))

    @Test
    fun `congregation talks carry the stored pauses`() = runBlocking {
        settingsRepository.settings.value = TalkPlanningSettings(talkPauses = mapOf(13 to pause))

        val talks = observe(planner).first()

        assertEquals(listOf(12, 13), talks.map { it.number })
        assertEquals(listOf(null, pause), talks.map { it.congregationPause })
    }

    @Test
    fun `members without insight into the planning get the unmarked catalog`() = runBlocking {
        settingsRepository.settings.value = TalkPlanningSettings(talkPauses = mapOf(13 to pause))
        val member = planner.copy(uid = "m", roles = emptySet())

        assertEquals(listOf(null, null), observe(member).first().map { it.congregationPause })
    }

    @Test
    fun `pausing keeps the stored cut-off dates and null removes the pause`() = runBlocking {
        settingsRepository.settings.value = TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 1))

        setPause(planner, 13, pause).getOrThrow()
        assertEquals(
            TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 1), talkPauses = mapOf(13 to pause)),
            settingsRepository.saved.last(),
        )

        setPause(planner, 13, null).getOrThrow()
        assertEquals(TalkPlanningSettings(talkFreeSince = LocalDate(2024, 1, 1)), settingsRepository.saved.last())
    }

    @Test
    fun `two quick pauses in a row are both stored`() = runTest {
        val gate = CompletableDeferred<Unit>()
        settingsRepository.saveGate = gate

        val first = async { setPause(planner, 12, TalkPause()) }
        val second = async { setPause(planner, 13, TalkPause()) }
        runCurrent()
        gate.complete(Unit)
        first.await()
        second.await()

        assertEquals(setOf(12, 13), settingsRepository.saved.last().talkPauses.keys)
    }

    @Test
    fun `a helper cannot pause talks`() = runBlocking {
        assertIs<TalkScheduleException.NotAllowed>(setPause(helper, 13, pause).exceptionOrNull())
        assertIs<TalkScheduleException.NotAllowed>(
            setPause(planner.copy(congregation = null), 13, pause).exceptionOrNull(),
        )
        assertTrue(settingsRepository.saved.isEmpty())
    }

    @Test
    fun `numbers outside the range and invalid pauses are rejected`() = runBlocking {
        assertIs<IllegalArgumentException>(setPause(planner, 0, pause).exceptionOrNull())
        assertIs<IllegalArgumentException>(setPause(planner, Talk.MAX_NUMBER + 1, pause).exceptionOrNull())
        val backwards = TalkPause(from = LocalDate(2027, 5, 31), to = LocalDate(2027, 3, 1))
        assertIs<IllegalArgumentException>(setPause(planner, 12, backwards).exceptionOrNull())
        assertTrue(settingsRepository.saved.isEmpty())
        assertNull(settingsRepository.settings.value.talkPauses[12])
    }
}
