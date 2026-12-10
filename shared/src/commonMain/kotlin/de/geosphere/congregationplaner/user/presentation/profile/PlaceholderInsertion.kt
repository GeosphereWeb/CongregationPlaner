package de.geosphere.congregationplaner.user.presentation.profile

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import de.geosphere.congregationplaner.user.domain.model.MessagePlaceholder

/** Setzt [key] an die Cursorstelle bzw. statt der Markierung; der Cursor steht danach hinter dem Platzhalter. */
internal fun TextFieldValue.withPlaceholder(key: String): TextFieldValue {
    val text = text.replaceRange(selection.min, selection.max, key)
    return TextFieldValue(text, TextRange(selection.min + key.length))
}

/** Übernimmt einen anderswo geänderten Text (z. B. gekürzt); Cursor und Markierung bleiben, soweit sie hineinpassen. */
internal fun TextFieldValue.syncedWith(text: String): TextFieldValue = if (this.text ==
    text
) {
    this
} else {
    copy(text = text)
}

/** Alle Platzhalter mit ihrer Bedeutung, je einer pro Zeile, für den Hinweis über den Vorlagen. */
internal fun placeholderHelpText(): String =
    MessagePlaceholder.entries.joinToString("\n") { "${it.key} – ${it.description}" }
