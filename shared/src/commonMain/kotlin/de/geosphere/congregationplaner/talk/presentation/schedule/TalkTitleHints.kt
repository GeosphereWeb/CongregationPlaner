package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.usecase.SlotTalkCheck

/** Hint on the slot when its talk has no valid title version on the slot day (ADR-0046). */
internal fun unavailableTalkHint(number: Int): String =
    "Nr. $number ist am Termintag nicht verfügbar; bitte prüfen, ob er gehalten werden kann."

/** Hint on the slot when the own congregation has disabled its talk. */
internal fun disabledTalkHint(number: Int): String =
    "Nr. $number ist für eure Versammlung abgeschaltet; bitte prüfen, ob er gehalten werden kann."

/** The hint about the talk of a slot from its [check]; `null` if the talk is valid. */
internal fun talkCheckHint(check: SlotTalkCheck): String? =
    check.inactiveNumber?.let(::unavailableTalkHint) ?: check.disabledNumber?.let(::disabledTalkHint)
