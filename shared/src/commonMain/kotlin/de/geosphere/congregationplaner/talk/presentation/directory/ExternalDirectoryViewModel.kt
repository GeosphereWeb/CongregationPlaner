package de.geosphere.congregationplaner.talk.presentation.directory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_load_failed
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.text.messageOr
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalDirectoryUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalSpeakerVisitsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkCatalogUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveSpeakerToPhoneContactsUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/**
 * Maintenance of the directory of external speakers (circuit → congregation → speaker) by the congregation's planners.
 * The ViewModel observes the directory; filter, editor and changes are handled by the state holders (ADR-0025).
 */
@Inject
class ExternalDirectoryViewModel(
    private val observeDirectory: ObserveExternalDirectoryUseCase,
    private val observeVisits: ObserveExternalSpeakerVisitsUseCase,
    private val observeCatalog: ObserveTalkCatalogUseCase,
    changeUseCases: DirectoryChangeUseCases,
    private val saveToContacts: SaveSpeakerToPhoneContactsUseCase,
    private val policy: TalkSchedulePermissionPolicy,
) : ViewModel() {
    private val store = UiStateStore(ExternalDirectoryUiState())
    val uiState: StateFlow<ExternalDirectoryUiState> = store.state

    private var currentUser: AppUser? = null
    private var observeJob: Job? = null
    private var visitsJob: Job? = null
    private var catalogJob: Job? = null

    /** The speaker that is opened as soon as the directory is loaded (jump from the planning). */
    private var pendingSpeakerId: String? = null

    val filter = DirectoryFilterHolder(store)
    val editor = DirectoryEditorHolder(store)
    val contacts = SpeakerContactsHolder(store, viewModelScope, saveToContacts)
    val changes = DirectoryChangesHolder(store, viewModelScope, changeUseCases) { currentUser }

    fun onCurrentUserChanged(user: AppUser) {
        currentUser = user
        val canView = policy.canViewTalkPlanning(user)
        val canPlan = policy.canPlanTalks(user)
        store.update {
            it.copy(
                canView = canView,
                canPlan = canPlan,
                canSaveToContacts = canView && saveToContacts.isAvailable,
                editor = it.editor.takeIf { canView && (canPlan || it?.id != null) },
            )
        }
        if (canView) {
            observe(user)
        } else {
            observeJob?.cancel()
            observeJob = null
            visitsJob?.cancel()
            visitsJob = null
            catalogJob?.cancel()
            catalogJob = null
            store.update { it.copy(directory = ExternalDirectory(), visits = null, isLoading = false) }
        }
    }

    /**
     * Opens the speaker [speakerId] as soon as the directory is loaded. Filter and search are reset so that they are in
     * the
     * list; a speaker that no longer exists is ignored by the list.
     */
    fun openSpeaker(speakerId: String) {
        pendingSpeakerId = speakerId
        openPendingSpeaker()
    }

    private fun openPendingSpeaker() {
        val id = pendingSpeakerId ?: return
        if (store.value.isLoading) return
        pendingSpeakerId = null
        val speaker = store.value.directory.speakers.firstOrNull { it.id == id } ?: return
        store.update { it.copy(filter = DirectoryFilter(), congregationQuery = "", speakerQuery = "") }
        editor.select(speaker)
    }

    /** Toggles between tree and flat list by last visit. */
    fun setSortByLastVisit(enabled: Boolean) {
        store.update { it.copy(sortByLastVisit = enabled) }
    }

    fun dismissError() {
        store.update { it.copy(errorMessage = null) }
        // Reload after a load error.
        currentUser?.takeIf(policy::canViewTalkPlanning)?.let(::observe)
    }

    private fun observe(user: AppUser) {
        observeVisits(user)
        observeCatalog(user)
        if (observeJob?.isActive == true) return
        store.update { it.copy(isLoading = true) }
        observeJob = viewModelScope.launch {
            observeDirectory(user)
                .catch { exception ->
                    val message = exception.messageOr(Res.string.directory_load_failed)
                    store.update { it.copy(isLoading = false, errorMessage = message) }
                }.collect { directory ->
                    store.update {
                        it.copy(
                            directory = directory,
                            isLoading = false,
                            editor = it.editor?.following(directory, it.isSaving || it.isDeleting),
                        )
                    }
                    openPendingSpeaker()
                }
        }
    }

    /**
     * Without visits (e.g. without read permission on the planning) the list stays without colours; that is no error.
     */
    private fun observeVisits(user: AppUser) {
        if (visitsJob?.isActive == true) return
        visitsJob = viewModelScope.launch {
            observeVisits.invoke(user)
                .catch { store.update { it.copy(visits = null) } }
                .collect { visits -> store.update { it.copy(visits = visits) } }
        }
    }

    /** Without a talk list the editor shows only the numbers; that is no error. */
    private fun observeCatalog(user: AppUser) {
        if (catalogJob?.isActive == true) return
        catalogJob = viewModelScope.launch {
            observeCatalog.invoke(user)
                .catch { store.update { it.copy(talks = emptyList()) } }
                .collect { talks -> store.update { it.copy(talks = talks) } }
        }
    }
}
