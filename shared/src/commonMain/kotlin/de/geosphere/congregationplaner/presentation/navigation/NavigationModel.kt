package de.geosphere.congregationplaner.presentation.navigation

import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import kotlinx.datetime.LocalDate

/** The four main areas of the app (bar at the bottom on the phone, at the side on tablet and desktop). */
/** [navLabel] is the short label of the bottom bar, which has room for one line only. */
enum class TopLevelDestination(val label: String, val navLabel: String = label) {
    HOME("Home"),
    CONGREGATION("Versammlung"),
    GLOBAL_ADMIN("Globale Verwaltung", navLabel = "Global"),
    SETTINGS("Einstellungen"),
}

/** The groups of the overview in the main area "Versammlung". */
enum class CongregationGroup(val label: String) {
    ADMINISTRATION("Verwaltung"),
    PLANNING("Planung"),
}

/**
 * The sub-areas of "Versammlung". [nested] marks entries shown indented below the previous entry in the overview (the
 * parts of the talk planning below the planning).
 */
enum class CongregationSection(
    val label: String,
    val group: CongregationGroup,
    val nested: Boolean = false,
    val tabLabel: String = label,
    val supportingText: String? = null,
) {
    GENERAL_DATA(
        "Allgemeine Versammlungsdaten",
        CongregationGroup.ADMINISTRATION,
        supportingText = "Name, Zusammenkunftszeiten",
    ),
    USER_MANAGEMENT(
        "Userverwaltung",
        CongregationGroup.ADMINISTRATION,
        supportingText = "Mitglieder, Rollen, Freigaben",
    ),
    SPECIAL_EVENTS(
        "Besondere Ereignisse",
        CongregationGroup.ADMINISTRATION,
        supportingText = "Termine auf der Startseite",
    ),
    EVENT_TYPES(
        "Ereignisarten",
        CongregationGroup.ADMINISTRATION,
        supportingText = "Kongress, Dienstwoche … mit Icon",
    ),
    ANNOUNCEMENTS(
        "Mitteilungen",
        CongregationGroup.ADMINISTRATION,
        supportingText = "Benachrichtigung an Gruppen senden",
    ),
    MY_SERVICE_GROUP(
        "Meine Dienstgruppe",
        CongregationGroup.ADMINISTRATION,
        supportingText = "Mitglieder und Kontaktdaten",
    ),
    MIDWEEK_PLANNING("Planung unter der Woche", CongregationGroup.PLANNING, supportingText = "Aufgabenplaner"),
    WEEKEND_TALKS("Planung am Wochenende", CongregationGroup.PLANNING, nested = true, tabLabel = "Wochenplanung"),
    TALK_REQUESTS("Redneranfragen", CongregationGroup.PLANNING, nested = true, tabLabel = "Anfragen"),
    CONGREGATION_TALKS("Vorträge der Versammlung", CongregationGroup.PLANNING, nested = true, tabLabel = "Vorträge"),
    EXTERNAL_SPEAKERS("Externe Redner", CongregationGroup.PLANNING, nested = true, tabLabel = "Rednerliste"),
    TALK_HISTORY("Vortragshistorie", CongregationGroup.PLANNING, nested = true, tabLabel = "Vortragshistorie"),
    TALK_IMPORT_EXPORT("Import / Export", CongregationGroup.PLANNING, nested = true, tabLabel = "Import/Export"),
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

/** The sub-areas of "Globale Verwaltung". */
enum class GlobalSection(val label: String) {
    /** Regions to congregations to click through (ADR-0017). */
    ORGANIZATION("Organisation"),
    TALK_REFERENCE("Vortragsliste & Ereignisse"),

    /** The oldest app version that may still be used (ADR-0056). */
    APP_VERSION("App-Version"),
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
