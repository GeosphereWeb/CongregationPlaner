package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_reassign
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/**
 * The opened slot: for the helper only "informed", for the planner the editor including "reschedule". Without
 * [showHeader] the header ([SlotDetailHeader]) is outside, e.g. fixed above the scrolling editor.
 */
@Composable
internal fun SlotDetailContent(
    state: TalkScheduleUiState,
    editor: TalkSlotEditorState,
    nextDate: LocalDate?,
    actions: TalkScheduleActions,
    showHeader: Boolean = true,
) {
    if (showHeader) SlotDetailHeader(editor, nextDate)
    if (!state.canPlan) {
        TalkSlotConfirmEditor(
            editor = editor,
            isSaving = state.isSaving,
            onInformedChange = actions.onInformedChange,
        )
    } else {
        if (state.canStartReassign) {
            SecondaryButton(
                text = stringResource(Res.string.planning_reassign),
                onClick = actions.onStartReassign,
                outlined = false,
            )
        }
        TalkSlotEditor(
            editor = editor,
            eventTypes = state.eventTypes,
            speakers = state.speakers,
            chairmen = state.chairmen,
            externalSpeakers = state.externalSpeakers,
            canViewMembers = state.canViewMembers,
            absences = state.absences,
            isSaving = state.isSaving,
            onChange = actions.onEditorChange,
            onRequestedChange = actions.onRequestedChange,
            onSelectWeekEvent = actions.onSelectWeekEvent,
            onSelectTalk = actions.onSelectTalk,
            speakerActions = actions.speaker,
            onSelectChairman = actions.onSelectChairman,
            onOpenHistory = actions.onOpenHistory,
            onOpenSpeaker = actions.onOpenSpeaker,
            onDelete = { editor.original?.let(actions.onDelete) },
            onOpenRequest = actions.onOpenRequest,
        )
    }
}

/** Status badges, weekday and date of the opened slot. */
@Composable
internal fun SlotDetailHeader(editor: TalkSlotEditorState, nextDate: LocalDate?) {
    SlotHeader(editor.slot, slotChip(slotStatus(editor.slot, nextDate)))
}

@ThemePreviews
@Composable
private fun SlotDetailContentPreview() = PreviewThemeWrapper {
    val slot = TalkSlot(
        LocalDate(2026, 11, 8),
        LocalTime(17, 30),
        talkNumber = 12,
        talkTitle = "Der Weg zum Glück",
        speakerMemberId = "1",
        speakerLastName = "Muster",
        speakerFirstName = "Max",
    )
    val state =
        TalkScheduleUiState(year = 2026, slots = listOf(slot), isLoading = false, canView = true, canPlan = true)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SlotDetailContent(state, TalkSlotEditorState(slot, slot), null, TalkScheduleActions())
    }
}
