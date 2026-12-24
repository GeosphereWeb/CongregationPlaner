package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.congregation.domain.usecase.ObserveOwnCongregationUseCase
import de.geosphere.congregationplaner.event.domain.usecase.ObserveEventTypesUseCase
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.usecase.BuildWhatsAppMessagesUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.CheckSlotTalkUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveCongregationTalksUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveExternalSpeakersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObservePlanningSlotsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkMembersUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.ObserveTalkPlanningSettingsUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveTalkPlanningSettingsUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMessageTemplatesUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch

/** Die UseCases für die Listen, aus denen der Editor wählt, und für die Stichtage des Planungsassistenten. */
@Suppress("LongParameterList") // ein reines Bündel der Abhängigkeiten, damit das ViewModel überschaubar bleibt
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
)

/**
 * Beobachtet Ereignisarten, Vortragsliste, Redner und externe Redner, solange der Nutzer sie braucht: die
 * Ereignisarten jeder Betrachter (für ihre Icons), die Vortragsliste nur der Planer, die Mitglieder nur mit dem Recht,
 * sie einzusehen.
 */
class ScheduleReferenceDataLoader(
    private val session: TalkScheduleSession,
    private val useCases: ScheduleReferenceUseCases,
) {
    private val jobs = mutableMapOf<Source, Job>()

    private enum class Source(val label: String) {
        EVENT_TYPES("Ereignisarten"),
        TALKS("Vortragsliste"),
        EXTERNAL_SPEAKERS("Externe Redner"),
        MEMBERS("Redner und Vorsitzende"),
        PLANNING_SETTINGS("Stichtage"),
        PLANNING_SLOTS("Termine für die Vorschläge"),
        MESSAGE_TEMPLATES("WhatsApp-Vorlagen"),
        CONGREGATION("Versammlung"),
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
        // Nur Planer wählen Redner und Vorträge aus, also brauchen nur sie die Termine ab dem Stichtag.
        keep(Source.PLANNING_SLOTS, canPlan, { useCases.observePlanningSlots(user) }) { state, slots ->
            state.copy(planningSlots = slots)
        }
        val canViewMembers = canView && useCases.userPolicy.canViewMembers(user)
        keep(Source.MEMBERS, canViewMembers, { useCases.observeTalkMembers(user) }) { state, members ->
            state.copy(speakers = members.speakers, chairmen = members.chairmen)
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
        else -> this
    }

    // Läuft die Quelle schon, bleibt sie; ohne Recht endet sie. Ereignisse und Vortragsliste bleiben dann im Zustand,
    // weil sie für das ganze Land gelten; Redner und externe Redner werden geleert.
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
                    // Der Flow ist beendet; ohne Entfernen würde er nie wieder gestartet.
                    jobs.remove(source)
                    val message = exception.message ?: "${source.label} konnten nicht geladen werden."
                    session.store.update { it.copy(errorMessage = message) }
                }.collect { value -> session.store.update { apply(it, value) } }
        }
    }
}
