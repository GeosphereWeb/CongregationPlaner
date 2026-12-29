package de.geosphere.congregationplaner.user.domain.permission

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import dev.zacsweers.metro.Inject

/**
 * Who may record absences (ADR-0060): approved members their own, admins and planners those of every member.
 * Note: the binding enforcement must additionally happen in the Firestore security rules.
 */
@Inject
class AbsencePolicy {
    private val managerRoles = setOf(
        CongregationRole.CONGREGATION_ADMIN,
        CongregationRole.TALK_PLANNER,
        CongregationRole.TASK_PLANNER,
    )

    fun isManager(user: AppUser): Boolean = managerRoles.any(user::hasRole)

    fun canEdit(user: AppUser, memberId: String): Boolean =
        isManager(user) || (user.approved && user.isMember && user.uid == memberId)
}
