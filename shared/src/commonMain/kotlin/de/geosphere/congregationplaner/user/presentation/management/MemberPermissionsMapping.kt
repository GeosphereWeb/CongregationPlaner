package de.geosphere.congregationplaner.user.presentation.management

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_lock_last
import congregationplaner.shared.generated.resources.member_lock_own
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.permission.AdminRoleLock
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy

/** The rights of [user] on each of [members], per member ID; none without a user. */
internal fun memberPermissions(
    policy: UserPermissionPolicy,
    user: AppUser?,
    members: List<AppUser>,
): Map<String, MemberPermissions> {
    if (user == null) return emptyMap()
    return members.associate { member ->
        member.uid to MemberPermissions(
            canEdit = policy.canEditMember(user, member),
            canEditProfile = policy.canEditProfile(user, member),
            toggleableRoles = CongregationRole.entries.filterTo(mutableSetOf()) { role ->
                policy.canToggleRole(user, member, role, members)
            },
            adminRoleLockReason = policy.adminRoleLock(user, member, members)?.let(::lockReason),
        )
    }
}

private fun lockReason(lock: AdminRoleLock): UiText = when (lock) {
    AdminRoleLock.OWN_ROLE -> UiText(Res.string.member_lock_own)
    AdminRoleLock.LAST_ADMIN -> UiText(Res.string.member_lock_last)
}
