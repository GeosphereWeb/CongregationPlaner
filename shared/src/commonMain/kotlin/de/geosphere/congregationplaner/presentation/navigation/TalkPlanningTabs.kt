package de.geosphere.congregationplaner.presentation.navigation

import org.jetbrains.compose.resources.StringResource

/** The tabs of the talk planning; empty if it does not appear as tabs. */
internal data class TalkPlanningTabs(val sections: List<CongregationSection>, val selected: CongregationSection?) {
    val isActive: Boolean get() = sections.isNotEmpty()

    /** Label and selection per tab. */
    val labels: List<Pair<StringResource, Boolean>> get() = sections.map { it.tabLabel to (it == selected) }
}

/**
 * The talk planning is an area with tabs on the phone, on large windows the parts are in the column.
 * Tabs exist only while one of its parts is selected.
 */
internal fun talkPlanningTabs(
    visible: List<CongregationSection>,
    selected: CongregationSection?,
    isWide: Boolean,
): TalkPlanningTabs {
    val talk = visible.filter { it in CongregationSection.talkPlanning }
    val active = !isWide && selected != null && selected in talk
    return TalkPlanningTabs(if (active) talk else emptyList(), selected)
}
