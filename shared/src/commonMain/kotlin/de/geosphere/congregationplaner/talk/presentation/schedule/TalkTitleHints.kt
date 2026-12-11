package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.usecase.SlotTalkCheck

/** Hinweis am Termin, wenn sein Vortrag am Tag des Termins keine gültige Titelvariante hat (ADR-0046). */
internal fun unavailableTalkHint(number: Int): String =
    "Nr. $number ist am Termintag nicht verfügbar; bitte prüfen, ob er gehalten werden kann."

/** Hinweis am Termin, wenn die eigene Versammlung seinen Vortrag abgeschaltet hat. */
internal fun disabledTalkHint(number: Int): String =
    "Nr. $number ist für eure Versammlung abgeschaltet; bitte prüfen, ob er gehalten werden kann."

/** Der Hinweis zum Vortrag eines Termins aus seiner [check]; `null`, wenn der Vortrag gilt. */
internal fun talkCheckHint(check: SlotTalkCheck): String? =
    check.inactiveNumber?.let(::unavailableTalkHint) ?: check.disabledNumber?.let(::disabledTalkHint)
