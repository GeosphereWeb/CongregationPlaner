package de.geosphere.congregationplaner.user.presentation.language

import android.content.res.Resources
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import java.util.Locale

@Composable
internal actual fun applyPlatformLocale(tag: String?): String {
    // Android resets the default locale on configuration changes; reading the configuration reapplies it.
    LocalConfiguration.current
    val locale = tag?.let(Locale::forLanguageTag) ?: Resources.getSystem().configuration.locales[0]
    Locale.setDefault(locale)
    return locale.toLanguageTag()
}
