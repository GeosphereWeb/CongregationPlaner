package de.geosphere.congregationplaner.release.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.org_load_failed
import congregationplaner.shared.generated.resources.release_link_failed
import congregationplaner.shared.generated.resources.release_load_failed
import congregationplaner.shared.generated.resources.release_lock_message
import congregationplaner.shared.generated.resources.release_save_failed
import congregationplaner.shared.generated.resources.save_failed
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.knownText
import de.geosphere.congregationplaner.presentation.text.messageOr
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.model.raises
import de.geosphere.congregationplaner.release.domain.usecase.CheckReleaseRequirementUseCase
import de.geosphere.congregationplaner.release.domain.usecase.ObserveReleaseRequirementUseCase
import de.geosphere.congregationplaner.release.domain.usecase.SaveReleaseRequirementUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

data class AppVersionUiState(
    val currentVersion: String,
    val stored: ReleaseRequirement? = null,
    val minVersion: String = "",
    val downloadUrl: String = "",
    val isSaving: Boolean = false,
    /** Set while the admin is asked whether older apps may be blocked. */
    val confirmMessage: UiText? = null,
    val errorMessage: UiText? = null,
) {
    val isDirty: Boolean get() = minVersion != stored?.minVersion.orEmpty() ||
        downloadUrl != stored?.downloadUrl.orEmpty()
    val link: String get() = downloadUrl.trim()
    val canSave: Boolean get() = isDirty && !isSaving
}

/** Maintains the minimum app version and the download link in the global administration. */
@Inject
class AppVersionViewModel(
    private val observeRequirement: ObserveReleaseRequirementUseCase,
    private val check: CheckReleaseRequirementUseCase,
    private val saveRequirement: SaveReleaseRequirementUseCase,
    build: BuildInfo,
) : ViewModel() {
    private val store = UiStateStore(AppVersionUiState(build.version))
    val uiState: StateFlow<AppVersionUiState> = store.state

    private var currentUser: AppUser? = null
    private var observeJob: Job? = null

    fun onCurrentUserChanged(user: AppUser) {
        currentUser = user
        if (observeJob != null) return
        observeJob = viewModelScope.launch {
            observeRequirement()
                .catch {
                    fail(UiText(Res.string.release_load_failed, listOf(it.messageOr(Res.string.org_load_failed))))
                }
                .collect { requirement -> store.update { it.loaded(requirement) } }
        }
    }

    fun onMinVersionChange(text: String) = store.update { it.copy(minVersion = text) }

    fun onDownloadUrlChange(text: String) = store.update { it.copy(downloadUrl = text) }

    /** Saves, but asks first when apps would be blocked that may still be used today. */
    fun requestSave() {
        val state = store.value
        if (!state.canSave) return
        check(state.minVersion, state.downloadUrl)
            .onSuccess { requirement ->
                if (requirement.raises(state.stored)) {
                    val message = UiText(Res.string.release_lock_message, listOf(requirement.minVersion))
                    store.update { it.copy(confirmMessage = message, errorMessage = null) }
                } else {
                    save(requirement)
                }
            }
            .onFailure { fail(it.messageOr(Res.string.save_failed)) }
    }

    fun confirmSave() {
        val state = store.value
        if (state.confirmMessage == null) return
        dismissConfirm()
        check(state.minVersion, state.downloadUrl).onSuccess(::save).onFailure {
            fail(it.messageOr(Res.string.save_failed))
        }
    }

    fun dismissConfirm() = store.update { it.copy(confirmMessage = null) }

    fun dismissError() = store.update { it.copy(errorMessage = null) }

    /** The outcome of opening the link that was typed in. */
    fun onLinkTested(result: Result<Unit>) {
        if (result.isFailure) fail(UiText(Res.string.release_link_failed))
    }

    private fun save(requirement: ReleaseRequirement) {
        val user = currentUser ?: return
        store.update { it.copy(isSaving = true, errorMessage = null) }
        viewModelScope.launch {
            saveRequirement(user, requirement.minVersion, requirement.downloadUrl)
                .onSuccess { store.update { it.showing(requirement).copy(isSaving = false) } }
                .onFailure { error ->
                    store.update { it.copy(isSaving = false) }
                    fail(
                        error.knownText()
                            ?: UiText(Res.string.release_save_failed, listOf(error.messageOr(Res.string.save_failed))),
                    )
                }
        }
    }

    private fun fail(message: UiText?) = store.update { it.copy(errorMessage = message) }
}

/** Live values must not overwrite what the admin is typing. */
private fun AppVersionUiState.loaded(requirement: ReleaseRequirement?) =
    if (isDirty) copy(stored = requirement) else showing(requirement)

private fun AppVersionUiState.showing(requirement: ReleaseRequirement?) = copy(
    stored = requirement,
    minVersion = requirement?.minVersion.orEmpty(),
    downloadUrl = requirement?.downloadUrl.orEmpty(),
)
