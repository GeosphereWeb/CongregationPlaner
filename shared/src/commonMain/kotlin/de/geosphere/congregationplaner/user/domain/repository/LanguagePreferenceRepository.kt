package de.geosphere.congregationplaner.user.domain.repository

import kotlinx.coroutines.flow.StateFlow

/** The language chosen on this device; [SYSTEM] follows the device. [tag] is the BCP 47 language tag. */
enum class AppLanguage(val tag: String?) {
    SYSTEM(null),
    GERMAN("de"),
    ENGLISH("en"),
    DUTCH("nl"),
}

/** Stores the [AppLanguage] on the device; [language] holds the current value from the start. */
interface LanguagePreferenceRepository {
    val language: StateFlow<AppLanguage>

    suspend fun save(language: AppLanguage)
}
