package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.adminContact
import de.geosphere.congregationplaner.user.domain.repository.AdminContactRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository

/**
 * Keeps the publicly readable admin contacts in line with the members. Firestore knows no read view on single fields;
 * therefore the name of every approved admin is additionally in `adminContacts`, so that users without approval know
 * whom to contact.
 *
 * The order prevents that an error keeps listing a former admin: whoever loses the admin status first loses the
 * contact; whoever gets it is saved first and published afterwards.
 */
internal class AdminContactSyncingUserRepository(
    private val users: UserRepository,
    private val contacts: AdminContactRepository,
) : UserRepository by users {
    override suspend fun getOrCreateUser(authUser: FirebaseUser, congregation: CongregationRef): Result<AppUser> =
        users.getOrCreateUser(authUser, congregation).onSuccess { user ->
            // Best effort: fills or corrects the contact of existing admins at sign-in.
            user.adminContact()?.let { contacts.putAdminContact(congregation, it) }
        }

    override suspend fun updateMember(congregation: CongregationRef, member: AppUser): Result<AppUser> {
        val contact = member.adminContact()
        if (contact == null) {
            contacts.deleteAdminContact(congregation, member.uid).getOrElse { return Result.failure(it) }
        }
        val updated = users.updateMember(congregation, member).getOrElse { return Result.failure(it) }
        if (contact != null) contacts.putAdminContact(congregation, contact).getOrElse { return Result.failure(it) }
        return Result.success(updated)
    }

    override suspend fun updateMemberProfile(congregation: CongregationRef, member: AppUser): Result<AppUser> {
        val updated = users.updateMemberProfile(congregation, member).getOrElse { return Result.failure(it) }
        val contact = member.adminContact()
        if (contact != null) contacts.putAdminContact(congregation, contact).getOrElse { return Result.failure(it) }
        return Result.success(updated)
    }

    // An admin who changes their name takes the publicly readable contact along.
    override suspend fun updateOwnProfile(congregation: CongregationRef, member: AppUser): Result<AppUser> {
        val updated = users.updateOwnProfile(congregation, member).getOrElse { return Result.failure(it) }
        val contact = member.adminContact()
        if (contact != null) contacts.putAdminContact(congregation, contact).getOrElse { return Result.failure(it) }
        return Result.success(updated)
    }

    override suspend fun removeMember(congregation: CongregationRef, uid: String): Result<Unit> {
        contacts.deleteAdminContact(congregation, uid).getOrElse { return Result.failure(it) }
        return users.removeMember(congregation, uid)
    }
}

internal fun UserRepository.withAdminContacts(contacts: AdminContactRepository): UserRepository =
    AdminContactSyncingUserRepository(this, contacts)
