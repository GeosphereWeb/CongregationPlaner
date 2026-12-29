package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.ok
import congregationplaner.shared.generated.resources.planning_add_slot
import congregationplaner.shared.generated.resources.planning_add_slots
import congregationplaner.shared.generated.resources.planning_change
import congregationplaner.shared.generated.resources.planning_change_year_time
import congregationplaner.shared.generated.resources.planning_change_year_time_hint
import congregationplaner.shared.generated.resources.planning_create
import congregationplaner.shared.generated.resources.planning_create_year
import congregationplaner.shared.generated.resources.planning_create_year_message
import congregationplaner.shared.generated.resources.planning_create_year_question
import congregationplaner.shared.generated.resources.planning_new_time
import congregationplaner.shared.generated.resources.planning_next_year
import congregationplaner.shared.generated.resources.planning_no_slots_filter
import congregationplaner.shared.generated.resources.planning_no_slots_year
import congregationplaner.shared.generated.resources.planning_not_planned_yet
import congregationplaner.shared.generated.resources.planning_own_congregation
import congregationplaner.shared.generated.resources.planning_previous_year
import congregationplaner.shared.generated.resources.planning_select_slot
import congregationplaner.shared.generated.resources.planning_slot
import congregationplaner.shared.generated.resources.planning_speaker_open
import congregationplaner.shared.generated.resources.planning_weekend_title
import congregationplaner.shared.generated.resources.weekdays_short
import de.geosphere.congregationplaner.HostPlatform
import de.geosphere.congregationplaner.congregation.presentation.MeetingTimeInput
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.event.presentation.eventTypeIcon
import de.geosphere.congregationplaner.presentation.components.rememberListDetailNavigation
import de.geosphere.congregationplaner.presentation.text.rememberDateTexts
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.Chairman
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.absentNames
import de.geosphere.congregationplaner.talk.presentation.common.weekdayShortName
import de.geosphere.congregationplaner.talk.presentation.picker.SpeakerActions
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.FabClearance
import de.geosphere.congregationplaner.ui.button.SpeedDialFab
import de.geosphere.congregationplaner.ui.button.SpeedDialFabEdgePadding
import de.geosphere.congregationplaner.ui.button.SpeedDialItem
import de.geosphere.congregationplaner.ui.card.DateBadge
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.ui.chip.VerticalStatusTag
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.common.LoadingState
import de.geosphere.congregationplaner.ui.common.NoPermissionState
import de.geosphere.congregationplaner.ui.form.EditorBottomBar
import de.geosphere.congregationplaner.ui.list.CollapsingHeaderColumn
import de.geosphere.congregationplaner.ui.list.SelectableListCard
import de.geosphere.congregationplaner.ui.nav.SectionLabel
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import de.geosphere.congregationplaner.ui.overlay.rememberFormLeave
import de.geosphere.congregationplaner.ui.overlay.rememberLeave
import de.geosphere.congregationplaner.ui.pane.DetailPane
import de.geosphere.congregationplaner.ui.pane.DetailPlaceholder
import de.geosphere.congregationplaner.ui.pane.ListPaneHeader
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

/** Callbacks of the talk planning; bundled so that the composables keep manageable signatures. */
internal data class TalkScheduleActions(
    val onYearChange: (Int) -> Unit = {},
    val onNewSlot: () -> Unit = {},
    val onEditSlot: (TalkSlot) -> Unit = {},
    val onEditorChange: (TalkSlot) -> Unit = {},
    val onInformedChange: (Boolean) -> Unit = {},
    val onRequestedChange: (Boolean) -> Unit = {},
    val onConfirmRequestWarning: () -> Unit = {},
    val onDismissRequestWarning: () -> Unit = {},
    val onSelectWeekEvent: (EventType?) -> Unit = {},
    val onSelectTalk: (Talk?) -> Unit = {},
    val speaker: SpeakerActions = SpeakerActions(),
    val onSelectChairman: (Chairman?) -> Unit = {},
    val onOpenHistory: (Int) -> Unit = {},
    val onOpenSpeaker: (String) -> Unit = {},
    val onOpenRequest: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: (TalkSlot) -> Unit = {},
    val onCancelEditing: () -> Unit = {},
    val onDiscardChanges: () -> Unit = {},
    val onDismissError: () -> Unit = {},
    val onAskCreateYear: () -> Unit = {},
    val onConfirmCreateYear: () -> Unit = {},
    val onDismissCreateYear: () -> Unit = {},
    val onAskChangeYearTime: () -> Unit = {},
    val onYearTimeChange: (LocalTime) -> Unit = {},
    val onConfirmChangeYearTime: () -> Unit = {},
    val onDismissChangeYearTime: () -> Unit = {},
    val onDismissInfo: () -> Unit = {},
    val onToggleStatusFilter: (SlotStatus) -> Unit = {},
    val onSpeakerFreeSinceChange: (LocalDate?) -> Unit = {},
    val onTalkFreeSinceChange: (LocalDate?) -> Unit = {},
    val onStartReassign: () -> Unit = {},
    val onCancelReassign: () -> Unit = {},
    val onConfirmSwap: () -> Unit = {},
    val onDismissSwap: () -> Unit = {},
)

@Composable
fun TalkScheduleScreen(
    viewModel: TalkScheduleViewModel,
    modifier: Modifier = Modifier,
    onOpenHistory: (Int) -> Unit = {},
    onOpenSpeaker: (String) -> Unit = {},
    onOpenRequest: (String) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsState()
    val isDirty = state.editor?.isDirty == true
    val leave = rememberFormLeave(isDirty)
    TalkScheduleContent(
        state = state,
        modifier = modifier,
        actions = TalkScheduleActions(
            onYearChange = { year -> leave { viewModel.changeYear(year) } },
            onNewSlot = { leave(viewModel.editor::newSlot) },
            onEditSlot = { slot -> leave { viewModel.selectSlot(slot) } },
            onEditorChange = viewModel.editor::update,
            onInformedChange = viewModel.editor::setSpeakerInformed,
            onRequestedChange = viewModel.editor::setRequested,
            onConfirmRequestWarning = viewModel.changes::confirmRequestWarning,
            onDismissRequestWarning = viewModel.changes::dismissRequestWarning,
            onSelectWeekEvent = viewModel.picker::selectWeekEvent,
            onSelectTalk = viewModel.picker::selectTalk,
            speaker = SpeakerActions(
                onSelectMember = viewModel.picker::selectSpeaker,
                onSelectExternal = viewModel.picker::selectExternalSpeaker,
                onFreeSpeaker = viewModel.picker::selectFreeSpeaker,
            ),
            onSelectChairman = viewModel.picker::selectChairman,
            onOpenHistory = onOpenHistory,
            onOpenSpeaker = onOpenSpeaker,
            onOpenRequest = onOpenRequest,
            onSave = viewModel.changes::save,
            onDelete = viewModel.changes::delete,
            onCancelEditing = viewModel.editor::cancel,
            onDiscardChanges = viewModel.editor::discard,
            onDismissError = viewModel::dismissError,
            onAskCreateYear = viewModel.yearSetup::askCreate,
            onConfirmCreateYear = viewModel.yearSetup::create,
            onDismissCreateYear = viewModel.yearSetup::dismissCreate,
            onAskChangeYearTime = viewModel.yearSetup::askChangeTime,
            onYearTimeChange = viewModel.yearSetup::selectTime,
            onConfirmChangeYearTime = viewModel.yearSetup::changeTime,
            onDismissChangeYearTime = viewModel.yearSetup::dismissTime,
            onDismissInfo = viewModel::dismissInfo,
            onToggleStatusFilter = viewModel::toggleStatusFilter,
            onSpeakerFreeSinceChange = viewModel.planningSettings::setSpeakerFreeSince,
            onTalkFreeSinceChange = viewModel.planningSettings::setTalkFreeSince,
            onStartReassign = { leave(viewModel.reassign::start) },
            onCancelReassign = viewModel.reassign::cancel,
            onConfirmSwap = viewModel.reassign::confirmSwap,
            onDismissSwap = viewModel.reassign::dismissSwap,
        ),
    )
}

@Composable
private fun rememberToday(): LocalDate = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }

@Composable
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Suppress("LongMethod")
internal fun TalkScheduleContent(
    state: TalkScheduleUiState,
    actions: TalkScheduleActions,
    modifier: Modifier = Modifier,
    today: LocalDate = rememberToday(),
) {
    val editor = state.editorView
    val leave = rememberLeave()
    val navigator = rememberListDetailNavigation(state.navigationState, onClose = actions.onCancelEditing)
    val singlePane = navigator.scaffoldDirective.maxHorizontalPartitions == 1
    val onCancelEditing = if (singlePane) actions.onCancelEditing else actions.onDiscardChanges
    val nextDate = nextSlotDate(state.slots, today)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    // The slot behind which actions are currently revealed; there is always at most one.
    var revealedSlotId by remember { mutableStateOf<String?>(null) }
    val visibleSlots = filterSlots(state.slots, state.statusFilter)
    val todayIndex = slotListIndex(visibleSlots, weekStart(today))
    // The sticky month header covers the top of the list, so the target sits just below it.
    val headerOffset = -with(LocalDensity.current) { MONTH_HEADER_HEIGHT.roundToPx() }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ListPaneHeader(
            title = stringResource(Res.string.planning_weekend_title),
            pageLabel = state.year.toString(),
            onPrevious = { actions.onYearChange(state.year - 1) },
            previousDescription = stringResource(Res.string.planning_previous_year),
            onNext = { actions.onYearChange(state.year + 1) },
            nextDescription = stringResource(Res.string.planning_next_year),
            onToday = {
                val weekYear = currentWeekYear(today)
                if (state.year != weekYear) {
                    actions.onYearChange(weekYear)
                } else {
                    todayIndex?.let { scope.launch { listState.animateScrollToItem(it, headerOffset) } }
                }
            },
        )
        if (!state.canView) {
            NoPermissionState()
            return@Column
        }

        state.errorMessage?.let { message ->
            ErrorBanner(message.resolve(), actions.onDismissError)
        }

        state.infoMessage?.let { message ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(message.resolve(), modifier = Modifier.weight(1f))
                TextButton(onClick = actions.onDismissInfo) { Text(stringResource(Res.string.ok)) }
            }
        }

        state.reassign?.let { ReassignBanner(it.source, actions.onCancelReassign) }

        if (state.isLoading) {
            LoadingState()
            return@Column
        }

        // Opening the list (and switching the year) puts the slot of the current week (or the next one) at the top; a
        // jump from the home screen puts the slot of that day there instead, once the slots of its year are loaded.
        val startIndex = slotListIndex(visibleSlots, state.focusDate ?: weekStart(today))
        LaunchedEffect(state.year, state.slots.firstOrNull()?.date?.year, state.focusDate) {
            startIndex?.let { listState.scrollToItem(it, headerOffset) }
        }

        CollapsingHeaderColumn(
            listState = listState,
            header = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (state.canPlan) {
                        PlanningCutoffRow(
                            state.planningSettings,
                            actions.onSpeakerFreeSinceChange,
                            actions.onTalkFreeSinceChange,
                        )
                    }
                    StatusFilterRow(state.slots, state.statusFilter, actions.onToggleStatusFilter)
                }
            },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            ListDetailPaneScaffold(
                directive = navigator.scaffoldDirective,
                scaffoldState = navigator.scaffoldState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                listPane = {
                    AnimatedPane {
                        Box(Modifier.fillMaxSize()) {
                            val dates = rememberDateTexts()
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                // Space below the last slot so that the FAB does not cover it.
                                contentPadding = PaddingValues(bottom = FabClearance),
                            ) {
                                if (state.slots.isEmpty()) {
                                    item { Text(stringResource(Res.string.planning_no_slots_year, state.year)) }
                                } else if (visibleSlots.isEmpty()) {
                                    item { Text(stringResource(Res.string.planning_no_slots_filter)) }
                                }
                                slotsByMonth(visibleSlots).forEach { monthSlots ->
                                    // The month stays at the top while scrolling; the background covers the slots
                                    // below.
                                    stickyHeader(key = "month-${monthSlots.first().id}") {
                                        SectionLabel(
                                            dates.monthYear(monthSlots.first().date),
                                            Modifier.monthHeader(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
                                        )
                                    }
                                    items(monthSlots, key = { it.id }) { slot ->
                                        SwipeableSlotItem(
                                            // Swiping (phone, WhatsApp) exists only on the phone.
                                            contact = slotContact(slot, state.speakers, state.externalSpeakers)
                                                .takeUnless { HostPlatform.isDesktop },
                                            whatsAppMessages = state.whatsAppMessages[slot.id].orEmpty(),
                                            revealed = revealedSlotId == slot.id,
                                            onRevealedChange = { open ->
                                                revealedSlotId = when {
                                                    open -> slot.id
                                                    revealedSlotId == slot.id -> null
                                                    else -> revealedSlotId
                                                }
                                            },
                                        ) {
                                            SelectableListCard(
                                                selected = editor?.original?.date == slot.date,
                                                onSelect = { actions.onEditSlot(slot) },
                                                onDelete = {},
                                                actionsEnabled = !state.isSaving,
                                                canDelete = false,
                                                highlight = slotHighlight(slot, today),
                                                // There is no swiping on the desktop: WhatsApp is a button there.
                                                topAction = state.whatsAppMessages[slot.id].orEmpty()
                                                    .takeIf { HostPlatform.isDesktop && it.isNotEmpty() }
                                                    ?.let { messages -> { WhatsAppTemplateButton(messages) } },
                                            ) {
                                                SlotSummary(
                                                    slot,
                                                    listSlotChips(slot, slotStatus(slot, nextDate)),
                                                    slotEventIcon(slot, state.eventTypes),
                                                    slot.absentNames(state.absences),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (state.canPlan) {
                                SpeedDialFab(
                                    items = listOf(
                                        SpeedDialItem(
                                            stringResource(Res.string.planning_create_year, state.year),
                                            actions.onAskCreateYear,
                                        ),
                                        SpeedDialItem(
                                            stringResource(Res.string.planning_change_year_time, state.year),
                                            actions.onAskChangeYearTime,
                                        ),
                                        SpeedDialItem(stringResource(Res.string.planning_add_slot), actions.onNewSlot),
                                    ),
                                    contentDescription = stringResource(Res.string.planning_add_slots),
                                    enabled = !state.isSaving,
                                    modifier = Modifier.align(Alignment.BottomEnd).padding(SpeedDialFabEdgePadding),
                                )
                            }
                        }
                    }
                },
                detailPane = {
                    AnimatedPane {
                        DetailPane(
                            showBack = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] ==
                                PaneAdaptedValue.Hidden,
                            onBack = actions.onCancelEditing,
                            backEnabled = !state.isSaving,
                            title = stringResource(Res.string.planning_slot),
                            bottomBar = editor?.let {
                                { EditorBottomBar(state.isSaving, it.isDirty, actions.onSave, onCancelEditing) }
                            },
                        ) {
                            if (editor != null) {
                                SlotDetailContent(state, editor, nextDate, actions)
                            } else {
                                DetailPlaceholder(stringResource(Res.string.planning_select_slot))
                            }
                        }
                    }
                },
            )
        }
    }

    if (singlePane && editor != null) {
        SlotEditorSheet(
            isSaving = state.isSaving,
            onDismiss = { leave(actions.onCancelEditing) },
            errorMessage = state.errorMessage?.resolve(),
            onDismissError = actions.onDismissError,
            bottomBar = { EditorBottomBar(state.isSaving, editor.isDirty, actions.onSave, onCancelEditing) },
            header = { SlotDetailHeader(editor, nextDate) },
        ) {
            SlotDetailContent(state, editor, nextDate, actions, showHeader = false)
        }
    }

    state.reassign?.let { reassign ->
        reassign.swapTarget?.let { target ->
            SwapDialog(reassign.source, target, actions.onConfirmSwap, actions.onDismissSwap)
        }
    }

    state.requestWarning?.let { warning ->
        RequestWarningDialog(warning.resolve(), actions.onConfirmRequestWarning, actions.onDismissRequestWarning)
    }

    if (state.confirmCreateYear) {
        ConfirmBar(
            title = stringResource(Res.string.planning_create_year_question, state.year),
            message = stringResource(Res.string.planning_create_year_message),
            onConfirm = actions.onConfirmCreateYear,
            onDismiss = actions.onDismissCreateYear,
            confirmText = stringResource(Res.string.planning_create),
        )
    }

    state.yearTimeDialog?.let { time ->
        SidePage(
            title = stringResource(Res.string.planning_change_year_time, state.year),
            onDismiss = actions.onDismissChangeYearTime,
            errorMessage = state.errorMessage?.resolve(),
            onDismissError = actions.onDismissError,
            actions = {
                PageCancelButton(onClick = actions.onDismissChangeYearTime)
                PageConfirmButton(stringResource(Res.string.planning_change), onClick = actions.onConfirmChangeYearTime)
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(Res.string.planning_change_year_time_hint))
                MeetingTimeInput(
                    stringResource(Res.string.planning_new_time),
                    time,
                    onTimeChange = actions.onYearTimeChange,
                )
            }
        }
    }
}

private val MONTH_HEADER_HEIGHT = 40.dp

/**
 * Number of slots per state in the shown year; every state is a filter. Unselected ones are all neutral, a selected one
 * shows its colour and a check mark. Several can be selected at once; without a selection the list shows the whole
 * year.
 */
@Composable
private fun StatusFilterRow(slots: List<TalkSlot>, filter: Set<SlotStatus>, onToggle: (SlotStatus) -> Unit) {
    val counts = statusCounts(slots)
    // One row that scrolls sideways instead of wrapping into several rows above the list.
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        FILTER_STATUSES.forEach { status ->
            val selected = status in filter
            val (container, border) = filterChipColors(status)
            AppFilterChip(
                selected = selected,
                onClick = { onToggle(status) },
                label = { Text("${stringResource(statusLabel(status))} ${counts[status] ?: 0}", fontSize = 11.sp) },
                modifier = Modifier.height(28.dp),
                leadingIcon = if (selected) {
                    { Icon(checkIcon, contentDescription = null, modifier = Modifier.size(14.dp)) }
                } else {
                    null
                },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = NightColors.Surface,
                    labelColor = NightColors.OnBackgroundBody,
                    selectedContainerColor = container,
                    selectedLabelColor = NightColors.OnBackgroundBody,
                    selectedLeadingIconColor = NightColors.OnBackgroundBody,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = selected,
                    borderColor = NightColors.Border,
                    selectedBorderColor = border,
                ),
            )
        }
    }
}

/**
 * Fill and border of a selected filter chip: coral for "not planned", neutral for "planned", blue for "cancelled".
 */
private fun filterChipColors(status: SlotStatus): Pair<Color, Color> = when (status) {
    SlotStatus.NOT_PLANNED -> NightColors.CoralContainer to NightColors.CoralBorder
    SlotStatus.CANCELLED -> NightColors.SkyContainer to NightColors.SkyBorder
    else -> NightColors.Surface to NightColors.Border
}

/** Full width with the page background so that the sticky month head covers the slots below. */
@Composable
private fun Modifier.monthHeader(): Modifier =
    fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(vertical = 8.dp)

/**
 * Date block on the left, next to it week event, talk (up to two lines) and speaker with origin (one line), on the
 * right the vertical status badge.
 */
@Composable
private fun SlotSummary(slot: TalkSlot, chips: List<SlotChip>, eventIcon: String?, absentNames: List<String>) {
    Row(
        modifier = Modifier.heightIn(min = SLOT_MIN_HEIGHT).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val weekdays = stringArrayResource(Res.array.weekdays_short)
        DateBadge(slot.date.weekdayShortName(weekdays), slot.date.day.toString())
        Column(Modifier.weight(1f)) {
            slotEventLine(slot)?.let { event ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painterResource(eventTypeIcon(eventIcon)),
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = StatusTone.Sky.content,
                    )
                    Text(
                        event,
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusTone.Sky.content,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            slotListTitle(slot, stringResource(Res.string.planning_not_planned_yet))?.let { title ->
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Normal,
                        lineHeight = SLOT_TITLE_LINE_HEIGHT,
                    ),
                    color = NightColors.OnBackground.copy(alpha = SLOT_TITLE_ALPHA),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SlotSpeakerLine(slot)
            AbsenceMarker(absentNames)
        }
        chips.forEach {
            VerticalStatusTag(stringResource(it.text), it.tone, Modifier.fillMaxHeight().padding(start = 4.dp))
        }
    }
}

@Composable
private fun SlotSpeakerLine(slot: TalkSlot) {
    slotListSpeakerLine(
        slot,
        stringResource(Res.string.planning_own_congregation),
        stringResource(Res.string.planning_speaker_open),
    )?.let { speaker ->
        Text(
            speaker,
            style = MaterialTheme.typography.bodySmall,
            color = NightColors.OnBackgroundMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// Minimum height so that the vertical badge text has room even for a short entry.
private val SLOT_MIN_HEIGHT = 64.dp

private const val SLOT_TITLE_ALPHA = 1.0f

// Tighter than the default (24 sp at 16 sp font) so that two title lines sit closer together.
private val SLOT_TITLE_LINE_HEIGHT = 20.sp

// The check mark from the Material Symbols (Apache 2.0).
private val checkIcon = ImageVector.Builder(
    name = "check",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).addPath(
    pathData = addPathNodes("M9,16.17L4.83,12l-1.42,1.41L9,19 21,7l-1.41,-1.41z"),
    fill = SolidColor(Color.Black),
).build()

private val previewToday = LocalDate(2026, 10, 20)

private val previewSlots = listOf(
    // The next slot, speaker informed: shows "Nächster" and "Informiert".
    TalkSlot(
        LocalDate(2026, 10, 25),
        LocalTime(17, 30),
        talkNumber = 7,
        talkTitle = "Hoffnung für alle",
        speakerMemberId = "2",
        speakerLastName = "Beispiel",
        speakerFirstName = "Tim",
        confirmed = true,
    ),
    TalkSlot(
        LocalDate(2026, 11, 1),
        LocalTime(17, 30),
        weekEventId = "kongress",
        weekEventName = "Kongress",
        talkCancelled = true,
    ),
    TalkSlot(LocalDate(2026, 11, 8), LocalTime(17, 30), talkNumber = 12, talkTitle = "Der Weg zum Glück"),
    TalkSlot(
        LocalDate(2026, 11, 15),
        LocalTime(17, 30),
        talkNumber = 12,
        talkTitle = "Der Weg zum Glück",
        speakerMemberId = "1",
        speakerLastName = "Muster",
        speakerFirstName = "Max",
    ),
    TalkSlot(
        LocalDate(2026, 11, 22),
        LocalTime(17, 30),
        talkNumber = 5,
        talkTitle = "Ein anderer Vortrag",
        externalSpeakerId = "e1",
        speakerLastName = "Extern",
        speakerFirstName = "Eva",
        speakerCongregation = "Nord",
        confirmed = true,
    ),
)

@ThemePreviews
@Composable
private fun TalkScheduleContentPreview() = PreviewThemeWrapper {
    TalkScheduleContent(
        state = TalkScheduleUiState(
            year = 2026,
            slots = previewSlots,
            isLoading = false,
            canView = true,
            canPlan = true,
        ),
        actions = TalkScheduleActions(),
        today = previewToday,
    )
}

@ThemePreviews
@Composable
private fun TalkScheduleYearTimeDialogPreview() = PreviewThemeWrapper {
    TalkScheduleContent(
        state = TalkScheduleUiState(
            year = 2027,
            slots = previewSlots,
            isLoading = false,
            canView = true,
            canPlan = true,
            yearTimeDialog = LocalTime(9, 30),
        ),
        actions = TalkScheduleActions(),
        today = previewToday,
    )
}
