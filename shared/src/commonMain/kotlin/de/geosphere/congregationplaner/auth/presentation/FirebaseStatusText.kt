package de.geosphere.congregationplaner.auth.presentation

/**
 * Status line about Firebase: [ready] is `null` while Firebase starts; without a connection Firebase does not help
 * either. If everything works it is empty so that users see no technical message.
 */
internal fun firebaseStatusText(ready: Boolean?, online: Boolean): String = when {
    ready == null -> "Firebase wird initialisiert..."
    !ready -> "Firebase nicht konfiguriert"
    !online -> "Keine Internetverbindung"
    else -> ""
}
