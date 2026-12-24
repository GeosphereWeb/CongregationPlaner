package de.geosphere.congregationplaner.release

import de.geosphere.congregationplaner.organization.data.InMemoryKeyValueStorage
import de.geosphere.congregationplaner.release.data.CachedReleaseRequirement
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.model.RequiredUpdate
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementRepository
import de.geosphere.congregationplaner.release.domain.usecase.GetCachedRequiredUpdateUseCase
import de.geosphere.congregationplaner.release.domain.usecase.ObserveRequiredUpdateUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class RequiredUpdateUseCasesTest {
    private val build = BuildInfo("0.6.0", isDev = false, isDebug = false, releases = emptyList())
    private val cache = CachedReleaseRequirement(InMemoryKeyValueStorage())
    private val newer = ReleaseRequirement("0.7.0", LINK)
    private val blocked = RequiredUpdate("0.6.0", "0.7.0", LINK)

    private fun observe(source: Flow<ReleaseRequirement?>): Flow<RequiredUpdate?> {
        val repository = object : ReleaseRequirementRepository {
            override fun observe() = source
            override suspend fun save(requirement: ReleaseRequirement) = Result.success(Unit)
        }
        return ObserveRequiredUpdateUseCase(repository, cache, build)()
    }

    @Test
    fun `the cached requirement counts before firestore answers`() = runTest {
        cache.save(newer)

        assertEquals(blocked, GetCachedRequiredUpdateUseCase(cache, build)())
        assertEquals(listOf<RequiredUpdate?>(blocked), observe(emptyFlow()).toList())
    }

    @Test
    fun `a new requirement blocks at once and is remembered`() = runTest {
        assertEquals(listOf(null, blocked), observe(flowOf(newer)).toList())
        assertEquals(newer, cache.get())
    }

    @Test
    fun `lowering the minimum opens the app again`() = runTest {
        val lowered = ReleaseRequirement("0.6.0", LINK)

        assertEquals(listOf(null, blocked, null), observe(flowOf(newer, lowered)).toList())
        assertNull(GetCachedRequiredUpdateUseCase(cache, build)())
    }

    @Test
    fun `a missing document clears the cache and never blocks`() = runTest {
        cache.save(newer)

        assertEquals(listOf(blocked, null), observe(flowOf(null)).toList())
        assertNull(cache.get())
    }

    @Test
    fun `a failing listener keeps the last state and is retried`() = runTest {
        var attempts = 0
        val source = flow {
            attempts += 1
            if (attempts == 1) error("offline")
            emit(newer)
        }
        val states = mutableListOf<RequiredUpdate?>()
        val job = launch { observe(source).collect(states::add) }

        runCurrent()
        assertEquals(listOf<RequiredUpdate?>(null), states)
        advanceTimeBy(61_000)
        assertEquals(listOf(null, blocked), states)
        job.cancel()
    }

    private companion object {
        const val LINK = "https://1drv.ms/f/x"
    }
}
