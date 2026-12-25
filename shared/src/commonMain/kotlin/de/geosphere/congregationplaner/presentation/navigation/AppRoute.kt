package de.geosphere.congregationplaner.presentation.navigation

import kotlinx.datetime.LocalDate

/** An entry in the back stack. The fields for jumps preselect something in the area. */
sealed interface AppRoute {
    val destination: TopLevelDestination

    data object Home : AppRoute {
        override val destination = TopLevelDestination.HOME
    }

    data object Settings : AppRoute {
        override val destination = TopLevelDestination.SETTINGS
    }

    /** [section] `null` is the overview of "Versammlung". */
    data class Congregation(
        val section: CongregationSection? = null,
        val historyTalkNumber: Int? = null,
        val directorySpeakerId: String? = null,
        val scheduleDate: LocalDate? = null,
        val focusRequestId: String? = null,
    ) : AppRoute {
        override val destination: TopLevelDestination get() = TopLevelDestination.CONGREGATION
    }

    /** [section] `null` is the overview of "Globale Verwaltung". */
    data class Global(val section: GlobalSection? = null) : AppRoute {
        override val destination: TopLevelDestination get() = TopLevelDestination.GLOBAL_ADMIN
    }
}
