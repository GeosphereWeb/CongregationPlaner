package de.geosphere.congregationplaner.release

import de.geosphere.congregationplaner.organization.data.InMemoryKeyValueStorage
import de.geosphere.congregationplaner.release.data.CachedReleaseRequirement
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.model.RequiredUpdate
import de.geosphere.congregationplaner.release.domain.usecase.GetCachedRequiredUpdateUseCase
import de.geosphere.congregationplaner.release.domain.usecase.ObserveRequiredUpdateUseCase
import de.geosphere.congregationplaner.release.presentation.RequiredUpdateViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

@OptIn(ExperimentalCoroutinesApi::class)
class RequiredUpdateViewModelTest {
    private val build = BuildInfo("0.6.0", isDev = false, isDebug = false, releases = emptyList())
    private val cache = CachedReleaseRequirement(InMemoryKeyValueStorage())
    private val repository = FakeReleaseRequirementRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = RequiredUpdateViewModel(
        GetCachedRequiredUpdateUseCase(cache, build),
        ObserveRequiredUpdateUseCase(repository, cache, build),
    )

    @Test
    fun `a remembered block is in force before the first query`() {
        cache.save(ReleaseRequirement("0.7.0", LINK))

        assertEquals(RequiredUpdate("0.6.0", "0.7.0", LINK), viewModel().requiredUpdate.value)
    }

    @Test
    fun `changes on the server block and release the running app`() {
        val viewModel = viewModel()
        viewModel.start()
        assertNull(viewModel.requiredUpdate.value)

        repository.stored.value = ReleaseRequirement("0.7.0", LINK)
        assertEquals("0.7.0", viewModel.requiredUpdate.value?.minVersion)

        repository.stored.value = ReleaseRequirement("0.6.0", LINK)
        assertNull(viewModel.requiredUpdate.value)
    }

    private companion object {
        const val LINK = "https://1drv.ms/f/x"
    }
}
