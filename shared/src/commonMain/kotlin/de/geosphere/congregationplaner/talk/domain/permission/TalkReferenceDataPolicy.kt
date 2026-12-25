package de.geosphere.congregationplaner.talk.domain.permission

import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject

/**
 * Permission for maintaining the talk list and the week events of a country; they apply to all congregations of the
 * country, so only global administrators may change them.
 * Note: the binding enforcement must additionally happen in the Firestore security rules.
 */
@Inject
class TalkReferenceDataPolicy {
    fun canManage(user: AppUser): Boolean = user.isGlobalAdmin
}
