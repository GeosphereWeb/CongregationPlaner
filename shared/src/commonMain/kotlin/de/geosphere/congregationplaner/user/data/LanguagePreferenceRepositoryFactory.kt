package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.organization.data.KeyValueStorage
import de.geosphere.congregationplaner.organization.data.createKeyValueStorage
import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import de.geosphere.congregationplaner.user.domain.repository.LanguagePreferenceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// One instance for the whole app: the app root and the settings page come from different graphs.
private val sharedLanguagePreferenceRepository by lazy {
    KeyValueLanguagePreferenceRepository(createKeyValueStorage())
}

fun createLanguagePreferenceRepository(): LanguagePreferenceRepository = sharedLanguagePreferenceRepository

internal class KeyValueLanguagePreferenceRepository(private val storage: KeyValueStorage) :
    LanguagePreferenceRepository {
    private val state = MutableStateFlow(
        AppLanguage.entries.find { it.name == storage.getString(KEY_LANGUAGE) } ?: AppLanguage.SYSTEM,
    )
    override val language: StateFlow<AppLanguage> = state.asStateFlow()

    override suspend fun save(language: AppLanguage) {
        storage.putString(KEY_LANGUAGE, language.name)
        state.value = language
    }

    private companion object {
        const val KEY_LANGUAGE = "app_language"
    }
}
