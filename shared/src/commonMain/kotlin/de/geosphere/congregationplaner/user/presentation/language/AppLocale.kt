package de.geosphere.congregationplaner.user.presentation.language

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

private val LocalAppLocale = staticCompositionLocalOf { "" }

/**
 * Shows [content] in the language [tag], or in the device language for `null` (ADR-0058). Being static, the local
 * recomposes everything below on a change without discarding remembered state.
 */
@Composable
fun ProvideAppLocale(tag: String?, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalAppLocale provides applyPlatformLocale(tag), content = content)
}

/** Makes [tag] the default locale, which the Compose resources read; returns the active language tag. */
@Composable
internal expect fun applyPlatformLocale(tag: String?): String
