package de.geosphere.congregationplaner.home.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.home_as_admin
import congregationplaner.shared.generated.resources.home_as_group_overseer
import congregationplaner.shared.generated.resources.home_as_task_planner
import congregationplaner.shared.generated.resources.home_events
import congregationplaner.shared.generated.resources.home_no_next_talk
import congregationplaner.shared.generated.resources.home_no_next_talk_details
import congregationplaner.shared.generated.resources.home_no_role
import congregationplaner.shared.generated.resources.home_own_congregation
import congregationplaner.shared.generated.resources.home_speaker_open
import congregationplaner.shared.generated.resources.home_this_week
import congregationplaner.shared.generated.resources.nav_global_admin
import congregationplaner.uilib.generated.resources.ic_cp_assembly_hall_duo
import congregationplaner.uilib.generated.resources.ic_cp_calendar_check_duo
import congregationplaner.uilib.generated.resources.ic_cp_globe_lands_fill
import congregationplaner.uilib.generated.resources.ic_cp_speaker_audience_duo
import congregationplaner.uilib.generated.resources.ic_cp_speaker_duo
import de.geosphere.congregationplaner.event.presentation.eventTypeIcon
import de.geosphere.congregationplaner.home.domain.model.HomeEvent
import de.geosphere.congregationplaner.home.domain.model.HomeSummary
import de.geosphere.congregationplaner.home.domain.model.TalkSummary
import de.geosphere.congregationplaner.home.domain.model.TalkYearSummary
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.presentation.navigation.AppNavigationActions
import de.geosphere.congregationplaner.presentation.navigation.CongregationSection
import de.geosphere.congregationplaner.presentation.navigation.GlobalSection
import de.geosphere.congregationplaner.presentation.navigation.VisibleNavigation
import de.geosphere.congregationplaner.presentation.navigation.homeHeader
import de.geosphere.congregationplaner.presentation.text.DateTexts
import de.geosphere.congregationplaner.presentation.text.rememberDateTexts
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.schedule.slotSpeakerLine
import de.geosphere.congregationplaner.theming.AppTheme
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.ui.header.NightPanel
import de.geosphere.congregationplaner.ui.header.TeleprompterHeader
import de.geosphere.congregationplaner.ui.nav.NavCardRow
import de.geosphere.congregationplaner.ui.nav.SectionHeading
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock
import congregationplaner.uilib.generated.resources.Res as UiRes

/**
 * The home page: header and below it, per role, a block with cards that open the matching area.
 * Without a role a hint appears. The data blocks are in [state], the short links follow from [visible].
 */
@Composable
@Suppress("LongParameterList")
internal fun HomeContent(
    firebaseStatus: StringResource?,
    congregation: SelectedCongregation?,
    state: HomeUiState,
    visible: VisibleNavigation,
    actions: AppNavigationActions,
    today: LocalDate = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
) {
    val dates = rememberDateTexts()
    val header = homeHeader(congregation, dates.weekdayDayMonth(today), stringResource(Res.string.home_this_week))
    val summary = state.summary
    val hasRole = visible.congregationSections.isNotEmpty() || visible.globalSections.isNotEmpty()
    Column(Modifier.fillMaxSize()) {
        TeleprompterHeader(header.stepLabel, header.current, previous = header.previous, compact = true)
        NightPanel(Modifier.weight(1f), scrollable = false) {
            LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (summary.events.isNotEmpty()) {
                    eventsBlock(summary.events, visible.congregationSections, actions, dates)
                }
                summary.talk?.let { talkBlock(it, actions, today, dates) }
                summary.pendingApprovals?.let { approvalsBlock(it, actions) }
                if (CongregationSection.MIDWEEK_PLANNING in visible.congregationSections) {
                    midweekBlock(actions)
                }
                if (CongregationSection.MY_SERVICE_GROUP in visible.congregationSections) {
                    serviceGroupBlock(actions)
                }
                if (visible.globalSections.isNotEmpty()) globalBlock(visible.globalSections, actions)
                if (!hasRole) {
                    item {
                        Text(
                            stringResource(Res.string.home_no_role),
                            style = MaterialTheme.typography.bodyLarge,
                            color = NightColors.OnBackgroundMuted,
                        )
                    }
                }
                state.errorMessage?.let { item { Text(it.resolve(), color = MaterialTheme.colorScheme.error) } }
                if (firebaseStatus != null) {
                    item {
                        Text(
                            stringResource(firebaseStatus),
                            style = MaterialTheme.typography.bodySmall,
                            color = NightColors.OnBackgroundMuted,
                            modifier = Modifier.padding(top = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

// The heading stays at the top while scrolling; the background covers the cards below.
private fun LazyListScope.homeHeading(text: StringResource, tone: StatusTone, icon: DrawableResource) =
    stickyHeader(key = "heading-${text.key}") {
        SectionHeading(
            stringResource(text),
            icon,
            Modifier.fillMaxWidth().background(NightColors.Background).padding(top = 8.dp, bottom = 4.dp),
            tone,
        )
    }

/** The upcoming events and slots with a week event; a tap opens their maintenance where the user sees it. */
private fun LazyListScope.eventsBlock(
    events: List<HomeEvent>,
    sections: List<CongregationSection>,
    actions: AppNavigationActions,
    dates: DateTexts,
) {
    homeHeading(Res.string.home_events, StatusTone.Sky, UiRes.drawable.ic_cp_calendar_check_duo)
    items(events) { event ->
        NavCardRow(
            title = event.title,
            onClick = {
                when (val target = homeEventTarget(event, sections)) {
                    is HomeEventTarget.ScheduleDate -> actions.onOpenScheduleDate(target.date)
                    is HomeEventTarget.Section -> actions.onOpenCongregationSection(target.section)
                    null -> Unit
                }
            },
            supportingText = eventDatesText(event, dates),
            titleIcon = eventTypeIcon(event.icon),
        )
    }
}

private fun LazyListScope.talkBlock(
    talk: TalkSummary,
    actions: AppNavigationActions,
    today: LocalDate,
    dates: DateTexts,
) {
    val open = { actions.onOpenCongregationSection(CongregationSection.WEEKEND_TALKS) }
    homeHeading(talkSectionLabel(talk.asHelper), StatusTone.Mint, UiRes.drawable.ic_cp_speaker_duo)
    val next = talk.nextSlot
    item {
        if (next != null) {
            val (number, title) = nextTalkText(next)
            NavCardRow(
                title = nextTalkTitle(next, dates),
                onClick = open,
                bodyText = nextTalkBody(number.resolve(), title),
                supportingText = slotSpeakerLine(
                    next,
                    stringResource(Res.string.home_own_congregation),
                    stringResource(Res.string.home_speaker_open),
                ),
                badge = nextTalkBadge(next)?.resolve(),
                badgeTone = StatusTone.Gold,
                secondBadge = nextTalkInformedBadge(next)?.resolve(),
            )
        } else {
            NavCardRow(
                stringResource(Res.string.home_no_next_talk),
                open,
                supportingText = stringResource(Res.string.home_no_next_talk_details),
            )
        }
    }
    // Only the planner needs the open weekends per year, not the helper (CP-216).
    if (!talk.asHelper) {
        items(talk.years) { year ->
            NavCardRow(
                title = openWeekendsTitle(year).resolve(),
                onClick = { year.scheduleTarget(today)?.let(actions.onOpenScheduleDate) ?: open() },
                supportingText = openWeekendsDetails(year.openDates, dates)?.resolve(),
                indicator = when {
                    !year.hasSlots -> null
                    year.openDates.isEmpty() -> StatusTone.Mint
                    else -> StatusTone.Coral
                },
            )
        }
    }
}

private fun LazyListScope.approvalsBlock(pending: Int, actions: AppNavigationActions) {
    homeHeading(Res.string.home_as_admin, StatusTone.Gold, UiRes.drawable.ic_cp_assembly_hall_duo)
    item {
        NavCardRow(
            title = approvalsTitle(pending).resolve(),
            onClick = { actions.onOpenCongregationSection(CongregationSection.USER_MANAGEMENT) },
            indicator = if (pending > 0) StatusTone.Gold else null,
        )
    }
}

private fun LazyListScope.midweekBlock(actions: AppNavigationActions) {
    homeHeading(Res.string.home_as_task_planner, StatusTone.Sky, UiRes.drawable.ic_cp_speaker_audience_duo)
    item {
        NavCardRow(
            title = stringResource(CongregationSection.MIDWEEK_PLANNING.label),
            onClick = { actions.onOpenCongregationSection(CongregationSection.MIDWEEK_PLANNING) },
        )
    }
}

private fun LazyListScope.serviceGroupBlock(actions: AppNavigationActions) {
    val section = CongregationSection.MY_SERVICE_GROUP
    homeHeading(Res.string.home_as_group_overseer, StatusTone.Mint, UiRes.drawable.ic_cp_assembly_hall_duo)
    item {
        NavCardRow(
            title = stringResource(section.label),
            onClick = { actions.onOpenCongregationSection(section) },
            supportingText = section.supportingText?.let { stringResource(it) },
        )
    }
}

private fun LazyListScope.globalBlock(sections: List<GlobalSection>, actions: AppNavigationActions) {
    homeHeading(Res.string.nav_global_admin, StatusTone.Gold, UiRes.drawable.ic_cp_globe_lands_fill)
    items(sections) { section ->
        NavCardRow(title = stringResource(section.label), onClick = { actions.onOpenGlobalSection(section) })
    }
}

private val previewToday = LocalDate(2026, 11, 1)

private val previewNext = TalkSlot(
    LocalDate(2026, 11, 8),
    LocalTime(17, 30),
    talkNumber = 12,
    talkTitle = "Der Weg zum Glück",
    speakerMemberId = "m1",
    speakerLastName = "Muster",
    speakerFirstName = "Max",
    confirmed = true,
)

private val previewState = HomeUiState(
    HomeSummary(
        talk = TalkSummary(
            previewNext,
            listOf(
                TalkYearSummary(2026, listOf(LocalDate(2026, 11, 15), LocalDate(2026, 11, 22)), hasSlots = true),
                TalkYearSummary(2027),
            ),
        ),
        pendingApprovals = 2,
        events = listOf(
            HomeEvent("Kreiskongress", LocalDate(2026, 11, 14), LocalDate(2026, 11, 15), icon = "ic_cp_arena_duo"),
            HomeEvent("Besuch des Kreisaufsehers", LocalDate(2026, 11, 22), icon = "ic_cp_square", fromSchedule = true),
            HomeEvent("Gemeinsamer Dienst", LocalDate(2026, 12, 1)),
        ),
    ),
)

@Composable
private fun HomePreview(state: HomeUiState, visible: VisibleNavigation) = AppTheme {
    HomeContent(null, null, state, visible, AppNavigationActions(), previewToday)
}

@Preview(name = "Vortragsplaner und Admin", widthDp = 360, heightDp = 780)
@Composable
private fun HomeTalkPlannerAndAdminPreview() = HomePreview(
    previewState,
    VisibleNavigation(CongregationSection.entries, emptyList()),
)

@Preview(name = "Vortragshelfer ohne Jahresübersicht", widthDp = 360, heightDp = 780)
@Composable
private fun HomeTalkHelperPreview() = HomePreview(
    previewState.copy(summary = previewState.summary.copy(talk = previewState.summary.talk?.copy(asHelper = true))),
    VisibleNavigation(CongregationSection.entries, emptyList()),
)

@Preview(name = "Globaler Admin", widthDp = 360, heightDp = 780)
@Composable
private fun HomeGlobalAdminPreview() = HomePreview(HomeUiState(), VisibleNavigation(emptyList(), GlobalSection.entries))

@Preview(name = "Ohne Rolle", widthDp = 360, heightDp = 780)
@Composable
private fun HomeWithoutRolePreview() = HomePreview(HomeUiState(), VisibleNavigation())

@Preview(name = "Ohne Rolle mit Ereignis", widthDp = 360, heightDp = 780)
@Composable
private fun HomeWithoutRoleWithEventPreview() = HomePreview(
    HomeUiState(HomeSummary(events = listOf(HomeEvent("Kongress", LocalDate(2026, 11, 20))))),
    VisibleNavigation(),
)
