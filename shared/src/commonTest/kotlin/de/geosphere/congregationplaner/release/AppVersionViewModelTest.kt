package de.geosphere.congregationplaner.release

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.release_error_too_new
import congregationplaner.shared.generated.resources.release_link_failed
import congregationplaner.shared.generated.resources.release_load_failed
import congregationplaner.shared.generated.resources.release_lock_message
import congregationplaner.shared.generated.resources.release_save_failed
import de.geosphere.congregationplaner.organization.domain.permission.OrganizationPermissionPolicy
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.rawText
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.usecase.CheckReleaseRequirementUseCase
import de.geosphere.congregationplaner.release.domain.usecase.ObserveReleaseRequirementUseCase
import de.geosphere.congregationplaner.release.domain.usecase.SaveReleaseRequirementUseCase
import de.geosphere.congregationplaner.release.presentation.AppVersionViewModel
import de.geosphere.congregationplaner.user.domain.model.AppUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class AppVersionViewModelTest {
    private val admin = AppUser(uid = "admin", isGlobalAdmin = true)
    private val stored = ReleaseRequirement("0.6.0", LINK)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(repository: FakeReleaseRequirementRepository): AppVersionViewModel {
        val check = CheckReleaseRequirementUseCase(BuildInfo("0.7.0", false, false, emptyList()))
        return AppVersionViewModel(
            ObserveReleaseRequirementUseCase(repository),
            check,
            SaveReleaseRequirementUseCase(repository, check, OrganizationPermissionPolicy()),
            BuildInfo("0.7.0", false, false, emptyList()),
        ).also { it.onCurrentUserChanged(admin) }
    }

    @Test
    fun `the stored values fill the form`() {
        val state = viewModel(FakeReleaseRequirementRepository(stored)).uiState.value

        assertEquals("0.7.0", state.currentVersion)
        assertEquals("0.6.0", state.minVersion)
        assertEquals(LINK, state.downloadUrl)
        assertFalse(state.isDirty)
        assertFalse(state.canSave)
    }

    @Test
    fun `live values do not overwrite own changes`() {
        val repository = FakeReleaseRequirementRepository(stored)
        val viewModel = viewModel(repository)
        repository.stored.value = stored.copy(minVersion = "0.6.1")
        assertEquals("0.6.1", viewModel.uiState.value.minVersion)

        viewModel.onMinVersionChange("0.7.0")
        repository.stored.value = stored.copy(minVersion = "0.6.2")

        assertEquals("0.7.0", viewModel.uiState.value.minVersion)
        assertTrue(viewModel.uiState.value.isDirty)
    }

    @Test
    fun `raising the minimum asks first`() {
        val repository = FakeReleaseRequirementRepository(stored)
        val viewModel = viewModel(repository)
        viewModel.onMinVersionChange("0.7.0")

        viewModel.requestSave()
        assertEquals(UiText(Res.string.release_lock_message, listOf("0.7.0")), viewModel.uiState.value.confirmMessage)
        assertEquals(0, repository.saves)

        viewModel.dismissConfirm()
        assertNull(viewModel.uiState.value.confirmMessage)
        assertEquals("0.7.0", viewModel.uiState.value.minVersion)

        viewModel.requestSave()
        viewModel.confirmSave()
        assertEquals("0.7.0", repository.stored.value?.minVersion)
        assertNull(viewModel.uiState.value.confirmMessage)
        assertFalse(viewModel.uiState.value.isDirty)
    }

    @Test
    fun `the first minimum asks too`() {
        val repository = FakeReleaseRequirementRepository()
        val viewModel = viewModel(repository)
        viewModel.onMinVersionChange("0.7.0")
        viewModel.onDownloadUrlChange(LINK)

        viewModel.requestSave()

        assertNotNull(viewModel.uiState.value.confirmMessage)
        assertEquals(0, repository.saves)
    }

    @Test
    fun `lowering the minimum or changing the link saves at once`() {
        val repository = FakeReleaseRequirementRepository(stored)
        val viewModel = viewModel(repository)
        viewModel.onMinVersionChange("0.5.0")
        viewModel.requestSave()
        assertEquals("0.5.0", repository.stored.value?.minVersion)

        viewModel.onDownloadUrlChange(" https://1drv.ms/f/y ")
        assertEquals("https://1drv.ms/f/y", viewModel.uiState.value.link)
        viewModel.requestSave()
        assertEquals(ReleaseRequirement("0.5.0", "https://1drv.ms/f/y"), repository.stored.value)
        assertEquals("https://1drv.ms/f/y", viewModel.uiState.value.downloadUrl)
        assertFalse(viewModel.uiState.value.isDirty)
    }

    @Test
    fun `invalid input shows its error without asking`() {
        val repository = FakeReleaseRequirementRepository(stored)
        val viewModel = viewModel(repository)
        viewModel.onMinVersionChange("0.8.0")

        viewModel.requestSave()
        assertNull(viewModel.uiState.value.confirmMessage)
        assertEquals(
            UiText(Res.string.release_error_too_new, listOf("0.7.0")),
            viewModel.uiState.value.errorMessage,
        )

        viewModel.dismissError()
        assertNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun `failures are shown and keep the input`() {
        val repository = FakeReleaseRequirementRepository(stored).apply { saveError = IllegalStateException("offline") }
        val viewModel = viewModel(repository)
        viewModel.onDownloadUrlChange("https://1drv.ms/f/y")
        viewModel.requestSave()

        assertEquals(
            UiText(Res.string.release_save_failed, listOf(rawText("offline"))),
            viewModel.uiState.value.errorMessage,
        )
        assertTrue(viewModel.uiState.value.isDirty)
        assertFalse(viewModel.uiState.value.isSaving)

        val broken = FakeReleaseRequirementRepository().apply { loadError = IllegalStateException("denied") }
        assertEquals(
            UiText(Res.string.release_load_failed, listOf(rawText("denied"))),
            viewModel(broken).uiState.value.errorMessage,
        )
    }

    @Test
    fun `a link that cannot be opened is reported`() {
        val viewModel = viewModel(FakeReleaseRequirementRepository(stored))
        viewModel.onLinkTested(Result.success(Unit))
        assertNull(viewModel.uiState.value.errorMessage)

        viewModel.onLinkTested(Result.failure(IllegalArgumentException()))
        assertEquals(UiText(Res.string.release_link_failed), viewModel.uiState.value.errorMessage)
    }

    private companion object {
        const val LINK = "https://1drv.ms/f/x"
    }
}
