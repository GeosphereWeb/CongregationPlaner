package de.geosphere.congregationplaner.user.testing

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

internal val testCongregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")

internal fun testAuthUser(
    uid: String = "uid-1",
    email: String? = "user@example.com",
    emailVerified: Boolean = true,
): FirebaseUser = object : FirebaseUser {
    override val uid: String = uid
    override val email: String? = email
    override val displayName: String? = null
    override val idToken: String? = null
    override val emailVerified: Boolean = emailVerified
}

/** In-Memory-[UserRepository]; Fehler lassen sich pro Operation über die `*Result`-Felder einstellen. */
internal class FakeUserRepository(user: AppUser? = null, members: List<AppUser> = emptyList()) : UserRepository {
    val user = MutableStateFlow(user)
    val members = MutableStateFlow(members)

    var getOrCreateResult: Result<AppUser>? = null
    var globalAdminResult: Result<Boolean> = Result.success(false)
    var createResult: Result<Unit> = Result.success(Unit)
    var updateResult: Result<Unit> = Result.success(Unit)
    var updateProfileResult: Result<Unit> = Result.success(Unit)
    var updateOwnProfileResult: Result<Unit> = Result.success(Unit)
    var removeResult: Result<Unit> = Result.success(Unit)
    val adminProfile = MutableStateFlow(MemberProfile())
    var updateGlobalAdminProfileResult: Result<Unit> = Result.success(Unit)

    var loadCount = 0
        private set
    var requestedCongregation: CongregationRef? = null
        private set
    val createdMembers = mutableListOf<AppUser>()
    val updatedMembers = mutableListOf<AppUser>()
    val updatedProfiles = mutableListOf<AppUser>()
    val updatedOwnProfiles = mutableListOf<AppUser>()
    val removedUids = mutableListOf<String>()
    val updatedGlobalAdminProfiles = mutableListOf<Pair<String, MemberProfile>>()

    override suspend fun getOrCreateUser(authUser: FirebaseUser, congregation: CongregationRef): Result<AppUser> {
        loadCount++
        requestedCongregation = congregation
        return getOrCreateResult ?: Result.success(checkNotNull(user.value))
    }

    override fun observeUser(congregation: CongregationRef, uid: String): Flow<AppUser?> = user

    override suspend fun isGlobalAdmin(uid: String): Result<Boolean> = globalAdminResult

    override fun observeGlobalAdminProfile(uid: String): Flow<MemberProfile> = adminProfile

    override suspend fun updateGlobalAdminProfile(uid: String, profile: MemberProfile): Result<Unit> =
        updateGlobalAdminProfileResult.onSuccess {
            updatedGlobalAdminProfiles += uid to profile
            adminProfile.value = profile
        }

    override fun observeMembers(congregation: CongregationRef): Flow<List<AppUser>> {
        requestedCongregation = congregation
        return members
    }

    override fun observeServiceGroupMembers(congregation: CongregationRef, groupId: String): Flow<List<AppUser>> =
        observeMembers(congregation).map { members -> members.filter { it.profile.serviceGroupId == groupId } }

    override suspend fun createMemberWithoutAccount(
        congregation: CongregationRef,
        profile: MemberProfile,
    ): Result<AppUser> = createResult.map {
        val member = AppUser(
            uid = "created-${createdMembers.size + 1}",
            congregation = congregation,
            hasAccount = false,
            profile = profile,
        )
        createdMembers += member
        member
    }

    override suspend fun updateMember(congregation: CongregationRef, member: AppUser): Result<AppUser> =
        updateResult.map {
            updatedMembers += member
            member
        }

    override suspend fun updateMemberProfile(congregation: CongregationRef, member: AppUser): Result<AppUser> =
        updateProfileResult.map {
            updatedProfiles += member
            member
        }

    override suspend fun updateOwnProfile(congregation: CongregationRef, member: AppUser): Result<AppUser> =
        updateOwnProfileResult.map {
            updatedOwnProfiles += member
            member
        }

    override suspend fun removeMember(congregation: CongregationRef, uid: String): Result<Unit> =
        removeResult.onSuccess { removedUids += uid }
}
