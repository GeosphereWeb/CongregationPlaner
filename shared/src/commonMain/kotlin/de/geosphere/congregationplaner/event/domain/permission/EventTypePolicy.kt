package de.geosphere.congregationplaner.event.domain.permission

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import dev.zacsweers.metro.Inject

/**
 * All approved members see event types (ADR-0036); the congregation admin maintains them, the talk planner may create
 * missing ones during an import. Note: the binding enforcement happens additionally in the security rules.
 */
@Inject
class EventTypePolicy {
    fun canView(user: AppUser): Boolean = user.approved && user.isMember && user.congregation != null

    fun canManage(user: AppUser): Boolean = user.hasRole(CongregationRole.CONGREGATION_ADMIN)

    fun canCreate(user: AppUser): Boolean = canManage(user) || user.hasRole(CongregationRole.TALK_PLANNER)
}
