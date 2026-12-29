package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_load_failed
import congregationplaner.shared.generated.resources.planning_source_absences
import congregationplaner.shared.generated.resources.planning_source_congregation
import congregationplaner.shared.generated.resources.planning_source_cutoffs
import congregationplaner.shared.generated.resources.planning_source_event_types
import congregationplaner.shared.generated.resources.planning_source_externals
import congregationplaner.shared.generated.resources.planning_source_members
import congregationplaner.shared.generated.resources.planning_source_suggestions
import congregationplaner.shared.generated.resources.planning_source_talks
import congregationplaner.shared.generated.resources.planning_source_templates
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.congregation.domain.usecase.ObserveOwnCongregationUseCase
import de.geosphere.congregationplaner.event.domain.usecase.ObserveEventTypesUseCase
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.knownText
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.BuildWhatsAppMessagesUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.CheckSlotTalkUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.LoadDeferredRequestsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalSpeakersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObservePlanningSlotsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkMembersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkPlanningSettingsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveTalkPlanningSettingsUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.usecase.ObserveCongregationAbsencesUseCase
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMessageTemplatesUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource

/** The use cases for the lists the editor chooses from and for the cut-off dates of the planning assistant. */
@Suppress("LongParameterList") // a pure bundle of dependencies so that the ViewModel stays manageable
@Inject
class ScheduleReferenceUseCases(
    val observeEventTypes: ObserveEventTypesUseCase,
    val observeTalkCatalog: ObserveCongregationTalksUseCase,
    val observeTalkMembers: ObserveTalkMembersUseCase,
    val observeExternalSpeakers: ObserveExternalSpeakersUseCase,
    val observePlanningSettings: ObserveTalkPlanningSettingsUseCase,
    val savePlanningSettings: SaveTalkPlanningSettingsUseCase,
    val observePlanningSlots: ObservePlanningSlotsUseCase,
    val talkPolicy: TalkSchedulePermissionPolicy,
    val userPolicy: UserPermissionPolicy,
    val observeMessageTemplates: ObserveMessageTemplatesUseCase,
    val buildWhatsAppMessages: BuildWhatsAppMessagesUseCase,
    val observeOwnCongregation: ObserveOwnCongregationUseCase,
    val checkSlotTalk: CheckSlotTalkUseCase,
    val loadDeferredRequests: LoadDeferredRequestsUseCase,
    val observeAbsences: ObserveCongregationAbsencesUseCase,
)

/**
 * Observes event types, talk list, speakers and external speakers as long as the user needs them: the event types for
 * every viewer (for their icons), the talk list only for the planner, the members only with the right to see them.
 */
class ScheduleReferenceDataLoader(
    private val session: TalkScheduleSession,
    private val useCases: ScheduleReferenceUseCases,
) {
    private val jobs = mutableMapOf<Source, Job>()

    private enum class Source(val label: StringResource) {
        EVENT_TYPES(Res.string.planning_source_event_types),
        TALKS(Res.string.planning_source_talks),
        EXTERNAL_SPEAKERS(Res.string.planning_source_externals),
        MEMBERS(Res.string.planning_source_members),
        PLANNING_SETTINGS(Res.string.planning_source_cutoffs),
        PLANNING_SLOTS(Res.string.planning_source_suggestions),
        MESSAGE_TEMPLATES(Res.string.planning_source_templates),
        CONGREGATION(Res.string.planning_source_congregation),
        ABSENCES(Res.string.planning_source_absences),
    }

    fun observe(user: AppUser) {
        val canPlan = useCases.talkPolicy.canPlanTalks(user)
        val canView = useCases.talkPolicy.canViewTalkPlanning(user)
        // Every viewer needs the event types: the list shows their icons.
        keep(Source.EVENT_TYPES, canView, { useCases.observeEventTypes(user) }) { state, types ->
            state.copy(eventTypes = types)
        }
        keep(Source.TALKS, canPlan, { useCases.observeTalkCatalog(user) }) { state, talks -> state.copy(talks = talks) }
        keep(Source.EXTERNAL_SPEAKERS, canView, { useCases.observeExternalSpeakers(user) }) { state, speakers ->
            state.copy(externalSpeakers = speakers)
        }
        keep(Source.PLANNING_SETTINGS, canView, { useCases.observePlanningSettings(user) }) { state, settings ->
            state.copy(planningSettings = settings)
        }
        // Only planners choose speakers and talks, so only they need the slots from the cut-off date.
        keep(Source.PLANNING_SLOTS, canPlan, { useCases.observePlanningSlots(user) }) { state, slots ->
            state.copy(planningSlots = slots)
        }
        val canViewMembers = canView && useCases.userPolicy.canViewMembers(user)
        keep(Source.MEMBERS, canViewMembers, { useCases.observeTalkMembers(user) }) { state, members ->
            state.copy(speakers = members.speakers, chairmen = members.chairmen)
        }
        // Who is away; the rules show this to the same users as the members.
        keep(Source.ABSENCES, canViewMembers, { useCases.observeAbsences(user) }) { state, absences ->
            state.copy(absences = absences)
        }
        keep(Source.MESSAGE_TEMPLATES, canView, { useCases.observeMessageTemplates(user) }) { state, templates ->
            state.copy(messageTemplates = templates)
        }
        // Name and hall address go into the calendar file of a WhatsApp message.
        keep(Source.CONGREGATION, canView, { useCases.observeOwnCongregation(user) }) { state, congregation ->
            state.copy(congregation = congregation)
        }
    }

    private fun TalkScheduleUiState.withoutPersonsFrom(source: Source): TalkScheduleUiState = when (source) {
        Source.EXTERNAL_SPEAKERS -> copy(externalSpeakers = emptyList())
        Source.MEMBERS -> copy(speakers = emptyList(), chairmen = emptyList())
        Source.PLANNING_SLOTS -> copy(planningSlots = emptyList())
        Source.ABSENCES -> copy(absences = emptyList())
        else -> this
    }

    // If the source is already running it stays; without the right it ends. Events and talk list then stay in the state
    // because they apply to the whole country; speakers and external speakers are cleared.
    private fun <T> keep(
        source: Source,
        allowed: Boolean,
        flow: () -> Flow<T>,
        apply: (TalkScheduleUiState, T) -> TalkScheduleUiState,
    ) {
        if (!allowed) {
            jobs.remove(source)?.cancel()
            session.store.update { state -> state.withoutPersonsFrom(source) }
            return
        }
        if (source in jobs) return
        jobs[source] = session.scope.launch {
            flow()
                .catch { exception ->
                    // The flow has ended; without removing it, it would never be started again.
                    jobs.remove(source)
                    val message = exception.knownText() ?: exception.message
                        ?.let { UiText(Res.string.raw_text, listOf(it)) }
                        ?: UiText(Res.string.planning_load_failed, listOf(UiText(source.label)))
                    session.store.update { it.copy(errorMessage = message) }
                }.collect { value -> session.store.update { apply(it, value) } }
        }
    }
}
