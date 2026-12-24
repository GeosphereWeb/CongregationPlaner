package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupException
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import de.geosphere.congregationplaner.user.domain.model.familyHeadCandidates
import de.geosphere.congregationplaner.user.domain.model.familyOf
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import kotlinx.coroutines.flow.first

/** The [profile] to store and the [relatives] who follow their head into the new service group. */
internal data class MemberAssignments(val profile: MemberProfile, val relatives: List<AppUser> = emptyList())

/**
 * Checks family head and service group of [profile] against the current members (ADR-0032, ADR-0055) and works out who
 * moves along. Whoever joins a family without having a group takes the one of the head. [uid] is `null` for a new
 * person; [replacedUid] is the person without account whose profile the member takes over and who is removed
 * afterwards. Without head and group nothing is read.
 */
internal suspend fun UserRepository.checkedAssignments(
    congregation: CongregationRef,
    uid: String?,
    profile: MemberProfile,
    replacedUid: String? = null,
): Result<MemberAssignments> = runCatching {
    if (profile.serviceGroupRole != null && profile.serviceGroupRole !in profile.allowedServiceGroupRoles) {
        throw ServiceGroupException.RoleNotAllowed()
    }
    if (profile.familyHeadId == null && profile.serviceGroupId == null) return@runCatching MemberAssignments(profile)
    val members = observeMembers(congregation).first()
    val assigned = profile.withGroupOfNewHead(members, uid, replacedUid)
    if (assigned.serviceGroupRole == ServiceGroupRole.LEADER) {
        members.firstOrNull { it.leads(assigned.serviceGroupId) && it.uid != uid && it.uid != replacedUid }
            ?.let { throw ServiceGroupException.LeaderExists(it.label) }
    }
    MemberAssignments(assigned, relativesFollowing(members, uid, assigned.serviceGroupId))
}

private fun AppUser.leads(groupId: String?): Boolean =
    profile.serviceGroupId == groupId && profile.serviceGroupRole == ServiceGroupRole.LEADER

private fun MemberProfile.withGroupOfNewHead(
    members: List<AppUser>,
    uid: String?,
    replacedUid: String?,
): MemberProfile {
    val headId = familyHeadId ?: return this
    val head = familyHeadCandidates(members, uid).firstOrNull { it.uid == headId }
        ?: throw MemberProfileException.InvalidFamily()
    val isKnownRelative = familyOf(members, headId).any { it.uid == uid || it.uid == replacedUid }
    return if (serviceGroupId != null || isKnownRelative) this else copy(serviceGroupId = head.profile.serviceGroupId)
}

/** The family of [headUid] that was in the same group as the head or in none, already moved to [newGroupId]. */
private fun relativesFollowing(members: List<AppUser>, headUid: String?, newGroupId: String?): List<AppUser> {
    val oldGroupId = members.firstOrNull { it.uid == headUid }?.profile?.serviceGroupId
    if (headUid == null || newGroupId == null || newGroupId == oldGroupId) return emptyList()
    return familyOf(members, headUid)
        .filter { it.profile.serviceGroupId == null || it.profile.serviceGroupId == oldGroupId }
        .map { it.copy(profile = it.profile.copy(serviceGroupId = newGroupId, serviceGroupRole = null)) }
}
