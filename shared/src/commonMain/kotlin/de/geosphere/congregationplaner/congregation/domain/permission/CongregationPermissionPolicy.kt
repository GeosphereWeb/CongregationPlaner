package de.geosphere.congregationplaner.congregation.domain.permission

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import dev.zacsweers.metro.Inject

/**
 * Permissions for congregation metadata. Only global administrators may create and delete. The name may be changed by
 * global administrators and the approved congregation admins of the own congregation; the meeting times are changed
 * only by the congregation admin (ADR-0013).
 * Note: the binding enforcement must additionally happen in the Firestore security rules.
 */
@Inject
class CongregationPermissionPolicy {

    // May the user create new congregations at all?
    fun canCreate(user: AppUser): Boolean = user.isGlobalAdmin

    // May the user edit this congregation (name)? Global admins any, congregation admins only their own.
    fun canEdit(user: AppUser, congregation: CongregationMetadata): Boolean =
        user.isGlobalAdmin || canEditMeetingTimes(user, congregation)

    // May the user change the meeting times? Only the approved congregation admin of the own congregation.
    fun canEditMeetingTimes(user: AppUser, congregation: CongregationMetadata): Boolean =
        user.hasRole(CongregationRole.CONGREGATION_ADMIN) &&
            congregation.id.isNotBlank() &&
            user.congregation?.congregationId == congregation.id

    // May the user delete this congregation?
    @Suppress("UnusedParameter")
    fun canDelete(user: AppUser, congregation: CongregationMetadata): Boolean = user.isGlobalAdmin

    // Global UI visibility for list views where no concrete congregation is selected yet
    fun canManageGeneral(user: AppUser): Boolean = user.isGlobalAdmin
}
