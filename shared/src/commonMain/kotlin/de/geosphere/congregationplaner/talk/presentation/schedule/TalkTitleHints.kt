package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_talk_disabled
import congregationplaner.shared.generated.resources.planning_talk_unavailable
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.usecase.SlotTalkCheck

/** Hint on the slot when its talk has no valid title version on the slot day (ADR-0046). */
internal fun unavailableTalkHint(number: Int): UiText = UiText(Res.string.planning_talk_unavailable, listOf(number))

/** Hint on the slot when the own congregation has disabled its talk. */
internal fun disabledTalkHint(number: Int): UiText = UiText(Res.string.planning_talk_disabled, listOf(number))

/** The hint about the talk of a slot from its [check]; `null` if the talk is valid. */
internal fun talkCheckHint(check: SlotTalkCheck): UiText? =
    check.inactiveNumber?.let(::unavailableTalkHint) ?: check.disabledNumber?.let(::disabledTalkHint)
