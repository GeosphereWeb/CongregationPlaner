package de.geosphere.congregationplaner.home.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.home_as_talk_helper
import congregationplaner.shared.generated.resources.home_as_talk_planner
import congregationplaner.shared.generated.resources.home_badge_informed
import congregationplaner.shared.generated.resources.home_badge_next
import congregationplaner.shared.generated.resources.home_next_gap
import congregationplaner.shared.generated.resources.home_not_planned
import congregationplaner.shared.generated.resources.home_talk_number
import congregationplaner.shared.generated.resources.home_year_all_planned
import congregationplaner.shared.generated.resources.home_year_no_dates
import congregationplaner.shared.generated.resources.home_year_one_open
import congregationplaner.shared.generated.resources.home_year_open
import de.geosphere.congregationplaner.home.domain.model.HomeEvent
import de.geosphere.congregationplaner.home.domain.model.TalkYearSummary
import de.geosphere.congregationplaner.presentation.text.DateTexts
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.rawText
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

internal fun nextTalkTitle(slot: TalkSlot, dates: DateTexts): String = dates.weekdayDayMonth(slot.date)

/** Talk number (or the free title, or "not planned") and the title that goes below it; the speaker is below that. */
internal fun nextTalkText(slot: TalkSlot): Pair<UiText, String?> {
    // A talk entered by hand has a title but no number.
    val number = slot.talkNumber
        ?: return (slot.talkTitle?.let(::rawText) ?: UiText(Res.string.home_not_planned)) to null
    return UiText(Res.string.home_talk_number, listOf(number)) to slot.talkTitle
}

/** The title, if there is one, goes on the line below the number. */
internal fun nextTalkBody(number: String, title: String?): String = listOfNotNull(number, title).joinToString("\n")

/** "Next" only while the speaker is not informed yet; after that only "Informed" is shown. */
internal fun nextTalkBadge(slot: TalkSlot): UiText? = UiText(Res.string.home_badge_next).takeUnless { slot.confirmed }

/** Second badge: "Informed" as soon as the speaker is informed. */
internal fun nextTalkInformedBadge(slot: TalkSlot): UiText? =
    UiText(Res.string.home_badge_informed).takeIf { slot.confirmed }

/** "2026: 3 Wochenenden noch offen", "2026: Alles geplant" or without slots "2027: Noch keine Termine angelegt". */
internal fun openWeekendsTitle(year: TalkYearSummary): UiText = when {
    !year.hasSlots -> UiText(Res.string.home_year_no_dates, listOf(year.year))
    year.openDates.isEmpty() -> UiText(Res.string.home_year_all_planned, listOf(year.year))
    year.openDates.size == 1 -> UiText(Res.string.home_year_one_open, listOf(year.year))
    else -> UiText(Res.string.home_year_open, listOf(year.year, year.openDates.size))
}

/** "Nächste Lücke: So, 15. November"; without a gap there is no addition. */
internal fun openWeekendsDetails(openDates: List<LocalDate>, dates: DateTexts): UiText? =
    openDates.firstOrNull()?.let { UiText(Res.string.home_next_gap, listOf(dates.shortWeekdayDayMonth(it))) }

/**
 * Period of an event on the home page: "Fr, 11. Juni" for one day, "11.–13. Juni" within a month, otherwise
 * "30. Mai – 2. Juni". shortcut: without year because only upcoming events appear; add the year for events more than
 * a year ahead.
 */
internal fun eventDatesText(event: HomeEvent, dates: DateTexts): String = if (event.isSingleDay) {
    dates.shortWeekdayDayMonth(event.startDate)
} else {
    dates.range(event.startDate, event.endDate)
}

internal fun talkSectionLabel(asHelper: Boolean): StringResource =
    if (asHelper) Res.string.home_as_talk_helper else Res.string.home_as_talk_planner
