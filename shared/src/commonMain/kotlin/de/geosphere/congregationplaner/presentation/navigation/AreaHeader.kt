package de.geosphere.congregationplaner.presentation.navigation

import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation

/** Texts of the header area of an overview (see `TeleprompterHeader`). */
internal data class AreaHeader(val stepLabel: String, val previous: List<String>, val current: String)

/** Global admins have no congregation ([congregation] is `null`, ADR-0013); the line then stays empty. */
internal fun homeHeader(congregation: SelectedCongregation?, todayLabel: String, title: String) = AreaHeader(
    stepLabel = congregation?.displayName?.uppercase().orEmpty(),
    previous = listOf(todayLabel),
    current = title,
)

internal fun congregationHeader(congregation: SelectedCongregation?, areaLabel: String, circuitLabel: String) =
    AreaHeader(
        stepLabel = circuitLabel,
        previous = listOf(areaLabel),
        current = congregation?.displayName.orEmpty(),
    )

internal fun globalHeader(areaLabel: String, stepLabel: String) =
    AreaHeader(stepLabel = stepLabel, previous = emptyList(), current = areaLabel)
