package de.geosphere.congregationplaner.event.presentation

import congregationplaner.uilib.generated.resources.Res
import congregationplaner.uilib.generated.resources.allDrawableResources
import congregationplaner.uilib.generated.resources.ic_cp_square
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.event.domain.model.SpecialEvent
import org.jetbrains.compose.resources.DrawableResource

private const val ICON_PREFIX = "ic_cp_"

/** The graphic for the stored icon name of an event type (ADR-0036); unknown or missing yields the square. */
internal fun eventTypeIcon(name: String?): DrawableResource =
    name?.let { Res.allDrawableResources[it] } ?: Res.drawable.ic_cp_square

/** All selectable icons of the app set, sorted by name. */
internal val eventIconNames: List<String> by lazy {
    Res.allDrawableResources.keys.filter { it.startsWith(ICON_PREFIX) }.sorted()
}

/** The name without prefix and with blanks, e.g. "arena duo"; this is how the selection shows and searches it. */
internal fun iconLabel(name: String): String = name.removePrefix(ICON_PREFIX).replace('_', ' ')

/** Icons whose label contains all words of the search (ignoring case); an empty search shows all. */
internal fun List<String>.matchingIcons(query: String): List<String> {
    val words = query.lowercase().split(' ', '_').filter(String::isNotBlank)
    return filter { name -> words.all { it in iconLabel(name) } }
}

/** The icon name of the event type of a special event; `null` without a type or for a deleted type. */
internal fun specialEventIconName(event: SpecialEvent, types: List<EventType>): String? =
    event.eventTypeId?.let { id -> types.firstOrNull { it.id == id }?.icon }
