package de.geosphere.congregationplaner.user.presentation.profile

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import de.geosphere.congregationplaner.user.domain.model.MessagePlaceholder

/** Puts [key] at the cursor position or instead of the selection; the cursor is behind the placeholder afterwards. */
internal fun TextFieldValue.withPlaceholder(key: String): TextFieldValue {
    val text = text.replaceRange(selection.min, selection.max, key)
    return TextFieldValue(text, TextRange(selection.min + key.length))
}

/** Takes over a text changed elsewhere (e.g. cut); cursor and selection stay as far as they fit. */
internal fun TextFieldValue.syncedWith(text: String): TextFieldValue = if (this.text ==
    text
) {
    this
} else {
    copy(text = text)
}

/** All placeholders with their meaning, one per line, for the hint above the templates. */
internal fun placeholderHelpText(): String =
    MessagePlaceholder.entries.joinToString("\n") { "${it.key} – ${it.description}" }
