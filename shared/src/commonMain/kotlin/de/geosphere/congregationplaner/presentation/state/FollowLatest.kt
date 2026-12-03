package de.geosphere.congregationplaner.presentation.state

/**
 * Der neue Stand, mit dem ein offener Editor neu geöffnet werden soll, wenn jemand anderes seinen Eintrag geändert
 * hat (CP-218); `null` lässt den Editor, wie er ist: mit eigenen Änderungen oder während des Speicherns ([keep]),
 * wenn der Eintrag nicht mehr da ist oder sich nicht geändert hat.
 */
internal fun <T> followLatest(original: T?, latest: T?, keep: Boolean): T? =
    latest.takeIf { !keep && it != null && it != original }
