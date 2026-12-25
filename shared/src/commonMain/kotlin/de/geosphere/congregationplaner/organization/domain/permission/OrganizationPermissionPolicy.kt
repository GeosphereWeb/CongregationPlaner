package de.geosphere.congregationplaner.organization.domain.permission

import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject

/**
 * Only global administrators maintain the organization (region to circuit); the rules enforce this additionally.
 */
@Inject
class OrganizationPermissionPolicy {
    fun canManage(user: AppUser): Boolean = user.isGlobalAdmin
}
