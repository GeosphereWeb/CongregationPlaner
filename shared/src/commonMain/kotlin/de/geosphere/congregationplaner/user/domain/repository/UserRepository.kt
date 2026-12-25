package de.geosphere.congregationplaner.user.domain.repository

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import kotlinx.coroutines.flow.Flow

/** Access to the members of a congregation (`…/congregation/{id}/members/{uid}`). */
interface UserRepository {
    /**
     * Reads the member from the server or creates it in [congregation] if it does not exist yet. New members are always
     * created with `approved = false`.
     */
    suspend fun getOrCreateUser(authUser: FirebaseUser, congregation: CongregationRef): Result<AppUser>

    /** Observes the member document; emits `null` while it does not exist. */
    fun observeUser(congregation: CongregationRef, uid: String): Flow<AppUser?>

    /** Checks whether a document exists for [uid] in `admins/{uid}`. */
    suspend fun isGlobalAdmin(uid: String): Result<Boolean>

    /**
     * Observes the contact data of a global admin in their document `admins/{uid}`; an empty profile while they have
     * not
     * maintained any. Global admins have no member document (ADR-0013).
     */
    fun observeGlobalAdminProfile(uid: String): Flow<MemberProfile>

    /**
     * Saves last name, first name, mobile, landline and e-mail addresses of [profile] in the document `admins/{uid}`.
     */
    suspend fun updateGlobalAdminProfile(uid: String, profile: MemberProfile): Result<Unit>

    fun observeMembers(congregation: CongregationRef): Flow<List<AppUser>>

    /** The members of the service group [groupId]; its leader and assistants may read them too (ADR-0055). */
    fun observeServiceGroupMembers(congregation: CongregationRef, groupId: String): Flow<List<AppUser>>

    /** Creates a person without their own account with an ID assigned by Firestore. */
    suspend fun createMemberWithoutAccount(congregation: CongregationRef, profile: MemberProfile): Result<AppUser>

    /** Saves approval and roles; all other fields stay unchanged. */
    suspend fun updateMember(congregation: CongregationRef, member: AppUser): Result<AppUser>

    /** Saves only the personal data ([AppUser.profile]); all other fields stay unchanged. */
    suspend fun updateMemberProfile(congregation: CongregationRef, member: AppUser): Result<AppUser>

    /**
     * Saves only last name, first name, mobile and landline of [member] ([AppUser.profile]); every member may do this
     * in
     * their own document. All other fields stay unchanged.
     */
    suspend fun updateOwnProfile(congregation: CongregationRef, member: AppUser): Result<AppUser>

    suspend fun removeMember(congregation: CongregationRef, uid: String): Result<Unit>
}
