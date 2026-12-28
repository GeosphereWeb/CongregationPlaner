package de.geosphere.congregationplaner.user.presentation.management

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_adopt_failed
import congregationplaner.shared.generated.resources.member_adopt_failure
import congregationplaner.shared.generated.resources.member_adopted_many
import congregationplaner.shared.generated.resources.member_adopted_one
import congregationplaner.shared.generated.resources.member_link_failed
import congregationplaner.shared.generated.resources.member_linked
import congregationplaner.shared.generated.resources.member_load_speakers_failed
import congregationplaner.shared.generated.resources.member_not_adopted
import congregationplaner.shared.generated.resources.text_two_lines
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalDirectoryUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.usecase.AdoptVisitingSpeakersUseCase
import de.geosphere.congregationplaner.user.domain.usecase.AdoptionFailure
import de.geosphere.congregationplaner.user.domain.usecase.FindLinkCandidatesUseCase
import de.geosphere.congregationplaner.user.domain.usecase.LinkMemberAccountUseCase
import de.geosphere.congregationplaner.user.domain.usecase.MemberTransferPolicy
import de.geosphere.congregationplaner.user.domain.usecase.SpeakerAdoption
import de.geosphere.congregationplaner.user.presentation.memberMessage
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** A speaker from the directory to choose: "Berg, Lea" and their congregation. */
data class SpeakerChoice(val id: String, val name: String, val congregation: String)

/**
 * Selection of the speakers who become members; [speakers] is empty while the directory loads. [congregationFilter]
 * limits the list to one congregation, `null` shows all.
 */
data class AdoptSpeakersDialogState(
    val speakers: List<SpeakerChoice> = emptyList(),
    val selected: Set<String> = emptySet(),
    val isLoading: Boolean = true,
    val isWorking: Boolean = false,
    val congregationFilter: String? = null,
) {
    val canConfirm: Boolean get() = selected.isNotEmpty() && !isWorking

    /** The congregations of the speakers, alphabetically, without empty names. */
    val congregations: List<String>
        get() = speakers.map { it.congregation }.filter(String::isNotBlank).distinct().sortedBy { it.lowercase() }

    val visibleSpeakers: List<SpeakerChoice>
        get() = congregationFilter?.let { filter -> speakers.filter { it.congregation == filter } } ?: speakers

    /** Switches the filter; hidden speakers lose their selection so that nothing hidden is taken over. */
    fun filteredBy(congregation: String?): AdoptSpeakersDialogState {
        val next = copy(congregationFilter = congregation)
        val visibleIds = next.visibleSpeakers.mapTo(mutableSetOf()) { it.id }
        return next.copy(selected = selected intersect visibleIds)
    }
}

/** Linking [account] with a person without account; [selectedPersonId] is the chosen person. */
data class LinkAccountDialogState(
    val account: AppUser,
    val selectedPersonId: String? = null,
    val isWorking: Boolean = false,
) {
    val canConfirm: Boolean get() = selectedPersonId != null && !isWorking
}

/** The use cases for taking over and linking. */
@Inject
class MemberTransferUseCases(
    val observeDirectory: ObserveExternalDirectoryUseCase,
    val adoptSpeakers: AdoptVisitingSpeakersUseCase,
    val linkAccount: LinkMemberAccountUseCase,
    val policy: MemberTransferPolicy,
    val findLinkCandidates: FindLinkCandidatesUseCase,
)

/** Take speakers from the directory over as members and link accounts with persons without account. */
class MemberTransferHolder(
    private val store: UiStateStore<UserManagementUiState>,
    private val scope: CoroutineScope,
    private val useCases: MemberTransferUseCases,
    private val currentUser: () -> AppUser?,
) {
    private var speakers: List<VisitingSpeaker> = emptyList()

    fun canTransfer(user: AppUser): Boolean = useCases.policy.canTransfer(user)

    fun openAdopt() {
        val user = currentUser()?.takeIf(::canTransfer) ?: return
        store.update { it.copy(adoptDialog = AdoptSpeakersDialogState(), infoMessage = null) }
        scope.launch {
            runCatching { useCases.observeDirectory(user).first() }.fold(
                onSuccess = { directory ->
                    speakers = directory.speakers
                    store.update { state ->
                        state.copy(
                            adoptDialog = state.adoptDialog?.copy(
                                speakers = speakerChoices(directory),
                                isLoading = false,
                            ),
                        )
                    }
                },
                onFailure = { error ->
                    store.update {
                        it.copy(
                            adoptDialog = null,
                            errorMessage = error.memberMessage(Res.string.member_load_speakers_failed),
                        )
                    }
                },
            )
        }
    }

    fun toggleSpeaker(id: String) = store.update { state ->
        val dialog = state.adoptDialog ?: return@update state
        val selected = if (id in dialog.selected) dialog.selected - id else dialog.selected + id
        state.copy(adoptDialog = dialog.copy(selected = selected))
    }

    fun filterCongregation(congregation: String?) = store.update { state ->
        val dialog = state.adoptDialog?.takeUnless { it.isWorking } ?: return@update state
        state.copy(adoptDialog = dialog.filteredBy(congregation))
    }

    fun closeAdopt() = store.update { it.copy(adoptDialog = it.adoptDialog?.takeIf { dialog -> dialog.isWorking }) }

    fun adopt() {
        val user = currentUser() ?: return
        val dialog = store.value.adoptDialog?.takeIf { it.canConfirm } ?: return
        val chosen = speakers.filter { it.id in dialog.selected }
        store.update { it.copy(adoptDialog = dialog.copy(isWorking = true)) }
        scope.launch {
            val result = useCases.adoptSpeakers(user, chosen)
            store.update { state ->
                result.fold(
                    onSuccess = { adoption ->
                        state.copy(
                            adoptDialog = null,
                            infoMessage = adoptionMessage(adoption),
                            errorMessage = adoptionFailureMessage(adoption.failures),
                        )
                    },
                    onFailure = { error ->
                        state.copy(
                            adoptDialog = null,
                            errorMessage = error.memberMessage(Res.string.member_adopt_failed),
                        )
                    },
                )
            }
        }
    }

    fun openLink(account: AppUser) {
        if (currentUser()?.let(::canTransfer) != true || !account.hasAccount) return
        store.update { it.copy(linkDialog = LinkAccountDialogState(account), infoMessage = null) }
    }

    fun selectPerson(id: String) = store.update { state ->
        state.copy(linkDialog = state.linkDialog?.copy(selectedPersonId = id))
    }

    fun closeLink() = store.update { it.copy(linkDialog = it.linkDialog?.takeIf { dialog -> dialog.isWorking }) }

    fun link() {
        val user = currentUser() ?: return
        val dialog = store.value.linkDialog?.takeIf { it.canConfirm } ?: return
        val person = store.value.members.firstOrNull { it.uid == dialog.selectedPersonId } ?: return
        store.update { it.copy(linkDialog = dialog.copy(isWorking = true)) }
        scope.launch {
            val result = useCases.linkAccount(user, dialog.account, person)
            store.update { state ->
                result.fold(
                    onSuccess = { linked -> state.afterLink(linked, person) },
                    onFailure = { error ->
                        state.copy(linkDialog = null, errorMessage = error.memberMessage(Res.string.member_link_failed))
                    },
                )
            }
        }
    }
}

/** After linking: the account with the new data, without the person without account; an open editor shows it. */
internal fun UserManagementUiState.afterLink(linked: AppUser, person: AppUser): UserManagementUiState {
    val saved = withSavedMember(linked)
    return saved.copy(
        members = saved.members.filterNot { it.uid == person.uid },
        editor = editor?.let { if (it.member?.uid == linked.uid) MemberEditorState(linked.profile, linked) else it },
        linkDialog = null,
        infoMessage = UiText(Res.string.member_linked, listOf(linked.label)),
    )
}

/** The speakers of the directory with the name of their congregation, sorted by name. */
internal fun speakerChoices(directory: ExternalDirectory): List<SpeakerChoice> {
    val congregations = directory.congregations.associate { it.id to it.name }
    return directory.speakers.map { speaker ->
        SpeakerChoice(
            id = speaker.id,
            name = listOf(speaker.lastName, speaker.firstName).filter(String::isNotBlank).joinToString(", "),
            congregation = congregations[speaker.congregationId].orEmpty(),
        )
    }.sortedBy { it.name.lowercase() }
}

/** One line per speaker that could not be taken over, `null` if there is none. */
internal fun adoptionFailureMessage(failures: List<AdoptionFailure>): UiText? = failures
    .map {
        val reason = it.cause.messageOr(Res.string.member_not_adopted)
        UiText(Res.string.member_adopt_failure, listOf(it.speaker, reason))
    }
    .reduceOrNull { all, line -> UiText(Res.string.text_two_lines, listOf(all, line)) }

internal fun adoptionMessage(adoption: SpeakerAdoption): UiText? = when (adoption.adopted.size) {
    0 -> null
    1 -> UiText(Res.string.member_adopted_one)
    else -> UiText(Res.string.member_adopted_many, listOf(adoption.adopted.size))
}
