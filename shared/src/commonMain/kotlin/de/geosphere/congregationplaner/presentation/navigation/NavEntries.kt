package de.geosphere.congregationplaner.presentation.navigation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.talk_planning
import congregationplaner.shared.generated.resources.talk_planning_hint
import congregationplaner.uilib.generated.resources.ic_cp_assembly_hall_duo
import congregationplaner.uilib.generated.resources.ic_cp_speaker_audience_duo
import de.geosphere.congregationplaner.home.presentation.approvalsBadge
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.ui.chip.StatusTone
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.StringResource
import congregationplaner.uilib.generated.resources.Res as UiRes

internal val TALK_PLANNING_LABEL = Res.string.talk_planning

/**
 * An entry of the overview or the second column. [group] structures the list, [nested] indents the entry,
 * [tone] colours the subtext, [badge] is a short mark such as "1 offen" and [heading] a non-clickable entry.
 */
internal data class NavEntry(
    val label: StringResource,
    val group: CongregationGroup? = null,
    val nested: Boolean = false,
    val selected: Boolean = false,
    val supportingText: StringResource? = null,
    val tone: StatusTone? = null,
    val badge: UiText? = null,
    val heading: Boolean = false,
    val onClick: () -> Unit = {},
)

/** Colour of the group heading and the edge of indented entries; "Planung" stays muted. */
internal val CongregationGroup.tone: StatusTone?
    get() = if (this == CongregationGroup.ADMINISTRATION) StatusTone.Gold else null

/** Icon before the group heading. */
internal val CongregationGroup.icon: DrawableResource
    get() = when (this) {
        CongregationGroup.ADMINISTRATION -> UiRes.drawable.ic_cp_assembly_hall_duo
        CongregationGroup.PLANNING -> UiRes.drawable.ic_cp_speaker_audience_duo
    }

/**
 * The entries of "Versammlung". The talk planning is a single entry on the phone whose parts are tabs; on large
 * windows it is a heading with the three parts below.
 */
internal fun congregationEntries(
    sections: List<CongregationSection>,
    selected: CongregationSection?,
    isWide: Boolean,
    pendingApprovals: Int? = null,
    onOpen: (CongregationSection) -> Unit,
): List<NavEntry> = buildList {
    val talk = sections.filter { it in CongregationSection.talkPlanning }
    sections.forEach { section ->
        if (section !in talk) {
            add(
                NavEntry(
                    label = section.label,
                    group = section.group,
                    nested = section.nested,
                    selected = section == selected,
                    supportingText = section.supportingText,
                    tone = if (section == CongregationSection.MIDWEEK_PLANNING) StatusTone.Sky else null,
                    badge = approvalsBadge(pendingApprovals).takeIf { section == CongregationSection.USER_MANAGEMENT },
                    onClick = { onOpen(section) },
                ),
            )
        } else if (section == talk.first()) {
            if (isWide) {
                add(NavEntry(TALK_PLANNING_LABEL, section.group, heading = true))
                talk.forEach { part ->
                    add(
                        NavEntry(
                            label = part.label,
                            group = part.group,
                            nested = true,
                            selected = part == selected,
                            onClick = { onOpen(part) },
                        ),
                    )
                }
            } else {
                add(
                    NavEntry(
                        label = TALK_PLANNING_LABEL,
                        group = section.group,
                        selected = selected in talk,
                        supportingText = Res.string.talk_planning_hint,
                        tone = StatusTone.Mint,
                        onClick = { onOpen(talk.first()) },
                    ),
                )
            }
        }
    }
}

internal fun globalEntries(
    sections: List<GlobalSection>,
    selected: GlobalSection?,
    onOpen: (GlobalSection) -> Unit,
): List<NavEntry> = sections.map { section ->
    NavEntry(label = section.label, selected = section == selected, onClick = { onOpen(section) })
}
