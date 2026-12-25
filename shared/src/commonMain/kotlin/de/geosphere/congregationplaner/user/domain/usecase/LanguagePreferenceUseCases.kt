package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import de.geosphere.congregationplaner.user.domain.repository.LanguagePreferenceRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.StateFlow

@Inject
class ObserveLanguagePreferenceUseCase(private val repository: LanguagePreferenceRepository) {
    operator fun invoke(): StateFlow<AppLanguage> = repository.language
}

@Inject
class SaveLanguagePreferenceUseCase(private val repository: LanguagePreferenceRepository) {
    suspend operator fun invoke(language: AppLanguage) = repository.save(language)
}
