package de.geosphere.congregationplaner.user.presentation.profile

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.placeholder_date
import congregationplaner.shared.generated.resources.placeholder_first_name
import congregationplaner.shared.generated.resources.placeholder_last_name
import congregationplaner.shared.generated.resources.placeholder_my_first_name
import congregationplaner.shared.generated.resources.placeholder_my_last_name
import congregationplaner.shared.generated.resources.placeholder_talk
import congregationplaner.shared.generated.resources.placeholder_talk_number
import congregationplaner.shared.generated.resources.placeholder_talk_title
import congregationplaner.shared.generated.resources.placeholder_time
import congregationplaner.shared.generated.resources.placeholder_weekday
import congregationplaner.shared.generated.resources.placeholder_year
import de.geosphere.congregationplaner.user.domain.model.MessagePlaceholder
import org.jetbrains.compose.resources.StringResource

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

/** What a placeholder stands for. */
internal val MessagePlaceholder.description: StringResource
    get() = when (this) {
        MessagePlaceholder.FIRST_NAME -> Res.string.placeholder_first_name
        MessagePlaceholder.LAST_NAME -> Res.string.placeholder_last_name
        MessagePlaceholder.WEEKDAY -> Res.string.placeholder_weekday
        MessagePlaceholder.DATE -> Res.string.placeholder_date
        MessagePlaceholder.YEAR -> Res.string.placeholder_year
        MessagePlaceholder.TIME -> Res.string.placeholder_time
        MessagePlaceholder.TALK -> Res.string.placeholder_talk
        MessagePlaceholder.TALK_NUMBER -> Res.string.placeholder_talk_number
        MessagePlaceholder.TALK_TITLE -> Res.string.placeholder_talk_title
        MessagePlaceholder.MY_FIRST_NAME -> Res.string.placeholder_my_first_name
        MessagePlaceholder.MY_LAST_NAME -> Res.string.placeholder_my_last_name
    }

/** All placeholders with their meaning, one per line, for the hint above the templates. */
internal fun placeholderHelpText(descriptions: List<String>): String =
    MessagePlaceholder.entries.zip(descriptions).joinToString("\n") { (placeholder, description) ->
        "${placeholder.key} – $description"
    }
