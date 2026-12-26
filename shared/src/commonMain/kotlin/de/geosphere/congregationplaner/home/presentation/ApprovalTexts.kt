package de.geosphere.congregationplaner.home.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.badge_open
import congregationplaner.shared.generated.resources.home_approvals_many
import congregationplaner.shared.generated.resources.home_approvals_none
import congregationplaner.shared.generated.resources.home_approvals_one
import de.geosphere.congregationplaner.presentation.text.UiText

internal fun approvalsTitle(count: Int): UiText = when (count) {
    0 -> UiText(Res.string.home_approvals_none)
    1 -> UiText(Res.string.home_approvals_one)
    else -> UiText(Res.string.home_approvals_many, listOf(count))
}

/** Badge on the user management; without open approvals there is none. */
internal fun approvalsBadge(count: Int?): UiText? =
    count?.takeIf { it > 0 }?.let { UiText(Res.string.badge_open, listOf(it)) }
