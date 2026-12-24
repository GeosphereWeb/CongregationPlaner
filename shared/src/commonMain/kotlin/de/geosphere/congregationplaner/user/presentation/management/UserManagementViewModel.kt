package de.geosphere.congregationplaner.user.presentation.management

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkCatalogUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMembersUseCase
import de.geosphere.congregationplaner.user.domain.usecase.ObserveServiceGroupsUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** What the user management shows: members, service groups and the titles of the talks. */
@Inject
class MemberListUseCases(
    val observeMembers: ObserveMembersUseCase,
    val observeCatalog: ObserveTalkCatalogUseCase,
    val observeServiceGroups: ObserveServiceGroupsUseCase,
)

/**
 * Verwaltung der Mitglieder der Versammlung des angemeldeten Versammlungsadmins. Das ViewModel beobachtet die
 * Mitglieder und Dienstgruppen; Zugang, Profil-Editor, Übernahmen und Dienstgruppen übernehmen die Zustandshalter
 * [access], [editor], [transfer] und [groups] (ADR-0025).
 */
@Inject
class UserManagementViewModel(
    private val listUseCases: MemberListUseCases,
    accessUseCases: MemberAccessUseCases,
    editorUseCases: MemberEditorUseCases,
    transferUseCases: MemberTransferUseCases,
    groupUseCases: ServiceGroupUseCases,
    private val permissionPolicy: UserPermissionPolicy,
) : ViewModel() {
    private var currentUser: AppUser? = null

    // Rechte und Kandidaten zum Verknüpfen werden bei jeder Zustandsänderung neu abgeleitet, damit sie zu Nutzer und
    // Mitgliederliste passen.
    private val store = UiStateStore(UserManagementUiState()) {
        it.copy(
            memberPermissions = memberPermissions(permissionPolicy, currentUser, it.members),
            linkCandidates = transferUseCases.findLinkCandidates(it.members),
        )
    }
    val uiState: StateFlow<UserManagementUiState> = store.state

    val access = MemberAccessHolder(store, viewModelScope, accessUseCases) { currentUser }
    val editor = MemberEditorHolder(store, viewModelScope, editorUseCases) { currentUser }
    val transfer = MemberTransferHolder(store, viewModelScope, transferUseCases) { currentUser }
    val groups = ServiceGroupHolder(store, viewModelScope, groupUseCases) { currentUser }

    private val inviteLinks = InviteLinkCache()
    private var observeJob: Job? = null
    private var observedCongregation: CongregationRef? = null
    private var observing = false

    fun onCurrentUserChanged(user: AppUser) {
        currentUser = user
        val canManage = permissionPolicy.canManageUsers(user)
        // Mitglieder werden nur beobachtet, solange der Nutzer sie verwalten darf.
        val congregation = user.congregation?.takeIf { canManage }
        store.update {
            it.copy(
                currentUserId = user.uid,
                inviteLink = inviteLinks.linkFor(congregation),
                canManage = canManage,
                canTransfer = transfer.canTransfer(user),
                editor = it.editor?.takeIf { canManage },
                groupEditor = it.groupEditor?.takeIf { canManage },
            )
        }
        if (!observing || congregation != observedCongregation) observe(user, congregation)
    }

    fun showList(view: MemberListView) = store.update { it.copy(listView = view) }

    fun dismissError() = store.update { it.copy(errorMessage = null, infoMessage = null) }

    private fun observe(user: AppUser, congregation: CongregationRef?) {
        observeJob?.cancel()
        observedCongregation = congregation
        observing = true
        if (congregation == null) {
            store.update {
                it.copy(
                    members = emptyList(),
                    serviceGroups = emptyList(),
                    talks = emptyList(),
                    isLoading = false,
                )
            }
            return
        }
        store.update { it.copy(isLoading = true) }
        observeJob = viewModelScope.launch {
            launch { collectCatalog(congregation) }
            launch { collectServiceGroups(user) }
            launch { collectMembers(congregation) }
        }
    }

    // Ohne Vortragsliste zeigt der Editor nur die Nummern; das ist kein Fehler.
    private suspend fun collectCatalog(congregation: CongregationRef) =
        listUseCases.observeCatalog(congregation.country)
            .catch { store.update { it.copy(talks = emptyList()) } }
            .collect { talks -> store.update { it.copy(talks = talks) } }

    private suspend fun collectServiceGroups(user: AppUser) = listUseCases.observeServiceGroups(user)
        .catch { exception ->
            val message = exception.message ?: "Dienstgruppen konnten nicht geladen werden."
            store.update { it.copy(errorMessage = message) }
        }.collect { groups -> store.update { it.copy(serviceGroups = groups) } }

    private suspend fun collectMembers(congregation: CongregationRef) = listUseCases.observeMembers(congregation)
        .catch { exception ->
            val message = exception.message ?: "Mitglieder konnten nicht geladen werden."
            store.update { it.copy(isLoading = false, errorMessage = message) }
        }.collect { members ->
            store.update {
                it.copy(
                    members = members,
                    isLoading = false,
                    editor = it.editor?.following(members, it.isSaving),
                )
            }
        }
}

/** Der Link ist bei jedem Verschlüsseln ein anderer; er wird je Versammlung gemerkt, damit nichts springt. */
internal class InviteLinkCache {
    private var congregation: CongregationRef? = null
    private var link: String? = null

    fun linkFor(target: CongregationRef?): String? {
        if (target != congregation) {
            congregation = target
            link = target?.toInviteLink()
        }
        return link
    }
}
