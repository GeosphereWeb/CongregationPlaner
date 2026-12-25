package de.geosphere.congregationplaner.midweek.domain.permission

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import dev.zacsweers.metro.Inject

/**
 * Permissions for the midweek planning. The congregation admin role alone does not entitle (ADR-0012).
 * Note: the binding enforcement must additionally happen in the Firestore security rules.
 */
@Inject
class MidweekPermissionPolicy {
    fun canPlanMidweek(user: AppUser): Boolean = user.hasRole(CongregationRole.TASK_PLANNER)
}
