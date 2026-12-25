package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.talkLabel

/** The selected talk as text; a freely entered talk only with title, `null` without a talk. */
internal fun slotTalkText(slot: TalkSlot): String? = slot.talkLabel()

/** The selected speaker as text; `null` without a speaker. */
internal fun slotSpeakerText(slot: TalkSlot): String? = slot.speakerDisplayName

/** Hint below the speaker: missing permission, no speakers at all or where one comes from. */
internal fun speakerSupporting(canViewMembers: Boolean, noSpeakers: Boolean, speakerMissing: Boolean): String? = when {
    !canViewMembers -> "Ohne die Berechtigung „Mitglieder einsehen“ stehen nur externe Redner zur Auswahl."
    noSpeakers -> "Noch kein Mitglied ist als Redner markiert (Userverwaltung)."
    speakerMissing -> "Aus der eigenen Versammlung oder aus „Externe Redner“"
    else -> null
}

/** Hint below the chairman: missing permission, no brothers with appointment or all already speakers. */
internal fun chairmanSupporting(canViewMembers: Boolean, noChairmen: Boolean, noneSelectable: Boolean): String? = when {
    !canViewMembers ->
        "Dir fehlt die Berechtigung „Mitglieder einsehen“, deshalb können keine Vorsitzenden geladen werden."
    noChairmen -> "Kein Bruder mit Dienstamt (Ältester oder Dienstamtgehilfe) mit Namen gefunden."
    noneSelectable -> "Alle Brüder mit Dienstamt sind schon als Redner eingeteilt."
    else -> null
}
