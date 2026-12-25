package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeaker
import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeakers
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate

/**
 * The speakers who have the talk [talkNumber] in their list, as invitation suggestions: external speakers excluded from
 * planning are missing; whoever was never with us comes first, then whoever has not been here the longest.
 */
@Inject
class FindPotentialSpeakersUseCase {
    operator fun invoke(
        talkNumber: Int,
        externals: List<ExternalSpeaker>,
        members: List<Speaker>,
        visits: SpeakerVisitIndex,
    ): PotentialSpeakers = PotentialSpeakers(
        external = externals
            .filter { talkNumber in it.talkNumbers && !it.excludedFromPlanning }
            .map { speaker ->
                val visit = visits.external[speaker.id]
                PotentialSpeaker(
                    target = RequestTarget(talkNumber, externalSpeakerId = speaker.id),
                    name = nameOf(speaker.lastName, speaker.firstName),
                    congregation = speaker.congregationName,
                    lastVisit = visit?.lastVisit,
                    visitCount = visit?.count ?: 0,
                    ranking = speaker.ranking,
                    contact = SpeakerContact(speaker.mobilePhone, speaker.landlinePhone, speaker.email),
                )
            }.sortedWith(inviteOrder),
        members = members
            .filter { talkNumber in it.talkNumbers }
            .map { member ->
                val visit = visits.members[member.memberId]
                PotentialSpeaker(
                    target = RequestTarget(talkNumber, memberId = member.memberId),
                    name = nameOf(member.lastName, member.firstName),
                    congregation = null,
                    lastVisit = visit?.lastVisit,
                    visitCount = visit?.count ?: 0,
                    ranking = 0,
                    contact = SpeakerContact(member.mobilePhone, member.landlinePhone),
                )
            }.sortedWith(inviteOrder),
    )

    private fun nameOf(lastName: String, firstName: String) =
        listOf(lastName, firstName).filter(String::isNotBlank).joinToString(", ")

    // nullsFirst: whoever was never here comes first.
    private val inviteOrder = compareBy<PotentialSpeaker, LocalDate?>(nullsFirst()) { it.lastVisit }
        .thenBy { it.name }
}
