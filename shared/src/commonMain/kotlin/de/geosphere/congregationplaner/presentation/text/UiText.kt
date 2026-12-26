package de.geosphere.congregationplaner.presentation.text

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** A text chosen by plain Kotlin code and translated where it is shown. */
internal data class UiText(val res: StringResource, val args: List<Any> = emptyList())

// stringResource only takes varargs, so the list has to be spread.
@Suppress("SpreadOperator")
@Composable
internal fun UiText.resolve(): String =
    if (args.isEmpty()) stringResource(res) else stringResource(res, *args.toTypedArray())
