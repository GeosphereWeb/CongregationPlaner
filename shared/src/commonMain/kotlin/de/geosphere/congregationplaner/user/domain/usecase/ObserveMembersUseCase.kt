package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.memberNameOrder
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Observes the members of a congregation; users not yet approved are at the top, then sorted by family and first name.
 * Persons without account never wait for approval.
 */
@Inject
class ObserveMembersUseCase(private val repository: UserRepository) {
    operator fun invoke(congregation: CongregationRef): Flow<List<AppUser>> = repository.observeMembers(congregation)
        .map { members -> members.sortedWith(memberOrder) }

    private companion object {
        val memberOrder = compareBy<AppUser> { !it.hasAccount || it.approved }
            .then(memberNameOrder)
    }
}
