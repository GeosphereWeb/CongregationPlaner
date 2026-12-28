package de.geosphere.congregationplaner.user.presentation.management

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_details_save_failed
import congregationplaner.shared.generated.resources.member_invalid_talks
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.presentation.directory.parseTalkNumbers
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.usecase.CreateMemberWithoutAccountUseCase
import de.geosphere.congregationplaner.user.domain.usecase.UpdateMemberProfileUseCase
import de.geosphere.congregationplaner.user.presentation.contact.withinInputLimits
import de.geosphere.congregationplaner.user.presentation.memberMessage
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The use cases of the profile editor. */
@Inject
class MemberEditorUseCases(
    val createMemberWithoutAccount: CreateMemberWithoutAccountUseCase,
    val updateMemberProfile: UpdateMemberProfileUseCase,
)

/** Edits the personal data of a member or records a person without account. */
class MemberEditorHolder(
    private val store: UiStateStore<UserManagementUiState>,
    private val scope: CoroutineScope,
    private val useCases: MemberEditorUseCases,
    private val currentUser: () -> AppUser?,
) {
    /** Opens an empty editor if the user may manage members. */
    fun add() = open(store.value.canManage, MemberEditorState())

    fun edit(member: AppUser) =
        open(store.value.permissionsOf(member).canEditProfile, MemberEditorState(member.profile, member))

    /** Keeps the data consistent, e.g. a child loses the baptism and a non-brother the appointment. */
    fun update(profile: MemberProfile) = store.update { state ->
        state.copy(editor = state.editor?.copy(profile = profile.normalized().withinInputLimits()))
    }

    fun updateTalks(text: String) = store.update { state ->
        state.copy(editor = state.editor?.copy(talksText = text))
    }

    fun cancel() {
        if (!store.value.isSaving) store.update { it.copy(editor = null, errorMessage = null) }
    }

    /** Discards changes but keeps the member open; a new, unsaved person is closed. */
    fun discard() {
        if (store.value.isSaving) return
        store.update { state ->
            val reverted = state.editor?.takeUnless { it.isNew }?.let { MemberEditorState(it.original, it.member) }
            state.copy(editor = reverted, errorMessage = null)
        }
    }

    fun save() {
        val state = store.value
        val editor = state.editor
        val user = currentUser()
        val uid = editor?.member?.uid
        val busy = state.isSaving || uid in state.busyMemberIds
        if (editor == null || user == null || busy) return
        // Whoever is no speaker has no talks; the input then does not count.
        val talks = if (editor.profile.isSpeaker) parseTalkNumbers(editor.talksText) else emptyList()
        if (talks == null) {
            store.update { it.copy(errorMessage = INVALID_TALKS_MESSAGE) }
            return
        }
        val profile = editor.profile.copy(talkNumbers = talks)

        store.update {
            it.copy(isSaving = true, busyMemberIds = it.busyMemberIds + setOfNotNull(uid), errorMessage = null)
        }
        scope.launch {
            val result = if (editor.member == null) {
                useCases.createMemberWithoutAccount(user, profile)
            } else {
                useCases.updateMemberProfile(user, editor.member.copy(profile = profile))
            }
            store.update { current ->
                result.fold(
                    onSuccess = { saved ->
                        val reopened = MemberEditorState(saved.profile, saved)
                        current.withSavedMember(saved).copy(editor = reopened, isSaving = false)
                    },
                    onFailure = { exception ->
                        current.copy(
                            isSaving = false,
                            busyMemberIds = current.busyMemberIds - setOfNotNull(uid),
                            errorMessage = exception.memberMessage(Res.string.member_details_save_failed),
                        )
                    },
                )
            }
        }
    }

    private companion object {
        val INVALID_TALKS_MESSAGE = UiText(Res.string.member_invalid_talks)
    }

    private fun open(allowed: Boolean, editor: MemberEditorState) = store.update {
        if (allowed) {
            it.copy(editor = editor, errorMessage = null)
        } else {
            it.copy(errorMessage = MISSING_PERMISSION_MESSAGE)
        }
    }
}
