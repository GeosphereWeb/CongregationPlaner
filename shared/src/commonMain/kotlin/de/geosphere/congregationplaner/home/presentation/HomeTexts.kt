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

/** Vortragsnummer und darunter der Titel; ohne Vortrag „Noch nicht geplant“. Der Redner steht darunter. */
internal fun nextTalkText(slot: TalkSlot): String =
    slot.talkNumber?.let { number -> listOfNotNull("Vortrag Nr. $number", slot.talkTitle).joinToString("\n") }
        ?: "Noch nicht geplant"

/** „Nächster“ nur, solange der Redner noch nicht informiert ist; danach steht nur noch „Informiert“. */
internal fun nextTalkBadge(slot: TalkSlot): String? = statusLabel(SlotStatus.NEXT).takeUnless { slot.confirmed }

/** Zweite Marke: „Informiert“, sobald der Redner informiert ist. */
internal fun nextTalkInformedBadge(slot: TalkSlot): String? = statusLabel(SlotStatus.INFORMED).takeIf { slot.confirmed }

/** „2026: 3 Wochenenden noch offen“, „2026: Alles geplant“ oder ohne Termine „2027: Noch keine Termine angelegt“. */
internal fun openWeekendsTitle(year: TalkYearSummary): String = "${year.year}: " + when {
    !year.hasSlots -> "Noch keine Termine angelegt"
    year.openDates.isEmpty() -> "Alles geplant"
    year.openDates.size == 1 -> "1 Wochenende noch offen"
    else -> "${year.openDates.size} Wochenenden noch offen"
}

/** „Nächste Lücke: So, 15. November“; ohne Lücke gibt es keinen Zusatz. */
internal fun openWeekendsDetails(openDates: List<LocalDate>): String? = openDates.firstOrNull()?.let {
    "Nächste Lücke: ${germanWeekdayName(it).take(WEEKDAY_SHORT_LENGTH)}, ${it.day}. ${germanMonthName(it)}"
}

internal fun approvalsTitle(count: Int): String = when (count) {
    0 -> "Keine offenen Freigaben"
    1 -> "1 Freigabe offen"
    else -> "$count Freigaben offen"
}

/** Marke an der Userverwaltung; ohne offene Freigaben gibt es keine. */
internal fun approvalsBadge(count: Int?): String? = count?.takeIf { it > 0 }?.let { "$it offen" }

/**
 * Zeitraum eines Ereignisses auf der Startseite: „Fr, 11. Juni“ für einen Tag, „11.–13. Juni“ im selben Monat,
 * sonst „30. Mai – 2. Juni“. shortcut: ohne Jahr, weil nur kommende Ereignisse erscheinen; bei Ereignissen mehr als
 * ein Jahr im Voraus das Jahr ergänzen.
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
