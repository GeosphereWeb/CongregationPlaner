package de.geosphere.congregationplaner.presentation.navigation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.global_app_version
import congregationplaner.shared.generated.resources.global_organization
import congregationplaner.shared.generated.resources.global_talk_reference
import congregationplaner.shared.generated.resources.group_administration
import congregationplaner.shared.generated.resources.group_planning
import congregationplaner.shared.generated.resources.nav_congregation
import congregationplaner.shared.generated.resources.nav_global_admin
import congregationplaner.shared.generated.resources.nav_global_admin_short
import congregationplaner.shared.generated.resources.nav_home
import congregationplaner.shared.generated.resources.nav_settings
import congregationplaner.shared.generated.resources.section_announcements
import congregationplaner.shared.generated.resources.section_announcements_hint
import congregationplaner.shared.generated.resources.section_congregation_talks
import congregationplaner.shared.generated.resources.section_congregation_talks_tab
import congregationplaner.shared.generated.resources.section_event_types
import congregationplaner.shared.generated.resources.section_event_types_hint
import congregationplaner.shared.generated.resources.section_external_speakers
import congregationplaner.shared.generated.resources.section_external_speakers_tab
import congregationplaner.shared.generated.resources.section_general_data
import congregationplaner.shared.generated.resources.section_general_data_hint
import congregationplaner.shared.generated.resources.section_import_export
import congregationplaner.shared.generated.resources.section_import_export_tab
import congregationplaner.shared.generated.resources.section_midweek_planning
import congregationplaner.shared.generated.resources.section_midweek_planning_hint
import congregationplaner.shared.generated.resources.section_my_service_group
import congregationplaner.shared.generated.resources.section_my_service_group_hint
import congregationplaner.shared.generated.resources.section_special_events
import congregationplaner.shared.generated.resources.section_special_events_hint
import congregationplaner.shared.generated.resources.section_talk_history
import congregationplaner.shared.generated.resources.section_talk_requests
import congregationplaner.shared.generated.resources.section_talk_requests_tab
import congregationplaner.shared.generated.resources.section_user_management
import congregationplaner.shared.generated.resources.section_user_management_hint
import congregationplaner.shared.generated.resources.section_weekend_talks
import congregationplaner.shared.generated.resources.section_weekend_talks_tab
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

/** The four main areas of the app (bar at the bottom on the phone, at the side on tablet and desktop). */
/** [navLabel] is the short label of the bottom bar, which has room for one line only. */
enum class TopLevelDestination(val label: StringResource, val navLabel: StringResource = label) {
    HOME(Res.string.nav_home),
    CONGREGATION(Res.string.nav_congregation),
    GLOBAL_ADMIN(Res.string.nav_global_admin, navLabel = Res.string.nav_global_admin_short),
    SETTINGS(Res.string.nav_settings),
}

/** The groups of the overview in the main area "Versammlung". */
enum class CongregationGroup(val label: StringResource) {
    ADMINISTRATION(Res.string.group_administration),
    PLANNING(Res.string.group_planning),
}

/**
 * The sub-areas of "Versammlung". [nested] marks entries shown indented below the previous entry in the overview (the
 * parts of the talk planning below the planning).
 */
enum class CongregationSection(
    val label: StringResource,
    val group: CongregationGroup,
    val nested: Boolean = false,
    val tabLabel: StringResource = label,
    val supportingText: StringResource? = null,
) {
    GENERAL_DATA(
        Res.string.section_general_data,
        CongregationGroup.ADMINISTRATION,
        supportingText = Res.string.section_general_data_hint,
    ),
    USER_MANAGEMENT(
        Res.string.section_user_management,
        CongregationGroup.ADMINISTRATION,
        supportingText = Res.string.section_user_management_hint,
    ),
    SPECIAL_EVENTS(
        Res.string.section_special_events,
        CongregationGroup.ADMINISTRATION,
        supportingText = Res.string.section_special_events_hint,
    ),
    EVENT_TYPES(
        Res.string.section_event_types,
        CongregationGroup.ADMINISTRATION,
        supportingText = Res.string.section_event_types_hint,
    ),
    ANNOUNCEMENTS(
        Res.string.section_announcements,
        CongregationGroup.ADMINISTRATION,
        supportingText = Res.string.section_announcements_hint,
    ),
    MY_SERVICE_GROUP(
        Res.string.section_my_service_group,
        CongregationGroup.ADMINISTRATION,
        supportingText = Res.string.section_my_service_group_hint,
    ),
    MIDWEEK_PLANNING(
        Res.string.section_midweek_planning,
        CongregationGroup.PLANNING,
        supportingText = Res.string.section_midweek_planning_hint,
    ),
    WEEKEND_TALKS(
        Res.string.section_weekend_talks,
        CongregationGroup.PLANNING,
        nested = true,
        tabLabel = Res.string.section_weekend_talks_tab,
    ),
    TALK_REQUESTS(
        Res.string.section_talk_requests,
        CongregationGroup.PLANNING,
        nested = true,
        tabLabel = Res.string.section_talk_requests_tab,
    ),
    CONGREGATION_TALKS(
        Res.string.section_congregation_talks,
        CongregationGroup.PLANNING,
        nested = true,
        tabLabel = Res.string.section_congregation_talks_tab,
    ),
    EXTERNAL_SPEAKERS(
        Res.string.section_external_speakers,
        CongregationGroup.PLANNING,
        nested = true,
        tabLabel = Res.string.section_external_speakers_tab,
    ),
    TALK_HISTORY(Res.string.section_talk_history, CongregationGroup.PLANNING, nested = true),
    TALK_IMPORT_EXPORT(
        Res.string.section_import_export,
        CongregationGroup.PLANNING,
        nested = true,
        tabLabel = Res.string.section_import_export_tab,
    ),
    ;

    companion object {
        /** The sub-areas of the talk planning; on the phone they are tabs, on large windows indented. */
        val talkPlanning: List<CongregationSection> =
            listOf(
                WEEKEND_TALKS,
                TALK_REQUESTS,
                CONGREGATION_TALKS,
                EXTERNAL_SPEAKERS,
                TALK_HISTORY,
                TALK_IMPORT_EXPORT,
            )
    }
}

/** The sub-areas of Res.string.nav_global_admin. */
enum class GlobalSection(val label: StringResource) {
    /** Regions to congregations to click through (ADR-0017). */
    ORGANIZATION(Res.string.global_organization),
    TALK_REFERENCE(Res.string.global_talk_reference),

    /** The oldest app version that may still be used (ADR-0056). */
    APP_VERSION(Res.string.global_app_version),
}

/** What the signed-in user may see. The main areas follow from the visible sub-areas. */
data class VisibleNavigation(
    val congregationSections: List<CongregationSection> = emptyList(),
    val globalSections: List<GlobalSection> = emptyList(),
) {
    val topLevel: List<TopLevelDestination> = buildList {
        add(TopLevelDestination.HOME)
        if (congregationSections.isNotEmpty()) add(TopLevelDestination.CONGREGATION)
        if (globalSections.isNotEmpty()) add(TopLevelDestination.GLOBAL_ADMIN)
        add(TopLevelDestination.SETTINGS)
    }
}

/** Actions of the navigation; bundled so that the composables keep manageable signatures. */
data class AppNavigationActions(
    val onSelect: (TopLevelDestination) -> Unit = {},
    val onOpenCongregationSection: (CongregationSection?) -> Unit = {},
    val onOpenGlobalSection: (GlobalSection?) -> Unit = {},
    val onOpenTalkHistory: (Int) -> Unit = {},
    val onOpenExternalSpeaker: (String) -> Unit = {},
    val onOpenScheduleDate: (LocalDate) -> Unit = {},
    val onOpenRequestDraft: (RequestTarget) -> Unit = {},
    val onOpenRequest: (String) -> Unit = {},
    val onConsumeRequestTarget: () -> Unit = {},
    val onSignOut: () -> Unit = {},
    val onBack: () -> Unit = {},
)

/** Every action that leaves the current screen runs through [leave] first (asks while data is unsaved). */
fun AppNavigationActions.guardedBy(leave: (() -> Unit) -> Unit): AppNavigationActions = copy(
    onSelect = { destination -> leave { onSelect(destination) } },
    onOpenCongregationSection = { section -> leave { onOpenCongregationSection(section) } },
    onOpenGlobalSection = { section -> leave { onOpenGlobalSection(section) } },
    onOpenTalkHistory = { number -> leave { onOpenTalkHistory(number) } },
    onOpenExternalSpeaker = { id -> leave { onOpenExternalSpeaker(id) } },
    onOpenScheduleDate = { date -> leave { onOpenScheduleDate(date) } },
    onOpenRequestDraft = { target -> leave { onOpenRequestDraft(target) } },
    onOpenRequest = { id -> leave { onOpenRequest(id) } },
    onSignOut = { leave(onSignOut) },
    onBack = { leave(onBack) },
)
