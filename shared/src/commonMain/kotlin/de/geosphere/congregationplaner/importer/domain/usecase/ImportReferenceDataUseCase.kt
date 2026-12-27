package de.geosphere.congregationplaner.importer.domain.usecase

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.import_subject_talk
import congregationplaner.shared.generated.resources.import_subject_week_event
import de.geosphere.congregationplaner.importer.domain.model.ImportPlan
import de.geosphere.congregationplaner.importer.domain.model.ImportReport
import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
import de.geosphere.congregationplaner.talk.domain.usecase.SaveTalkUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.SaveWeekEventUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject

/** Writes week events and the talk catalog of [CountryRef]; both need a global admin. */
@Inject
class ImportReferenceDataUseCase(private val saveEvent: SaveWeekEventUseCase, private val saveTalk: SaveTalkUseCase) {
    suspend operator fun invoke(
        user: AppUser,
        country: CountryRef,
        events: ImportPlan<WeekEvent>,
        talks: ImportPlan<Talk>,
    ): ImportReport {
        val eventReport = write(events, {
            UiText(Res.string.import_subject_week_event, listOf(it.name))
        }) { saveEvent(user, country, it) }.report
        val talkReport = write(talks, {
            UiText(Res.string.import_subject_talk, listOf(it.number))
        }) { saveTalk(user, country, it) }.report
        return eventReport + talkReport
    }
}
