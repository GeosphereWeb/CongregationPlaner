package de.geosphere.congregationplaner.user.presentation.language

import androidx.compose.runtime.Composable
import platform.Foundation.NSLocale
import platform.Foundation.NSUserDefaults
import platform.Foundation.preferredLanguages

private const val LANGUAGES_KEY = "AppleLanguages"

@Composable
internal actual fun applyPlatformLocale(tag: String?): String {
    val defaults = NSUserDefaults.standardUserDefaults
    if (tag == null) {
        defaults.removeObjectForKey(LANGUAGES_KEY)
    } else {
        defaults.setObject(listOf(tag), LANGUAGES_KEY)
    }
    return NSLocale.preferredLanguages.first() as String
}
