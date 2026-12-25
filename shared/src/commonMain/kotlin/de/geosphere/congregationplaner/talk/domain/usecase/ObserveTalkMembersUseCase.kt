package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.MemberRef
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMembersUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map

/**
 * Speakers (members with `isSpeaker`) and chairmen (brothers with appointment) of the congregation, each with family
 * name and sorted by name. Both come from one shared observation of the members. Reading the members requires admin
 * rights or a planner role (ADR-0012), otherwise the rules deny it.
 */
@Inject
class ObserveTalkMembersUseCase(private val observeMembers: ObserveMembersUseCase) {
    operator fun invoke(user: AppUser): Flow<TalkMembers> = user.congregation?.let { congregation ->
        observeMembers(congregation).map { members ->
            val named = members.filter { it.profile.lastName.isNotBlank() }
            TalkMembers(
                speakers = named.filter { it.profile.isSpeaker }.toRefs(),
                chairmen = named.filter { it.profile.canBeChairman }.toRefs(),
            )
        }
    } ?: emptyFlow()

    private fun List<AppUser>.toRefs(): List<MemberRef> = map {
        with(it.profile) { MemberRef(it.uid, lastName, firstName, mobilePhone, landlinePhone, talkNumbers) }
    }.sortedWith(compareBy({ it.lastName.lowercase() }, { it.firstName.lowercase() }))
}
