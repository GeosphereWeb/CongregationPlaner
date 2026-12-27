package de.geosphere.congregationplaner.event.domain.permission

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import dev.zacsweers.metro.Inject

/**
 * The c        ongregation admin of the congregation maintains special events.
 * Note: the binding enforcement happens additionally in the Firestore security rules.
 */
@Inject
class SpecialEventPolicy {
    fun canManage(user: AppUser): Boolean = user.hasRole(CongregationRole.CONGREGATION_ADMIN)

    /** Approved members see the events of their groups; global admins without a member document do not. */
    fun canSeeEvents(user: AppUser): Boolean = user.approved && user.isMember && user.congregation != null
}
