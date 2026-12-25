package de.geosphere.congregationplaner.user.presentation.access

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import de.geosphere.congregationplaner.theming.NightColors

/** Hint text for accounts waiting for the approval of the congregation admin; the e-mail is highlighted. */
internal fun approvalMessage(email: String): AnnotatedString = accountMessage(
    email,
    " wurde angelegt, ist aber noch nicht freigegeben. Bitte wende dich an den Admin deiner Versammlung.",
)

/** Hint text for accounts that signed in as global admin but are not registered. */
internal fun globalAdminMessage(email: String): AnnotatedString = accountMessage(
    email,
    " ist noch nicht als globaler Admin eingetragen. Globale Admins gehören zu keiner Versammlung; " +
        "eintragen kann dich nur der Betreiber der App. Gehörst du zu einer Versammlung, " +
        "melde dich ab und wähle sie bei der Anmeldung.",
)

/** Hint text for new accounts that must confirm their e-mail address before joining a congregation. */
internal fun joinVerificationMessage(email: String): AnnotatedString = accountMessage(
    email,
    " ist noch nicht bestätigt. Wir haben dir eine E-Mail geschickt: Öffne den Link darin, dann kannst du den " +
        "Beitritt zu deiner Versammlung beantragen. Hast du sie erneut gesendet, gilt nur der Link aus der " +
        "neuesten Mail.",
)

private fun accountMessage(email: String, rest: String): AnnotatedString = buildAnnotatedString {
    append("Dein Konto ")
    withStyle(SpanStyle(color = NightColors.OnBackground, fontWeight = FontWeight.Medium)) { append(email) }
    append(rest)
}
