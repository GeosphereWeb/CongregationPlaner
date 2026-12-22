package de.geosphere.congregationplaner.talk.presentation.history

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.usecase.FrequencyGroup
import de.geosphere.congregationplaner.talk.domain.usecase.SpeakerTalkDays
import de.geosphere.congregationplaner.talk.domain.usecase.TalkHistoryRow
import de.geosphere.congregationplaner.talk.presentation.common.RecencyBadge
import de.geosphere.congregationplaner.talk.presentation.common.dateText
import de.geosphere.congregationplaner.talk.presentation.common.recencyBadgeOf
import de.geosphere.congregationplaner.talk.presentation.common.text
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus

/** Überschrift einer Häufigkeitsgruppe, z. B. „3× gehalten“. */
internal val FrequencyGroup.title: String get() = if (count == 0) "Noch nie gehalten" else "$count× gehalten"

/** Die Tage, an denen der Redner den Vortrag gehalten hat, z. B. `So, 25.10.2026, So, 08.11.2026`. */
internal fun SpeakerTalkDays.daysText(): String = days.joinToString(", ") { it.toDisplayText() }

/** True, wenn [talk] in der Vortragsliste steht, aber am [today] nicht verfügbar ist. */
internal fun isInactive(talk: Talk?, today: LocalDate): Boolean = talk?.isAvailableOn(today) == false

/**
 * Warum [talk] am [today] nicht frei zur Planung ist, mit Zeitraum; `null`, wenn er frei ist oder nicht in der Liste
 * steht. Die Landespause geht vor, dann die Gültigkeit der Titel, dann die Pause der Versammlung.
 */
internal fun blockedReason(talk: Talk?, today: LocalDate): String? {
    val countryPause = talk?.pause?.takeIf { it.covers(today) }
    return when {
        talk == null -> null
        countryPause != null -> "Land: ${countryPause.text()}"
        talk.versions.none { it.covers(today) } -> titleReason(talk, today)
        else -> talk.congregationPause?.takeIf { it.covers(today) }?.let { "Versammlung: ${it.text()}" }
    }
}

/** Kein Titel gilt am [today]: der nächste Beginn, sonst der erste Tag nach dem letzten Ende. */
private fun titleReason(talk: Talk, today: LocalDate): String {
    val nextStart = talk.versions.mapNotNull { it.validFrom }.filter { it > today }.minOrNull()
    val lastEnd = talk.versions.mapNotNull { it.validTo }.filter { it < today }.maxOrNull()
    return when {
        nextStart != null -> "Titel gültig ab ${nextStart.dateText()}"
        lastEnd != null -> "Titel nicht mehr gültig seit ${lastEnd.plus(1, DateTimeUnit.DAY).dateText()}"
        else -> "nicht in der Vortragsliste"
    }
}

/** Der Chip „wie lange her“ zur Zeile: letzter Tag und Zahl aller Tage aus der Historie (CP-191). */
internal fun TalkHistoryRow.badge(today: LocalDate): RecencyBadge =
    recencyBadgeOf(entry?.lastHeldOn, entry?.heldOn?.size ?: 0, today)
