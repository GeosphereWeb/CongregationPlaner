package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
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
import congregationplaner.shared.generated.resources.planning_choose_chairman
import congregationplaner.shared.generated.resources.planning_deferred_deleted
import congregationplaner.shared.generated.resources.planning_delete
import congregationplaner.shared.generated.resources.planning_delete_slot
import congregationplaner.shared.generated.resources.planning_delete_slot_question
import congregationplaner.shared.generated.resources.planning_informed
import congregationplaner.shared.generated.resources.planning_note
import congregationplaner.shared.generated.resources.planning_own_congregation
import congregationplaner.shared.generated.resources.planning_speaker_open
import congregationplaner.shared.generated.resources.planning_talk_cancelled
import congregationplaner.shared.generated.resources.planning_time
import congregationplaner.shared.generated.resources.planning_update_title
import congregationplaner.shared.generated.resources.slot_delete_message
import congregationplaner.shared.generated.resources.status_not_planned
import congregationplaner.shared.generated.resources.status_planned
import de.geosphere.congregationplaner.congregation.presentation.MeetingTimeInput
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.presentation.text.rememberDateTexts
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.Chairman
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.absentNames
import de.geosphere.congregationplaner.talk.domain.usecase.SlotTalkCheck
import de.geosphere.congregationplaner.talk.presentation.common.rememberToday
import de.geosphere.congregationplaner.talk.presentation.picker.MemberPickerDialog
import de.geosphere.congregationplaner.talk.presentation.picker.SpeakerActions
import de.geosphere.congregationplaner.talk.presentation.picker.SpeakerPickerDialog
import de.geosphere.congregationplaner.talk.presentation.picker.TalkPickerDialog
import de.geosphere.congregationplaner.talk.presentation.picker.offeredBy
import de.geosphere.congregationplaner.talk.presentation.picker.offering
import de.geosphere.congregationplaner.talk.presentation.picker.offeringMembers
import de.geosphere.congregationplaner.talk.presentation.picker.selectedSpeakerTalks
import de.geosphere.congregationplaner.talk.presentation.requests.deferredHint
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.chip.StatusChip
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.ui.form.DeleteEntryButton
import de.geosphere.congregationplaner.ui.form.SwitchRow
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.absentOn
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

@Composable
@Suppress("LongParameterList", "LongMethod")
internal fun TalkSlotEditor(
    editor: TalkSlotEditorState,
    eventTypes: List<EventType>,
    speakers: List<Speaker>,
    chairmen: List<Chairman>,
    externalSpeakers: List<ExternalSpeaker>,
    canViewMembers: Boolean,
    isSaving: Boolean,
    onChange: (TalkSlot) -> Unit,
    onRequestedChange: (Boolean) -> Unit,
    onSelectWeekEvent: (EventType?) -> Unit,
    onSelectTalk: (Talk?) -> Unit,
    speakerActions: SpeakerActions,
    onSelectChairman: (Chairman?) -> Unit,
    onOpenHistory: (Int) -> Unit,
    onOpenSpeaker: (String) -> Unit,
    onDelete: () -> Unit,
    onOpenRequest: (String) -> Unit = {},
    absences: List<Absence>,
) {
    val slot = editor.slot
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTalkPicker by remember { mutableStateOf(false) }
    var showSpeakerPicker by remember { mutableStateOf(false) }
    var showChairmanPicker by remember { mutableStateOf(false) }
    // Whoever is already chairman cannot be speaker, and vice versa.
    val selectableSpeakers = speakers.filterNot { it.memberId == slot.chairmanMemberId }
    val selectableChairmen = chairmen.filterNot { it.memberId == slot.speakerMemberId }
    val speakerText = slotSpeakerText(slot)
    val talkText = slotTalkText(slot)
    val talkCheck = editor.talkCheck
    val historyTalk = editor.historyTalkNumber(isSaving)
    val directorySpeaker = editor.directorySpeakerId(isSaving)

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TalkDateInput(slot.date, onDateChange = { onChange(slot.copy(date = it)) })
        AbsenceMarker(slot.absentNames(absences))
        MeetingTimeInput(stringResource(Res.string.planning_time), slot.time, onTimeChange = {
            onChange(slot.copy(time = it))
        })

        WeekEventDropdown(slot, eventTypes, onSelectWeekEvent)
        SwitchRow(stringResource(Res.string.planning_talk_cancelled), slot.talkCancelled) {
            onChange(slot.copy(talkCancelled = it))
        }

        TalkCard(
            slot = slot,
            talkText = talkText,
            talkHint = talkCheckHint(talkCheck)?.resolve(),
            historyTalk = historyTalk,
            actions = CardActions(
                onPick = { showTalkPicker = true },
                onRemove = { onSelectTalk(null) },
                onOpen = { historyTalk?.let(onOpenHistory) },
            ),
        )
        talkCheck.outdatedTitle?.let { title ->
            SecondaryButton(
                text = stringResource(Res.string.planning_update_title, title),
                onClick = { onChange(slot.copy(talkTitle = title)) },
                enabled = !isSaving,
            )
        }

        SpeakerCard(
            slot = slot,
            speakerText = speakerText,
            supporting = speakerSupporting(
                canViewMembers = canViewMembers,
                noSpeakers = speakers.isEmpty() && externalSpeakers.isEmpty(),
                speakerMissing = speakerText == null && !slot.talkCancelled,
            )?.let { stringResource(it) },
            directorySpeaker = directorySpeaker,
            actions = CardActions(
                onPick = { showSpeakerPicker = true },
                onRemove = { speakerActions.onSelectMember(null) },
                onOpen = { directorySpeaker?.let(onOpenSpeaker) },
            ),
        )

        editor.deferred?.let {
            Text(deferredHint(it).resolve(), color = NightColors.Gold)
            if (editor.deletesDeferred) {
                Text(
                    stringResource(Res.string.planning_deferred_deleted),
                    color = NightColors.Gold,
                )
            }
        }

        ChairmanCard(
            slot = slot,
            supporting = chairmanSupporting(canViewMembers, chairmen.isEmpty(), selectableChairmen.isEmpty())
                ?.let { stringResource(it) },
            canPick = canViewMembers && selectableChairmen.isNotEmpty(),
            onPick = { showChairmanPicker = true },
            onRemove = { onSelectChairman(null) },
        )

        RequestSwitch(slot, onRequestedChange, editor.openRequestId(isSaving), onOpenRequest)

        SwitchRow(
            label = stringResource(Res.string.planning_informed),
            checked = slot.confirmed,
            enabled = slot.canBeInformed,
        ) { onChange(slot.copy(confirmed = it)) }

        OutlinedTextField(
            value = slot.note.orEmpty(),
            onValueChange = { onChange(slot.copy(note = it)) },
            label = { Text(stringResource(Res.string.planning_note)) },
            supportingText = { Text("${slot.note.orEmpty().length} / ${TalkSlot.MAX_NOTE_LENGTH}") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )

        // Only a saved slot can be deleted; a new one has not been created yet.
        if (editor.original != null) {
            DeleteEntryButton(stringResource(Res.string.planning_delete_slot), onClick = {
                showDeleteConfirm = true
            }, enabled = !isSaving)
        }
    }

    if (showDeleteConfirm) {
        ConfirmBar(
            title = stringResource(Res.string.planning_delete_slot_question),
            message = stringResource(Res.string.slot_delete_message, rememberDateTexts().dayMonthYear(slot.date)),
            confirmText = stringResource(Res.string.planning_delete),
            onConfirm = {
                showDeleteConfirm = false
                onDelete()
            },
            onDismiss = { showDeleteConfirm = false },
            isDangerous = true,
            enabled = !isSaving,
        )
    }

    if (showSpeakerPicker) {
        SpeakerPickerDialog(
            members = selectableSpeakers.offeringMembers(slot.talkNumber),
            externalSpeakers = externalSpeakers.offering(slot.talkNumber),
            canViewMembers = canViewMembers,
            actions = speakerActions.closingPicker { showSpeakerPicker = false },
            onDismiss = { showSpeakerPicker = false },
            usage = editor.usage,
            today = rememberToday(),
            absentIds = absences.absentOn(slot.date),
            initialQuery = slot.freeSpeakerName.orEmpty(),
        )
    }

    if (showChairmanPicker) {
        MemberPickerDialog(
            title = stringResource(Res.string.planning_choose_chairman),
            members = selectableChairmen,
            onSelect = {
                onSelectChairman(it)
                showChairmanPicker = false
            },
            onDismiss = { showChairmanPicker = false },
            absentIds = absences.absentOn(slot.date),
        )
    }

    if (showTalkPicker) {
        TalkPickerDialog(
            // The selection shows and takes over the title valid on the slot day.
            talks = talkCheck.talksOnDate.offeredBy(slot.selectedSpeakerTalks(speakers, externalSpeakers)),
            date = slot.date,
            onSelect = {
                onSelectTalk(it)
                showTalkPicker = false
            },
            onDismiss = { showTalkPicker = false },
            onFreeEntry = {
                onChange(slot.withFreeTalk(it))
                showTalkPicker = false
            },
            usage = editor.usage,
            today = rememberToday(),
            initialQuery = slot.freeTalkTitle,
        )
    }
}

/**
 * Editor for the talk planning helper: the slot is read-only, only "informed" is changed.
 */
@Composable
internal fun TalkSlotConfirmEditor(
    editor: TalkSlotEditorState,
    isSaving: Boolean,
    onInformedChange: (Boolean) -> Unit,
) {
    val slot = editor.slot
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        val ownCongregation = stringResource(Res.string.planning_own_congregation)
        val speakerOpen = stringResource(Res.string.planning_speaker_open)
        slotReadOnlyLines(slot, ownCongregation, speakerOpen).forEach { Text(it.resolve()) }
        SwitchRow(
            stringResource(Res.string.planning_informed),
            slot.confirmed,
            enabled =
            slot.canBeInformed && !isSaving,
            onInformedChange,
        )
    }
}

/**
 * Status badge and a week event as its own badge above weekday and date; long badges wrap instead of squeezing the
 * date.
 */
@Composable
internal fun SlotHeader(slot: TalkSlot, chip: SlotChip) {
    val dates = rememberDateTexts()
    val chipText = stringResource(chip.text)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            slot.weekEventName?.takeIf { it != chipText }?.let { StatusChip(it, StatusTone.Sky) }
            StatusChip(chipText, chip.tone)
        }
        Column {
            Text(
                dates.weekday(slot.date).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = NightColors.OnBackgroundMuted,
            )
            Text(
                dates.dayMonthYear(slot.date),
                style = MaterialTheme.typography.headlineMedium,
                color = NightColors.OnBackground,
            )
        }
    }
}

// After selecting a speaker the dialog closes.
private fun SpeakerActions.closingPicker(close: () -> Unit): SpeakerActions = copy(
    onSelectMember = {
        onSelectMember(it)
        close()
    },
    onSelectExternal = {
        onSelectExternal(it)
        close()
    },
    onFreeSpeaker = {
        onFreeSpeaker(it)
        close()
    },
)

private val previewEventTypes = listOf(
    EventType("kongress", "Kongress", cancelsTalk = true, icon = "ic_cp_arena_duo"),
    EventType("besuch", "Kreisaufseher"),
)

@Composable
private fun EditorPreview(slot: TalkSlot, original: TalkSlot?, chip: SlotChip, deferred: SpeakerRequest? = null) =
    PreviewThemeWrapper {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SlotHeader(slot, chip)
            TalkSlotEditor(
                absences = emptyList(),
                editor = TalkSlotEditorState(
                    slot,
                    original,
                    deferred = deferred,
                    deletesDeferred = deferred != null,
                    talkCheck = SlotTalkCheck(
                        talksOnDate = listOf(Talk(1, "Beispielvortrag"), Talk(2, "Weiterer Vortrag")),
                    ),
                ),
                eventTypes = previewEventTypes,
                speakers = listOf(Speaker("1", "Muster", "Max")),
                chairmen = listOf(Chairman("2", "Beispiel", "Tim")),
                externalSpeakers = listOf(ExternalSpeaker("e1", "Extern", "Eva", "Nord")),
                canViewMembers = true,
                isSaving = false,
                onChange = {},
                onRequestedChange = {},
                onSelectWeekEvent = {},
                onSelectTalk = {},
                speakerActions = SpeakerActions(),
                onSelectChairman = {},
                onOpenHistory = {},
                onOpenSpeaker = {},
                onDelete = {},
            )
        }
    }

@ThemePreviews
@Composable
private fun TalkSlotEditorMissingSpeakerPreview() {
    // Long week event: the badges wrap above the date.
    val slot = TalkSlot(
        LocalDate(2026, 11, 1),
        LocalTime(17, 30),
        talkNumber = 12,
        talkTitle = "Der Weg zum Glück",
        weekEventName = "Besuch des Kreisaufsehers mit Dienstzusammenkunft",
    )
    EditorPreview(slot, slot, SlotChip(Res.string.status_not_planned, StatusTone.Coral))
}

@ThemePreviews
@Composable
private fun TalkSlotConfirmEditorPreview() = PreviewThemeWrapper {
    val slot = TalkSlot(
        LocalDate(2026, 11, 8),
        LocalTime(17, 30),
        talkNumber = 12,
        talkTitle = "Der Weg zum Glück",
        speakerMemberId = "1",
        speakerLastName = "Muster",
        speakerFirstName = "Max",
        note = "Bringt Unterlagen mit",
    )
    val chip = SlotChip(Res.string.status_planned, StatusTone.Gold)
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        SlotHeader(slot, chip)
        TalkSlotConfirmEditor(TalkSlotEditorState(slot, slot), false, {})
        SlotHeader(slot, SlotChip(Res.string.planning_informed, StatusTone.Mint))
        TalkSlotConfirmEditor(
            TalkSlotEditorState(slot.copy(confirmed = true), slot),
            false,
            {},
        )
    }
}

@ThemePreviews
@Composable
private fun TalkSlotEditorCompletePreview() {
    val slot = TalkSlot(
        LocalDate(2026, 11, 8),
        LocalTime(17, 30),
        talkNumber = 12,
        talkTitle = "Der Weg zum Glück",
        speakerMemberId = "1",
        speakerLastName = "Muster",
        speakerFirstName = "Max",
        confirmed = true,
    )
    EditorPreview(slot, slot, SlotChip(Res.string.planning_informed, StatusTone.Mint))
}

@ThemePreviews
@Composable
private fun TalkSlotEditorExternalSpeakerPreview() {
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
    EditorPreview(slot, slot, SlotChip(Res.string.status_planned, StatusTone.Gold))
}

@ThemePreviews
@Composable
private fun TalkSlotEditorFreeEntriesPreview() {
    val slot = TalkSlot(LocalDate(2026, 11, 15), LocalTime(17, 30))
        .withFreeTalk("Sondervortrag zum Bezirkskongress")
        .withFreeSpeaker("Gast, Paul (Hamburg)")
    // The speaker was set aside earlier: the hint shows under the speaker.
    val deferred = SpeakerRequest("d1", LocalDate(2026, 10, 1), deferredOn = LocalDate(2026, 10, 2), note = "Sommer")
    EditorPreview(slot, slot, SlotChip(Res.string.status_planned, StatusTone.Gold), deferred)
}
