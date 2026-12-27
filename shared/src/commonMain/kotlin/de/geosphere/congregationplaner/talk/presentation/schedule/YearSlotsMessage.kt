package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_many_dates
import congregationplaner.shared.generated.resources.planning_many_dates_dative
import congregationplaner.shared.generated.resources.planning_one_date
import congregationplaner.shared.generated.resources.planning_time_changed
import congregationplaner.shared.generated.resources.planning_time_unchanged
import congregationplaner.shared.generated.resources.planning_year_all_exist
import congregationplaner.shared.generated.resources.planning_year_created
import congregationplaner.shared.generated.resources.planning_year_created_some
import de.geosphere.congregationplaner.congregation.presentation.toInputValue
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.usecase.YearSlotsResult
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.StringResource

/** Feedback after "create year": how many slots are new and how many already existed. */
internal fun yearSlotsMessage(year: Int, result: YearSlotsResult): UiText = when {
    result.created == 0 -> UiText(Res.string.planning_year_all_exist, listOf(year, dates(result.alreadyExisting)))
    result.alreadyExisting == 0 -> UiText(Res.string.planning_year_created, listOf(dates(result.created), year))
    else -> UiText(
        Res.string.planning_year_created_some,
        listOf(dates(result.created), year, result.alreadyExisting),
    )
}

/** Feedback after "change time": on how many slots the new time was set. */
internal fun yearTimeMessage(year: Int, changed: Int, time: LocalTime): UiText = when (changed) {
    0 -> UiText(Res.string.planning_time_unchanged, listOf(year, time.toInputValue()))
    else -> UiText(
        Res.string.planning_time_changed,
        listOf(dates(changed, Res.string.planning_many_dates_dative), year, time.toInputValue()),
    )
}

private fun dates(count: Int, many: StringResource = Res.string.planning_many_dates): UiText =
    if (count == 1) UiText(Res.string.planning_one_date) else UiText(many, listOf(count))
