package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_chairman_no_permission
import congregationplaner.shared.generated.resources.planning_chairmen_all_speakers
import congregationplaner.shared.generated.resources.planning_missing_members
import congregationplaner.shared.generated.resources.planning_no_chairmen
import congregationplaner.shared.generated.resources.planning_no_member_speakers
import congregationplaner.shared.generated.resources.planning_speaker_sources
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.talkLabel
import org.jetbrains.compose.resources.StringResource

/** The selected talk as text; a freely entered talk only with title, `null` without a talk. */
internal fun slotTalkText(slot: TalkSlot): String? = slot.talkLabel()

/** The selected speaker as text; `null` without a speaker. */
internal fun slotSpeakerText(slot: TalkSlot): String? = slot.speakerDisplayName

/** Hint below the speaker: missing permission, no speakers at all or where one comes from. */
internal fun speakerSupporting(canViewMembers: Boolean, noSpeakers: Boolean, speakerMissing: Boolean): StringResource? =
    when {
        !canViewMembers -> Res.string.planning_missing_members
        noSpeakers -> Res.string.planning_no_member_speakers
        speakerMissing -> Res.string.planning_speaker_sources
        else -> null
    }

/** Hint below the chairman: missing permission, no brothers with appointment or all already speakers. */
internal fun chairmanSupporting(
    canViewMembers: Boolean,
    noChairmen: Boolean,
    noneSelectable: Boolean,
): StringResource? = when {
    !canViewMembers -> Res.string.planning_chairman_no_permission
    noChairmen -> Res.string.planning_no_chairmen
    noneSelectable -> Res.string.planning_chairmen_all_speakers
    else -> null
}
