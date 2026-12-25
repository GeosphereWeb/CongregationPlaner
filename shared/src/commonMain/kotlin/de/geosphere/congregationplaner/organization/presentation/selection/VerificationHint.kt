package de.geosphere.congregationplaner.organization.presentation.selection

/** Text of the confirmation step; names the target address if known. */
internal fun verificationHint(congregationName: String, email: String?): String {
    val recipient = email?.trim()?.takeIf { it.isNotEmpty() }?.let { " an $it" }.orEmpty()
    return "Wir haben dir eine E-Mail$recipient geschickt. " +
        "Öffne den Link darin, dann legen wir „$congregationName“ an. " +
        "Hast du sie erneut gesendet, gilt nur der Link aus der neuesten Mail."
}
