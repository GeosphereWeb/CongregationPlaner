package de.geosphere.congregationplaner.presentation.navigation

import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import kotlinx.datetime.LocalDate

/** Die vier Hauptbereiche der App (Leiste unten auf dem Handy, seitlich auf Tablet und Desktop). */
/** [navLabel] is the short label of the bottom bar, which has room for one line only. */
enum class TopLevelDestination(val label: String, val navLabel: String = label) {
    HOME("Home"),
    CONGREGATION("Versammlung"),
    GLOBAL_ADMIN("Globale Verwaltung", navLabel = "Global"),
    SETTINGS("Einstellungen"),
}

/** Die Gruppen der Übersicht im Hauptbereich „Versammlung“. */
enum class CongregationGroup(val label: String) {
    ADMINISTRATION("Verwaltung"),
    PLANNING("Planung"),
}

/**
 * Die Unterbereiche von „Versammlung“. [nested] markiert Einträge, die in der Übersicht eingerückt unter dem
 * vorigen Eintrag stehen (die Teile der Vortragsplanung unter der Planung).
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
        /** Die Unterbereiche der Vortragsplanung; auf dem Handy sind sie Tabs, auf großen Fenstern eingerückt. */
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

/** Die Unterbereiche von „Globale Verwaltung“. */
enum class GlobalSection(val label: String) {
    /** Regionen bis Versammlungen zum Durchklicken (ADR-0017). */
    ORGANIZATION("Organisation"),
    TALK_REFERENCE("Vortragsliste & Ereignisse"),

    /** The oldest app version that may still be used (ADR-0056). */
    APP_VERSION("App-Version"),
}

/** Was der angemeldete Nutzer sehen darf. Die Hauptbereiche ergeben sich aus den sichtbaren Unterbereichen. */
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

/** Aktionen der Navigation; gebündelt, damit die Composables überschaubare Signaturen behalten. */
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
