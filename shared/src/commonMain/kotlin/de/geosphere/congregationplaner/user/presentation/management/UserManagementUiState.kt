package de.geosphere.congregationplaner.user.presentation.management

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_landline
import congregationplaner.shared.generated.resources.member_mobile
import congregationplaner.shared.generated.resources.member_no_permission
import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.presentation.state.followLatest
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.presentation.directory.toText
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.Family
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupMembers
import de.geosphere.congregationplaner.user.domain.model.familyHeadCandidates
import de.geosphere.congregationplaner.user.domain.model.familyOf
import de.geosphere.congregationplaner.user.domain.model.familyOverview
import de.geosphere.congregationplaner.user.domain.model.serviceGroupOverview

/**
 * The personal data being edited; [member] is `null` while a new person without account is being created. [talksText]
 * is the input of the talk numbers; it is converted to numbers only when saving.
 */
data class MemberEditorState(
    val profile: MemberProfile = MemberProfile(),
    val member: AppUser? = null,
    val original: MemberProfile = profile,
    val talksText: String = profile.talkNumbers.toText(),
) {
    val isNew: Boolean get() = member == null
    val isDirty: Boolean get() = profile != original || talksText != original.talkNumbers.toText()
}

/**
 * The family in the editor (ADR-0032): the chosen head, the selectable heads and, if the member is a head themselves,
 * their family. A head cannot be assigned to another, [candidates] is then empty.
 */
data class EditorFamily(
    val head: AppUser? = null,
    val candidates: List<AppUser> = emptyList(),
    val relatives: List<AppUser> = emptyList(),
) {
    val isHead: Boolean get() = relatives.isNotEmpty()
    val relativesText: String get() = relatives.joinToString(", ") { it.label }

    /** The phone numbers of the head, who is the contact person of the family. */
    val headPhones: List<UiText>
        get() = listOfNotNull(
            head?.profile?.mobilePhone?.takeIf(String::isNotBlank)?.let {
                UiText(Res.string.member_mobile, listOf(it))
            },
            head?.profile?.landlinePhone?.takeIf(String::isNotBlank)?.let {
                UiText(Res.string.member_landline, listOf(it))
            },
        )
}

/** The family view: whoever is [waiting] for approval and has no family stays on top, like in the list of persons. */
data class FamilyList(val waiting: List<AppUser>, val families: List<Family>, val withoutFamily: List<AppUser>)

/** The service group view; [waiting] stays on top as in [FamilyList]. */
data class ServiceGroupList(
    val waiting: List<AppUser>,
    val groups: List<ServiceGroupMembers>,
    val withoutGroup: List<AppUser>,
)

/** What the signed-in user may do with a member; by default nothing. */
data class MemberPermissions(
    /** Approve and remove. */
    val canEdit: Boolean = false,
    val canEditProfile: Boolean = false,
    val toggleableRoles: Set<CongregationRole> = emptySet(),
    /** Why the admin role stays, otherwise `null`. */
    val adminRoleLockReason: UiText? = null,
)

data class UserManagementUiState(
    val members: List<AppUser> = emptyList(),
    val listView: MemberListView = MemberListView.PERSONS,
    val currentUserId: String? = null,
    val inviteLink: String? = null,
    val isLoading: Boolean = true,
    /** Members for whom a change is being saved. */
    val busyMemberIds: Set<String> = emptySet(),
    override val errorMessage: UiText? = null,
    val canManage: Boolean = false,
    /** The rights derived from the policy per member ID. */
    val memberPermissions: Map<String, MemberPermissions> = emptyMap(),
    val editor: MemberEditorState? = null,
    override val isSaving: Boolean = false,
    /** May take over speakers and link accounts (congregation admin with talk planner role). */
    val canTransfer: Boolean = false,
    val adoptDialog: AdoptSpeakersDialogState? = null,
    val linkDialog: LinkAccountDialogState? = null,
    val infoMessage: UiText? = null,
    /** Persons without account that an account can be linked with (derived by the ViewModel via the use case). */
    val linkCandidates: List<AppUser> = emptyList(),
    /** The talk list so that the editor shows the titles for a speaker's numbers. */
    val talks: List<Talk> = emptyList(),
    /** The service groups of the congregation, sorted by name. */
    val serviceGroups: List<ServiceGroup> = emptyList(),
    val groupEditor: ServiceGroupEditorState? = null,
) : ListDetailState {
    override val hasDetail: Boolean get() = editor != null

    /** Approval and roles change immediately; therefore the state from the list applies to the selected member. */
    val selectedMember: AppUser?
        get() = editor?.member?.let { selected -> members.firstOrNull { it.uid == selected.uid } ?: selected }

    val familyList: FamilyList
        get() {
            val overview = familyOverview(members)
            val (waiting, others) = overview.singles.partition { it.isPending }
            return FamilyList(waiting, overview.families, others)
        }

    val groupList: ServiceGroupList
        get() {
            val overview = serviceGroupOverview(serviceGroups, members)
            val (waiting, others) = overview.unassigned.partition { it.isPending }
            return ServiceGroupList(waiting, overview.groups, others)
        }

    /** The number of members of the opened service group. */
    val groupEditorMemberCount: Int
        get() = groupEditor?.group?.let { group -> members.count { it.profile.serviceGroupId == group.id } } ?: 0

    fun groupOf(member: AppUser): ServiceGroup? = serviceGroups.firstOrNull { it.id == member.profile.serviceGroupId }

    val editorFamily: EditorFamily
        get() {
            val uid = editor?.member?.uid
            return EditorFamily(
                head = editor?.profile?.familyHeadId?.let { head -> members.firstOrNull { it.uid == head } },
                candidates = familyHeadCandidates(members, uid),
                relatives = uid?.let { familyOf(members, it) }.orEmpty(),
            )
        }

    fun permissionsOf(member: AppUser): MemberPermissions = memberPermissions[member.uid] ?: MemberPermissions()

    /** A member opens for editing unless the right is missing or a change is being saved. */
    fun canOpen(member: AppUser): Boolean = permissionsOf(member).canEditProfile && member.uid !in busyMemberIds

    /** "Link with person without account" exists only for accounts and only if there is such a person. */
    fun canLink(member: AppUser): Boolean = canTransfer && member.hasAccount && linkCandidates.isNotEmpty()

    /** Takes a saved member into the list: replaces it or appends it. */
    fun withSavedMember(saved: AppUser): UserManagementUiState = copy(
        members = if (members.any { it.uid == saved.uid }) {
            members.map { if (it.uid == saved.uid) saved else it }
        } else {
            members + saved
        },
        busyMemberIds = busyMemberIds - saved.uid,
    )
}

internal val MISSING_PERMISSION_MESSAGE = UiText(Res.string.member_no_permission)

/** Follows changes from outside as long as nothing is changed in the editor and nothing is being saved (CP-218). */
internal fun MemberEditorState.following(members: List<AppUser>, isSaving: Boolean): MemberEditorState =
    followLatest(member, members.find { it.uid == member?.uid }, isDirty || isSaving)
        ?.let { MemberEditorState(it.profile, it) } ?: this
