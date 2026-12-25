package de.geosphere.congregationplaner.presentation.state

/**
 * The new state with which an open editor should be reopened when someone else changed its entry (CP-218); `null`
 * leaves the editor as it is: with own changes or while saving ([keep]), when the entry is gone or has not changed.
 */
internal fun <T> followLatest(original: T?, latest: T?, keep: Boolean): T? =
    latest.takeIf { !keep && it != null && it != original }
