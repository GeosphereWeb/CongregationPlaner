package de.geosphere.congregationplaner.user.presentation.access

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import de.geosphere.congregationplaner.theming.NightColors

/** [text] with the [email] in it highlighted. */
internal fun accountMessage(text: String, email: String): AnnotatedString = buildAnnotatedString {
    append(text)
    val start = if (email.isEmpty()) -1 else text.indexOf(email)
    if (start >= 0) {
        val style = SpanStyle(color = NightColors.OnBackground, fontWeight = FontWeight.Medium)
        addStyle(style, start, start + email.length)
    }
}
