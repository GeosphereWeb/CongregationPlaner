package de.geosphere.congregationplaner.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.area_choose
import congregationplaner.shared.generated.resources.back_to
import congregationplaner.shared.generated.resources.header_circuit
import congregationplaner.shared.generated.resources.talk_planning
import de.geosphere.congregationplaner.congregation.presentation.CongregationMetadataRoute
import de.geosphere.congregationplaner.event.presentation.EventTypeRoute
import de.geosphere.congregationplaner.event.presentation.SpecialEventRoute
import de.geosphere.congregationplaner.importer.presentation.TalkImportExportRoute
import de.geosphere.congregationplaner.notification.presentation.AnnouncementRoute
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.organization.presentation.management.OrganizationRoute
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.release.presentation.AppVersionRoute
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.presentation.congregationtalks.CongregationTalksRoute
import de.geosphere.congregationplaner.talk.presentation.directory.ExternalDirectoryRoute
import de.geosphere.congregationplaner.talk.presentation.history.TalkHistoryRoute
import de.geosphere.congregationplaner.talk.presentation.reference.TalkReferenceRoute
import de.geosphere.congregationplaner.talk.presentation.requests.SpeakerRequestsRoute
import de.geosphere.congregationplaner.talk.presentation.schedule.TalkScheduleRoute
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.ui.appbar.NightTabRow
import de.geosphere.congregationplaner.ui.appbar.NightTopBar
import de.geosphere.congregationplaner.ui.header.NightPanel
import de.geosphere.congregationplaner.ui.header.TeleprompterHeader
import de.geosphere.congregationplaner.ui.icon.arrowBackIcon
import de.geosphere.congregationplaner.ui.nav.NavCardRow
import de.geosphere.congregationplaner.ui.nav.NavColumnItem
import de.geosphere.congregationplaner.ui.nav.SectionHeading
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.presentation.management.UserManagementRoute
import de.geosphere.congregationplaner.user.presentation.servicegroup.OwnServiceGroupRoute
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private val secondColumnWidth = 280.dp

/**
 * List of the areas with group headings. On the phone it is the overview (cards), on large windows the fixed second
 * column next to the main bar, with [header] as head. On the phone the group heading stays at the top while scrolling
 * until the next one pushes it away.
 */
@Composable
internal fun EntryList(entries: List<NavEntry>, isWide: Boolean, header: AreaHeader, modifier: Modifier = Modifier) {
    val columnModifier = if (isWide) {
        modifier.background(Brush.verticalGradient(listOf(NightColors.HeaderMiddle, NightColors.SurfaceDetail)))
    } else {
        modifier
    }
    LazyColumn(columnModifier.fillMaxWidth().padding(horizontal = if (isWide) 16.dp else 0.dp)) {
        if (isWide) item { ColumnHeader(header) }
        var lastGroup: CongregationGroup? = null
        entries.forEach { entry ->
            val group = entry.group
            if (group != null && group != lastGroup) {
                val heading: @Composable () -> Unit = {
                    SectionHeading(
                        stringResource(group.label),
                        group.icon,
                        // The background covers the cards that scroll below the sticky heading.
                        Modifier.fillMaxWidth()
                            .then(if (isWide) Modifier else Modifier.background(NightColors.Background))
                            .padding(top = 20.dp, bottom = 8.dp),
                        group.tone,
                    )
                }
                if (isWide) item { heading() } else stickyHeader(key = "group-${group.name}") { heading() }
            }
            lastGroup = group
            item { EntryRow(entry, isWide) }
        }
    }
}

@Composable
private fun EntryRow(entry: NavEntry, isWide: Boolean) {
    val label = stringResource(entry.label)
    when {
        entry.heading -> Text(
            label,
            style = MaterialTheme.typography.bodyLarge,
            color = NightColors.OnBackgroundMuted,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )

        isWide -> NavColumnItem(label, entry.onClick, selected = entry.selected, nested = entry.nested)

        else -> NavCardRow(
            title = label,
            onClick = entry.onClick,
            modifier = Modifier.padding(bottom = 8.dp),
            supportingText = entry.supportingText?.let { stringResource(it) },
            supportingTone = entry.tone,
            selected = entry.selected,
            nested = entry.nested,
            accent = entry.group?.tone?.content ?: NightColors.Border,
            badge = entry.badge?.resolve(),
        )
    }
}

/** Head of the second column: name of the congregation or area and below it the circuit. */
@Composable
private fun ColumnHeader(header: AreaHeader) {
    Column(Modifier.padding(top = 24.dp, bottom = 4.dp, start = 4.dp)) {
        Text(header.current, style = MaterialTheme.typography.headlineSmall, color = NightColors.OnBackground)
        if (header.stepLabel.isNotBlank()) {
            Text(header.stepLabel, style = MaterialTheme.typography.labelSmall, color = NightColors.OnBackgroundMuted)
        }
    }
}

/** Top bar with back arrow and, if wanted, tabs; the main bar stays visible. */
@Composable
private fun SectionScreen(
    title: String,
    subtitle: String?,
    backTo: TopLevelDestination,
    onBack: () -> Unit,
    tabs: List<Pair<String, Boolean>> = emptyList(),
    onSelectTab: (Int) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val backLabel = stringResource(backTo.label)
    Column(Modifier.fillMaxSize()) {
        NightTopBar(
            title = title,
            backIcon = arrowBackIcon,
            backDescription = stringResource(Res.string.back_to, backLabel),
            onBack = onBack,
            subtitle = subtitle,
        )
        if (tabs.isNotEmpty()) {
            NightTabRow(
                labels = tabs.map { it.first },
                selectedIndex = tabs.indexOfFirst { it.second }.coerceAtLeast(0),
                onSelect = onSelectTab,
            )
        }
        Box(Modifier.weight(1f).fillMaxWidth()) { content() }
    }
}

/** Phone: overview or sub-area. Wide: fixed second column and the content on the right. */
@Composable
private fun AreaLayout(
    isWide: Boolean,
    entries: List<NavEntry>,
    header: AreaHeader,
    area: TopLevelDestination,
    subtitle: String?,
    selectedTitle: StringResource?,
    onBack: () -> Unit,
    tabs: List<Pair<StringResource, Boolean>> = emptyList(),
    onSelectTab: (Int) -> Unit = {},
    content: (@Composable () -> Unit)?,
) {
    when {
        isWide -> Row(Modifier.fillMaxSize()) {
            EntryList(
                entries = entries,
                isWide = true,
                header = header,
                modifier = Modifier.width(secondColumnWidth).fillMaxHeight(),
            )
            VerticalDivider()
            Box(Modifier.weight(1f).fillMaxHeight()) {
                if (content != null) {
                    content()
                } else {
                    Text(stringResource(Res.string.area_choose), Modifier.padding(16.dp))
                }
            }
        }

        content == null || selectedTitle == null -> Column(Modifier.fillMaxSize()) {
            TeleprompterHeader(
                stepLabel = header.stepLabel,
                current = header.current,
                previous = header.previous,
                compact = true,
            )
            NightPanel(Modifier.weight(1f), scrollable = false) {
                EntryList(entries, isWide = false, header = header, modifier = Modifier.weight(1f))
            }
        }

        else -> SectionScreen(
            title = stringResource(selectedTitle),
            subtitle = subtitle,
            backTo = area,
            onBack = onBack,
            tabs = tabs.map { stringResource(it.first) to it.second },
            onSelectTab = onSelectTab,
            content = content,
        )
    }
}

@Composable
internal fun CongregationArea(
    route: AppRoute.Congregation,
    visible: VisibleNavigation,
    requestTarget: RequestTarget?,
    currentUser: AppUser,
    isWide: Boolean,
    congregation: SelectedCongregation?,
    pendingApprovals: Int?,
    actions: AppNavigationActions,
) {
    val selected = route.section
    val entries = congregationEntries(
        sections = visible.congregationSections,
        selected = selected,
        isWide = isWide,
        pendingApprovals = pendingApprovals,
        onOpen = actions.onOpenCongregationSection,
    )
    val talkTabs = talkPlanningTabs(visible.congregationSections, selected, isWide)
    AreaLayout(
        isWide = isWide,
        entries = entries,
        header = congregationHeader(
            congregation,
            areaLabel = stringResource(TopLevelDestination.CONGREGATION.label),
            circuitLabel = congregation
                ?.let { stringResource(Res.string.header_circuit, it.circuitDisplayName) }
                .orEmpty(),
        ),
        area = TopLevelDestination.CONGREGATION,
        subtitle = congregation?.displayName,
        selectedTitle = if (talkTabs.isActive) Res.string.talk_planning else selected?.label,
        onBack = actions.onBack,
        tabs = talkTabs.labels,
        onSelectTab = { index -> actions.onOpenCongregationSection(talkTabs.sections[index]) },
        content = selected?.let { section ->
            { CongregationSectionContent(section, currentUser, route, requestTarget, actions) }
        },
    )
}

@Composable
internal fun GlobalArea(
    route: AppRoute.Global,
    visible: VisibleNavigation,
    currentUser: AppUser,
    isWide: Boolean,
    congregation: SelectedCongregation?,
    actions: AppNavigationActions,
) {
    val selected = route.section
    val entries = globalEntries(visible.globalSections, selected, actions.onOpenGlobalSection)
    AreaLayout(
        isWide = isWide,
        entries = entries,
        header = globalHeader(
            areaLabel = stringResource(TopLevelDestination.GLOBAL_ADMIN.label),
            stepLabel = stringResource(TopLevelDestination.GLOBAL_ADMIN.navLabel).uppercase(),
        ),
        area = TopLevelDestination.GLOBAL_ADMIN,
        subtitle = congregation?.displayName,
        selectedTitle = selected?.label,
        onBack = actions.onBack,
        content = selected?.let { section -> { GlobalSectionContent(section, currentUser) } },
    )
}

@Composable
private fun CongregationSectionContent(
    section: CongregationSection,
    currentUser: AppUser,
    route: AppRoute.Congregation,
    requestTarget: RequestTarget?,
    actions: AppNavigationActions,
) {
    when (section) {
        CongregationSection.GENERAL_DATA -> CongregationMetadataRoute(currentUser, ownOnly = true)
        CongregationSection.USER_MANAGEMENT -> UserManagementRoute(currentUser)
        CongregationSection.SPECIAL_EVENTS -> SpecialEventRoute(currentUser)
        CongregationSection.EVENT_TYPES -> EventTypeRoute(currentUser)
        CongregationSection.ANNOUNCEMENTS -> AnnouncementRoute(currentUser)
        CongregationSection.MY_SERVICE_GROUP -> OwnServiceGroupRoute(currentUser)
        CongregationSection.MIDWEEK_PLANNING ->
            Text("leben_und_dienst \n Schätze \n uns verbessern \n leben als christ", Modifier.padding(16.dp))
        CongregationSection.WEEKEND_TALKS ->
            TalkScheduleRoute(
                currentUser,
                actions.onOpenTalkHistory,
                actions.onOpenExternalSpeaker,
                route.scheduleDate,
                actions.onOpenRequest,
            )
        CongregationSection.TALK_REQUESTS ->
            SpeakerRequestsRoute(
                currentUser,
                actions.onOpenExternalSpeaker,
                requestTarget,
                actions.onConsumeRequestTarget,
                actions.onOpenScheduleDate,
                route.focusRequestId,
            )
        CongregationSection.CONGREGATION_TALKS -> CongregationTalksRoute(currentUser)
        CongregationSection.EXTERNAL_SPEAKERS -> ExternalDirectoryRoute(currentUser, route.directorySpeakerId)
        CongregationSection.TALK_HISTORY ->
            TalkHistoryRoute(currentUser, route.historyTalkNumber, actions.onOpenRequestDraft)
        CongregationSection.TALK_IMPORT_EXPORT -> TalkImportExportRoute(currentUser)
    }
}

@Composable
private fun GlobalSectionContent(section: GlobalSection, currentUser: AppUser) {
    when (section) {
        GlobalSection.ORGANIZATION -> OrganizationRoute(currentUser)
        GlobalSection.TALK_REFERENCE -> TalkReferenceRoute(currentUser)
        GlobalSection.APP_VERSION -> AppVersionRoute(currentUser)
    }
}
