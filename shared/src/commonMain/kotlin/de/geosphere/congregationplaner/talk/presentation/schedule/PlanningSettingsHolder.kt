package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_cutoffs_not_saved
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * Changes the cut-off dates of the planning assistant of the congregation and saves them immediately; `null` lifts the
 * block. The display follows immediately, the stored values come back via the observation.
 */
class PlanningSettingsHolder(
    private val session: TalkScheduleSession,
    private val useCases: ScheduleReferenceUseCases,
) {
    private val store get() = session.store

    fun setSpeakerFreeSince(date: LocalDate?) = change { it.copy(speakerFreeSince = date) }

    fun setTalkFreeSince(date: LocalDate?) = change { it.copy(talkFreeSince = date) }

    private fun change(update: (TalkPlanningSettings) -> TalkPlanningSettings) {
        val user = session.allowedUser() ?: return
        val settings = update(store.value.planningSettings)
        store.update { it.copy(planningSettings = settings, errorMessage = null) }
        session.scope.launch {
            useCases.savePlanningSettings(user, settings)
                .onFailure { session.fail(it, Res.string.planning_cutoffs_not_saved) }
        }
    }
}
