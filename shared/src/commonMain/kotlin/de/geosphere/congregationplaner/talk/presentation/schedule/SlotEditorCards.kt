package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_chairman
import congregationplaner.shared.generated.resources.planning_change
import congregationplaner.shared.generated.resources.planning_choose
import congregationplaner.shared.generated.resources.planning_choose_speaker
import congregationplaner.shared.generated.resources.planning_no_chairman
import congregationplaner.shared.generated.resources.planning_no_speaker
import congregationplaner.shared.generated.resources.planning_no_talk
import congregationplaner.shared.generated.resources.planning_no_week_event
import congregationplaner.shared.generated.resources.planning_speaker
import congregationplaner.shared.generated.resources.planning_talk
import congregationplaner.shared.generated.resources.planning_talk_cancelled_hint
import congregationplaner.shared.generated.resources.planning_week_event
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.event.presentation.eventTypeIcon
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.card.FieldCard
import de.geosphere.congregationplaner.ui.form.FieldActions
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

private val ACTION_HEIGHT = 44.dp

/** Selection, removal and jump of a field card of the editor. */
internal class CardActions(val onPick: () -> Unit, val onRemove: () -> Unit, val onOpen: () -> Unit)

/** Selection of the week event as menu: there is at most one per week. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WeekEventDropdown(slot: TalkSlot, eventTypes: List<EventType>, onSelect: (EventType?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = weekEventSelection(slot, stringResource(Res.string.planning_no_week_event)),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(Res.string.planning_week_event)) },
            leadingIcon = slotEventIcon(slot, eventTypes)?.let { icon -> { WeekEventIcon(icon) } },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.planning_no_week_event)) },
                onClick = {
                    onSelect(null)
                    expanded = false
                },
            )
            eventTypes.forEach { event ->
                DropdownMenuItem(
                    text = { Text(event.name) },
                    leadingIcon = { WeekEventIcon(event.icon) },
                    onClick = {
                        onSelect(event)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun WeekEventIcon(icon: String) {
    Icon(painterResource(eventTypeIcon(icon)), contentDescription = null, Modifier.size(20.dp))
}

/** The talk; with [historyTalk] a tap on the card leads to the talk history. */
@Composable
internal fun TalkCard(slot: TalkSlot, talkText: String?, talkHint: String?, historyTalk: Int?, actions: CardActions) {
    FieldCard(
        label = stringResource(Res.string.planning_talk),
        value = talkText ?: stringResource(Res.string.planning_no_talk),
        supporting = withLinkHint(
            if (slot.talkCancelled) {
                stringResource(Res.string.planning_talk_cancelled_hint)
            } else {
                talkHint
            },
            historyTalk?.let { stringResource(TALK_LINK_HINT) },
        ),
        missing = talkText == null && !slot.talkCancelled,
        onClick = historyTalk?.let { actions.onOpen },
        action = {
            FieldActions(
                changeLabel = stringResource(
                    if (talkText == null) Res.string.planning_choose else Res.string.planning_change,
                ),
                enabled = !slot.talkCancelled,
                onChange = actions.onPick,
                onRemove = if (talkText != null) actions.onRemove else null,
            )
        },
    )
}

/** The speaker; with [directorySpeaker] a tap on the card leads to their entry in the speaker list. */
@Composable
internal fun SpeakerCard(
    slot: TalkSlot,
    speakerText: String?,
    supporting: String?,
    directorySpeaker: String?,
    actions: CardActions,
) {
    val speakerMissing = speakerText == null && !slot.talkCancelled
    FieldCard(
        label = stringResource(Res.string.planning_speaker),
        value = speakerText ?: stringResource(Res.string.planning_no_speaker),
        supporting = withLinkHint(supporting, directorySpeaker?.let { stringResource(SPEAKER_LINK_HINT) }),
        missing = speakerMissing,
        onClick = directorySpeaker?.let { actions.onOpen },
        action = {
            if (speakerMissing) {
                PrimaryButton(
                    stringResource(Res.string.planning_choose_speaker),
                    actions.onPick,
                    height = ACTION_HEIGHT,
                )
            } else {
                FieldActions(
                    changeLabel = stringResource(
                        if (speakerText == null) Res.string.planning_choose else Res.string.planning_change,
                    ),
                    enabled = !slot.talkCancelled,
                    onChange = actions.onPick,
                    onRemove = if (speakerText != null) actions.onRemove else null,
                )
            }
        },
    )
}

@Composable
internal fun ChairmanCard(
    slot: TalkSlot,
    supporting: String?,
    canPick: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
) {
    FieldCard(
        label = stringResource(Res.string.planning_chairman),
        value = slot.chairman?.displayName ?: stringResource(Res.string.planning_no_chairman),
        supporting = supporting,
        action = {
            FieldActions(
                changeLabel = stringResource(
                    if (slot.chairman == null) Res.string.planning_choose else Res.string.planning_change,
                ),
                enabled = canPick,
                onChange = onPick,
                onRemove = if (slot.chairman != null) onRemove else null,
            )
        },
    )
}

@ThemePreviews
@Composable
private fun SlotEditorCardsPreview() = PreviewThemeWrapper {
    val slot = TalkSlot(
        LocalDate(2026, 11, 22),
        LocalTime(17, 30),
        talkNumber = 12,
        talkTitle = "Der Weg zum Glück",
        externalSpeakerId = "e1",
        speakerLastName = "Extern",
        speakerFirstName = "Eva",
        speakerCongregation = "Nord",
    )
    val actions = CardActions({}, {}, {})
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val kongress = EventType("kongress", "Kongress", cancelsTalk = true, icon = "ic_cp_arena_duo")
        WeekEventDropdown(slot, listOf(kongress), {})
        WeekEventDropdown(slot.copy(weekEventId = "kongress", weekEventName = "Kongress"), listOf(kongress), {})
        // Saved: both cards lead on.
        TalkCard(slot, slotTalkText(slot), talkHint = null, historyTalk = 12, actions = actions)
        SpeakerCard(slot, slotSpeakerText(slot), supporting = null, directorySpeaker = "e1", actions = actions)
        // Unsaved or empty: no jump, the speaker is missing.
        TalkCard(
            slot,
            slotTalkText(slot),
            talkHint = unavailableTalkHint(12).resolve(),
            historyTalk = null,
            actions = actions,
        )
        TalkCard(
            slot,
            slotTalkText(slot),
            talkHint = disabledTalkHint(12).resolve(),
            historyTalk = null,
            actions = actions,
        )
        SpeakerCard(
            slot,
            speakerText = null,
            supporting = speakerSupporting(canViewMembers = true, noSpeakers = false, speakerMissing = true)
                ?.let { stringResource(it) },
            directorySpeaker = null,
            actions = actions,
        )
        ChairmanCard(
            slot,
            supporting = chairmanSupporting(canViewMembers = true, noChairmen = true, noneSelectable = true)
                ?.let { stringResource(it) },
            canPick = false,
            onPick = {},
            onRemove = {},
        )
    }
}
