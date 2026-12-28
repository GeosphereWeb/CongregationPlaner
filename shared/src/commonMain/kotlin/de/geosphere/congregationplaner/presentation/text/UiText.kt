package de.geosphere.congregationplaner.presentation.text

import androidx.compose.runtime.Composable
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.raw_text
import congregationplaner.shared.generated.resources.weekdays_short
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import de.geosphere.congregationplaner.talk.presentation.common.weekdayShortName
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringArrayResource
import org.jetbrains.compose.resources.stringResource

/** Stands for the short weekday of [date] in the arguments of a [UiText]. */
internal data class ShortWeekday(val date: LocalDate)

/** A text chosen by plain Kotlin code and translated where it is shown; [args] may hold further texts and dates. */
data class UiText(val res: StringResource, val args: List<Any> = emptyList())

/** [value] shown as it is, e.g. a name. */
internal fun rawText(value: String): UiText = UiText(Res.string.raw_text, listOf(value))

/** The translated [this] texts, joined with [separator]. */
@Composable
internal fun List<UiText>.resolveJoined(separator: String): String = map { it.resolve() }.joinToString(separator)

/** The text of this failure as it is, or [fallback] if it has none. */
internal fun Throwable.messageOr(fallback: StringResource): UiText =
    knownText() ?: message?.let { UiText(Res.string.raw_text, listOf(it)) } ?: UiText(fallback)

/** [this] outside of composition, e.g. for system notifications. */
@Suppress("SpreadOperator")
internal suspend fun UiText.load(): String =
    getString(res, *args.map { if (it is UiText) it.load() else it }.toTypedArray())

// stringResource only takes varargs, so the list has to be spread.
@Suppress("SpreadOperator")
@Composable
internal fun UiText.resolve(): String {
    if (args.isEmpty()) return stringResource(res)
    val resolved = args.map {
        when (it) {
            is UiText -> it.resolve()
            is LocalDate -> it.toDisplayText(stringArrayResource(Res.array.weekdays_short))
            is ShortWeekday -> it.date.weekdayShortName(stringArrayResource(Res.array.weekdays_short))
            else -> it
        }
    }
    return stringResource(res, *resolved.toTypedArray())
}
