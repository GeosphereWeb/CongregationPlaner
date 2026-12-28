package de.geosphere.congregationplaner.auth.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.login_firebase_init
import congregationplaner.shared.generated.resources.login_firebase_missing
import congregationplaner.shared.generated.resources.login_offline
import org.jetbrains.compose.resources.StringResource

/**
 * Status line about Firebase: [ready] is `null` while Firebase starts; without a connection Firebase does not help
 * either. If everything works it is empty so that users see no technical message.
 */
internal fun firebaseStatusText(ready: Boolean?, online: Boolean): StringResource? = when {
    ready == null -> Res.string.login_firebase_init
    !ready -> Res.string.login_firebase_missing
    !online -> Res.string.login_offline
    else -> null
}
