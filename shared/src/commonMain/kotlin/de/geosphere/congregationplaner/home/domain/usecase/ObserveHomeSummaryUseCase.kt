package de.geosphere.congregationplaner.home.domain.usecase

import de.geosphere.congregationplaner.home.domain.model.HomeSummary
import de.geosphere.congregationplaner.home.domain.model.TalkSummary
import de.geosphere.congregationplaner.home.domain.model.TalkYearSummary
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.upcomingTalkSlots
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkYearUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMembersUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.datetime.LocalDate

/**
 * Observes the data of the home page. Every block is only queried if the policy allows it: the slots for talk
 * planners, the open approvals for congregation admins, the special events and the slots with a week event for
 * approved members.
 */
@Inject
class ObserveHomeSummaryUseCase(
    private val talkPolicy: TalkSchedulePermissionPolicy,
    private val userPolicy: UserPermissionPolicy,
    private val observeTalkYear: ObserveTalkYearUseCase,
    private val observeMembers: ObserveMembersUseCase,
    private val observeHomeEvents: ObserveHomeEventsUseCase,
) {
    operator fun invoke(user: AppUser, today: LocalDate): Flow<HomeSummary> {
        val congregation = user.congregation
        val talk: Flow<TalkSummary?> = if (talkPolicy.canViewTalkPlanning(user) && congregation != null) {
            observeSlots(user, today).map { slots ->
                summarizeTalks(slots, today).copy(asHelper = !talkPolicy.canPlanTalks(user))
            }
        } else {
            flowOf(null)
        }
        val approvals: Flow<Int?> = if (userPolicy.canManageUsers(user) && congregation != null) {
            observeMembers(congregation).map { members -> members.count { it.hasAccount && !it.approved } }
        } else {
            flowOf(null)
        }
        return combine(talk, approvals, observeHomeEvents(user, today)) { talkSummary, pending, events ->
            HomeSummary(talkSummary, pending, events)
        }
    }

    /** The current and the following year. */
    private fun observeSlots(user: AppUser, today: LocalDate): Flow<List<TalkSlot>> =
        combine(observeTalkYear(user, today.year), observeTalkYear(user, today.year + 1)) { current, next ->
            current + next
        }
}

/**
 * The next slot and the gaps in the current and the following year. Slots in the past and cancelled slots do not
 * count; a slot is open if the talk (number or free topic) or the speaker is missing or it is requested.
 */
internal fun summarizeTalks(slots: List<TalkSlot>, today: LocalDate): TalkSummary {
    val upcoming = slots.upcomingTalkSlots(today)
    return TalkSummary(
        nextSlot = upcoming.firstOrNull(),
        years = listOf(today.year, today.year + 1).map { year ->
            TalkYearSummary(
                year = year,
                openDates = upcoming
                    .filter { it.date.year == year && (!it.hasTalk || !it.hasSpeaker || it.isRequested) }
                    .map { it.date },
                hasSlots = slots.any { it.date.year == year },
            )
        },
    )
}
