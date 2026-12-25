package de.geosphere.congregationplaner.user.domain.permission

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import dev.zacsweers.metro.Inject

/** Why a member's admin role must not be removed. */
enum class AdminRoleLock {
    /** The admin does not lock themselves out. */
    OWN_ROLE,

    /** A congregation keeps at least one approved admin. */
    LAST_ADMIN,
}

/**
 * Permissions for the user management of a congregation.
 * Note: the binding enforcement must additionally happen in the Firestore security rules.
 */
@Inject
class UserPermissionPolicy {

    // May the user approve the members of their congregation and assign roles? Only congregation admins (ADR-0013).
    fun canManageUsers(user: AppUser): Boolean = user.hasRole(CongregationRole.CONGREGATION_ADMIN)

    // May the user read (not change) the members of their congregation? The planners may too (ADR-0012).
    fun canViewMembers(user: AppUser): Boolean = canManageUsers(user) || memberReadingRoles.any(user::hasRole)

    // The roles that may read members; the talk planning helper needs the numbers of the speakers.
    private val memberReadingRoles = setOf(
        CongregationRole.TALK_PLANNER,
        CongregationRole.TASK_PLANNER,
        CongregationRole.TALK_HELPER,
    )

    // May the user read the members of their own service group? Only group leaders and assistants (ADR-0055).
    fun canViewOwnServiceGroup(user: AppUser): Boolean = user.approved &&
        user.isMember &&
        user.profile.serviceGroupId != null &&
        user.profile.serviceGroupRole != null

    // May the user approve or remove this member? The own member is excluded so that no admin locks themselves out.
    fun canEditMember(user: AppUser, member: AppUser): Boolean = canManageUsers(user) && member.uid != user.uid

    // May the user change this member's roles? Unlike the approval also their own; the admin role is additionally
    // protected
    // by [adminRoleLock].
    @Suppress("UnusedParameter")
    fun canEditRoles(user: AppUser, member: AppUser): Boolean = canManageUsers(user)

    /** May the user set or remove [role] on [member]? [members] are all members of the congregation. */
    fun canToggleRole(user: AppUser, member: AppUser, role: CongregationRole, members: List<AppUser>): Boolean =
        canEditRoles(user, member) &&
            (role != CongregationRole.CONGREGATION_ADMIN || adminRoleLock(user, member, members) == null)

    /** Why the admin role of [member] must remain, otherwise `null`. */
    fun adminRoleLock(user: AppUser, member: AppUser, members: List<AppUser>): AdminRoleLock? = when {
        CongregationRole.CONGREGATION_ADMIN !in member.roles -> null
        member.uid == user.uid -> AdminRoleLock.OWN_ROLE
        member.approved && members.count { it.hasRole(CongregationRole.CONGREGATION_ADMIN) } <= 1 ->
            AdminRoleLock.LAST_ADMIN
        else -> null
    }

    // May the user maintain the personal data? It concerns no access, therefore also on the own member.
    @Suppress("UnusedParameter")
    fun canEditProfile(user: AppUser, member: AppUser): Boolean = canManageUsers(user)

    // May the user record persons without their own account (e.g. children)?
    fun canCreateMemberWithoutAccount(user: AppUser): Boolean = canManageUsers(user)
}
