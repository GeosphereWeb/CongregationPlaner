package de.geosphere.congregationplaner.user.presentation.language

import androidx.compose.runtime.Composable
import java.util.Locale

// Initialized before the first override, so it still is the device language.
private val systemLocale: Locale = Locale.getDefault()

@Composable
internal actual fun applyPlatformLocale(tag: String?): String {
    val locale = tag?.let(Locale::forLanguageTag) ?: systemLocale
    Locale.setDefault(locale)
    return locale.toLanguageTag()
}
