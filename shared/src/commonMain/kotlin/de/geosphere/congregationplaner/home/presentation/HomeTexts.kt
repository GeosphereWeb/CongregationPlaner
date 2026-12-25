package de.geosphere.congregationplaner.home.presentation

import de.geosphere.congregationplaner.home.domain.model.HomeEvent
import de.geosphere.congregationplaner.home.domain.model.TalkYearSummary
import de.geosphere.congregationplaner.presentation.navigation.germanDayAndMonth
import de.geosphere.congregationplaner.presentation.navigation.germanMonthName
import de.geosphere.congregationplaner.presentation.navigation.germanWeekdayName
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.schedule.SlotStatus
import de.geosphere.congregationplaner.talk.presentation.schedule.statusLabel
import kotlinx.datetime.LocalDate

private const val WEEKDAY_SHORT_LENGTH = 2

internal const val NO_NEXT_TALK_TITLE = "Kein Termin geplant"
internal const val NO_NEXT_TALK_DETAILS = "Lege in der Planung am Wochenende einen Termin an."

internal fun nextTalkTitle(slot: TalkSlot): String = germanDayAndMonth(slot.date)

/** Talk number and below it the title; without a talk "Noch nicht geplant". The speaker is below that. */
internal fun nextTalkText(slot: TalkSlot): String =
    slot.talkNumber?.let { number -> listOfNotNull("Vortrag Nr. $number", slot.talkTitle).joinToString("\n") }
        ?: "Noch nicht geplant"

/** "Nächster" only while the speaker is not informed yet; after that only "Informiert" is shown. */
internal fun nextTalkBadge(slot: TalkSlot): String? = statusLabel(SlotStatus.NEXT).takeUnless { slot.confirmed }

/** Second badge: "Informiert" as soon as the speaker is informed. */
internal fun nextTalkInformedBadge(slot: TalkSlot): String? = statusLabel(SlotStatus.INFORMED).takeIf { slot.confirmed }

/** "2026: 3 Wochenenden noch offen", "2026: Alles geplant" or without slots "2027: Noch keine Termine angelegt". */
internal fun openWeekendsTitle(year: TalkYearSummary): String = "${year.year}: " + when {
    !year.hasSlots -> "Noch keine Termine angelegt"
    year.openDates.isEmpty() -> "Alles geplant"
    year.openDates.size == 1 -> "1 Wochenende noch offen"
    else -> "${year.openDates.size} Wochenenden noch offen"
}

/** "Nächste Lücke: So, 15. November"; without a gap there is no addition. */
internal fun openWeekendsDetails(openDates: List<LocalDate>): String? = openDates.firstOrNull()?.let {
    "Nächste Lücke: ${germanWeekdayName(it).take(WEEKDAY_SHORT_LENGTH)}, ${it.day}. ${germanMonthName(it)}"
}

internal fun approvalsTitle(count: Int): String = when (count) {
    0 -> "Keine offenen Freigaben"
    1 -> "1 Freigabe offen"
    else -> "$count Freigaben offen"
}

/** Badge on the user management; without open approvals there is none. */
internal fun approvalsBadge(count: Int?): String? = count?.takeIf { it > 0 }?.let { "$it offen" }

/**
 * Period of an event on the home page: "Fr, 11. Juni" for one day, "11.–13. Juni" within a month, otherwise
 * "30. Mai – 2. Juni". shortcut: without year because only upcoming events appear; add the year for events more than
 * a year ahead.
 */
internal fun eventDatesText(event: HomeEvent): String {
    val start = event.startDate
    val end = event.endDate
    return when {
        event.isSingleDay -> "${germanWeekdayName(
            start,
        ).take(WEEKDAY_SHORT_LENGTH)}, ${start.day}. ${germanMonthName(start)}"
        start.month == end.month && start.year == end.year -> "${start.day}.–${end.day}. ${germanMonthName(end)}"
        else -> "${start.day}. ${germanMonthName(start)} – ${end.day}. ${germanMonthName(end)}"
    }
}

internal fun talkSectionLabel(asHelper: Boolean): String =
    if (asHelper) "Als Vortragsplanungs-Helfer" else "Als Vortragsplaner"
