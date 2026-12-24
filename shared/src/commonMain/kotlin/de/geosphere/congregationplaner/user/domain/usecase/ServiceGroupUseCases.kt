package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupException
import de.geosphere.congregationplaner.user.domain.model.memberNameOrder
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.repository.ServiceGroupRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/** The service groups of the own congregation sorted by name; empty and without a query unless [user] is an admin. */
@Inject
class ObserveServiceGroupsUseCase(
    private val repository: ServiceGroupRepository,
    private val policy: UserPermissionPolicy,
) {
    operator fun invoke(user: AppUser): Flow<List<ServiceGroup>> {
        val congregation = user.congregation
        if (congregation == null || !policy.canManageUsers(user)) return flowOf(emptyList())
        return repository.observeServiceGroups(congregation).map { groups -> groups.sortedBy { it.name.lowercase() } }
    }
}

/** Creates or renames a service group; the name is trimmed and unique in the congregation, ignoring the case. */
@Inject
class SaveServiceGroupUseCase(
    private val repository: ServiceGroupRepository,
    private val policy: UserPermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, group: ServiceGroup): Result<ServiceGroup> = runCatching {
        val congregation = user.congregation?.takeIf { policy.canManageUsers(user) }
            ?: throw ServiceGroupException.NotAllowed()
        val cleaned = group.copy(name = group.name.trim())
        if (cleaned.name.length !in 1..ServiceGroup.MAX_NAME_LENGTH) throw ServiceGroupException.InvalidName()
        val others = repository.observeServiceGroups(congregation).first().filter { it.id != cleaned.id }
        if (others.any { it.name.equals(cleaned.name, ignoreCase = true) }) throw ServiceGroupException.DuplicateName()
        repository.save(congregation, cleaned).getOrThrow()
    }
}

/**
 * Deletes a service group. Its members lose group and task first, so nobody points to a deleted group; if that fails
 * halfway, the group stays and deleting can be repeated.
 */
@Inject
class DeleteServiceGroupUseCase(
    private val users: UserRepository,
    private val groups: ServiceGroupRepository,
    private val policy: UserPermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, id: String): Result<Unit> {
        val congregation = user.congregation
        return when {
            congregation == null || !policy.canManageUsers(user) -> Result.failure(ServiceGroupException.NotAllowed())
            id.isBlank() -> Result.failure(IllegalArgumentException("Die Dienstgruppe hat keine ID."))
            else -> runCatching {
                users.observeMembers(congregation).first()
                    .filter { it.profile.serviceGroupId == id }
                    .forEach { member ->
                        val released = member.copy(profile = member.profile.copy(serviceGroupId = null).normalized())
                        users.updateMemberProfile(congregation, released).getOrThrow()
                    }
                groups.delete(congregation, id).getOrThrow()
            }
        }
    }
}

/** The service group of a leader or assistant with its members. */
data class OwnServiceGroup(val name: String, val members: List<AppUser>)

/**
 * The own service group of a leader or assistant (ADR-0055); `null` and without a query for everybody else, and `null`
 * once the group no longer exists.
 */
@Inject
class ObserveOwnServiceGroupUseCase(
    private val users: UserRepository,
    private val groups: ServiceGroupRepository,
    private val policy: UserPermissionPolicy,
) {
    operator fun invoke(user: AppUser): Flow<OwnServiceGroup?> {
        val congregation = user.congregation
        val groupId = user.profile.serviceGroupId
        if (congregation == null || groupId == null || !policy.canViewOwnServiceGroup(user)) return flowOf(null)
        return combine(
            groups.observeServiceGroup(congregation, groupId),
            users.observeServiceGroupMembers(congregation, groupId),
        ) { group, members ->
            group?.let { OwnServiceGroup(it.name, members.sortedWith(memberNameOrder)) }
        }
    }
}
