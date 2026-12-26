package de.geosphere.congregationplaner.presentation.text

import androidx.compose.runtime.Composable
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.raw_text
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A text chosen by plain Kotlin code and translated where it is shown. */
data class UiText(val res: StringResource, val args: List<Any> = emptyList())

/** The text of this failure as it is, or [fallback] if it has none. */
internal fun Throwable.messageOr(fallback: StringResource): UiText =
    message?.let { UiText(Res.string.raw_text, listOf(it)) } ?: UiText(fallback)

// stringResource only takes varargs, so the list has to be spread.
@Suppress("SpreadOperator")
@Composable
internal fun UiText.resolve(): String =
    if (args.isEmpty()) stringResource(res) else stringResource(res, *args.toTypedArray())
