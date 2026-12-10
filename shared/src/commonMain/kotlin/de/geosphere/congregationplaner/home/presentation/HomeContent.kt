package de.geosphere.congregationplaner.home.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.uilib.generated.resources.Res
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
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.schedule.slotSpeakerLine
import de.geosphere.congregationplaner.theming.AppTheme
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.ui.header.NightPanel
import de.geosphere.congregationplaner.ui.header.TeleprompterHeader
import de.geosphere.congregationplaner.ui.nav.NavCardRow
import de.geosphere.congregationplaner.ui.nav.SectionLabel
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.DrawableResource
import kotlin.time.Clock

/**
 * Die Startseite: Kopfbereich und darunter je Rolle ein Block mit Karten, die den passenden Bereich öffnen.
 * Ohne Rolle erscheint ein Hinweis. Die Blöcke für Daten stehen in [state], die Kurzlinks ergeben sich aus [visible].
 */
@Composable
@Suppress("LongParameterList")
internal fun HomeContent(
    firebaseStatus: String,
    congregation: SelectedCongregation?,
    state: HomeUiState,
    visible: VisibleNavigation,
    actions: AppNavigationActions,
    today: LocalDate = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) },
) {
    val header = remember(congregation, today) { homeHeader(congregation, today) }
    val summary = state.summary
    val hasRole = visible.congregationSections.isNotEmpty() || visible.globalSections.isNotEmpty()
    Column(Modifier.fillMaxSize()) {
        TeleprompterHeader(header.stepLabel, header.current, previous = header.previous, compact = true)
        NightPanel(Modifier.weight(1f)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (summary.events.isNotEmpty()) {
                    EventsBlock(summary.events, visible.congregationSections, actions)
                }
                summary.talk?.let { TalkBlock(it, actions, today) }
                summary.pendingApprovals?.let { ApprovalsBlock(it, actions) }
                if (CongregationSection.MIDWEEK_PLANNING in visible.congregationSections) {
                    MidweekBlock(actions)
                }
                if (visible.globalSections.isNotEmpty()) GlobalBlock(visible.globalSections, actions)
                if (!hasRole) {
                    Text(
                        "Hier erscheinen deine Aufgaben, sobald dir eine Rolle zugewiesen ist.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = NightColors.OnBackgroundMuted,
                    )
                }
                state.errorMessage?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                if (firebaseStatus.isNotEmpty()) {
                    Text(
                        firebaseStatus,
                        style = MaterialTheme.typography.bodySmall,
                        color = NightColors.OnBackgroundMuted,
                        modifier = Modifier.padding(top = 16.dp),
                    )
                }
            }
        }
    }
}

/** Die kommenden Ereignisse und Termine mit Wochenereignis; ein Tipp öffnet ihre Pflege, wo der Nutzer sie sieht. */
/** Heading of a home block, larger than the shared [SectionLabel] (Figma design CP-230). */
@Composable
private fun HomeHeading(text: String, tone: StatusTone, icon: DrawableResource) = SectionLabel(
    text,
    Modifier.padding(top = 8.dp),
    tone,
    MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp),
    icon,
    iconSize = 20.dp,
)

@Composable
private fun EventsBlock(events: List<HomeEvent>, sections: List<CongregationSection>, actions: AppNavigationActions) {
    HomeHeading("Besondere Ereignisse", StatusTone.Sky, Res.drawable.ic_cp_calendar_check_duo)
    events.forEach { event ->
        NavCardRow(
            title = event.title,
            onClick = {
                when (val target = homeEventTarget(event, sections)) {
                    is HomeEventTarget.ScheduleDate -> actions.onOpenScheduleDate(target.date)
                    is HomeEventTarget.Section -> actions.onOpenCongregationSection(target.section)
                    null -> Unit
                }
            },
            supportingText = eventDatesText(event),
            titleIcon = eventTypeIcon(event.icon),
        )
    }
}

@Composable
private fun TalkBlock(talk: TalkSummary, actions: AppNavigationActions, today: LocalDate) {
    val open = { actions.onOpenCongregationSection(CongregationSection.WEEKEND_TALKS) }
    HomeHeading(talkSectionLabel(talk.asHelper), StatusTone.Mint, Res.drawable.ic_cp_speaker_duo)
    val next = talk.nextSlot
    if (next != null) {
        NavCardRow(
            title = nextTalkTitle(next),
            onClick = open,
            bodyText = nextTalkText(next),
            supportingText = slotSpeakerLine(next),
            badge = nextTalkBadge(next),
            badgeTone = StatusTone.Gold,
            secondBadge = nextTalkInformedBadge(next),
        )
    } else {
        NavCardRow(NO_NEXT_TALK_TITLE, open, supportingText = NO_NEXT_TALK_DETAILS)
    }
    // Die offenen Wochenenden je Jahr braucht nur der Planer, nicht der Helfer (CP-216).
    if (!talk.asHelper) {
        talk.years.forEach { year ->
            NavCardRow(
                title = openWeekendsTitle(year),
                onClick = { year.scheduleTarget(today)?.let(actions.onOpenScheduleDate) ?: open() },
                supportingText = openWeekendsDetails(year.openDates),
                indicator = when {
                    !year.hasSlots -> null
                    year.openDates.isEmpty() -> StatusTone.Mint
                    else -> StatusTone.Coral
                },
            )
        }
    }
}

@Composable
private fun ApprovalsBlock(pending: Int, actions: AppNavigationActions) {
    HomeHeading("Als Versammlungsadmin", StatusTone.Gold, Res.drawable.ic_cp_assembly_hall_duo)
    NavCardRow(
        title = approvalsTitle(pending),
        onClick = { actions.onOpenCongregationSection(CongregationSection.USER_MANAGEMENT) },
        indicator = if (pending > 0) StatusTone.Gold else null,
    )
}

@Composable
private fun MidweekBlock(actions: AppNavigationActions) {
    HomeHeading("Als Aufgabenplaner", StatusTone.Sky, Res.drawable.ic_cp_speaker_audience_duo)
    NavCardRow(
        title = CongregationSection.MIDWEEK_PLANNING.label,
        onClick = { actions.onOpenCongregationSection(CongregationSection.MIDWEEK_PLANNING) },
    )
}

@Composable
private fun GlobalBlock(sections: List<GlobalSection>, actions: AppNavigationActions) {
    HomeHeading("Globale Verwaltung", StatusTone.Gold, Res.drawable.ic_cp_globe_lands_fill)
    sections.forEach { section ->
        NavCardRow(title = section.label, onClick = { actions.onOpenGlobalSection(section) })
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
    HomeContent("Firebase verfügbar", null, state, visible, AppNavigationActions(), previewToday)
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
