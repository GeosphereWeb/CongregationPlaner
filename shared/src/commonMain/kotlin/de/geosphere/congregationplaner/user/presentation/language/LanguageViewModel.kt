package de.geosphere.congregationplaner.user.presentation.language

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import de.geosphere.congregationplaner.user.domain.usecase.ObserveLanguagePreferenceUseCase
import de.geosphere.congregationplaner.user.domain.usecase.SaveLanguagePreferenceUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** The language of the app: read by the app root, changed in the settings ("Allgemein" → "Sprache"). */
@Inject
class LanguageViewModel(observe: ObserveLanguagePreferenceUseCase, private val save: SaveLanguagePreferenceUseCase) :
    ViewModel() {
    val language: StateFlow<AppLanguage> = observe()

    fun select(language: AppLanguage) {
        viewModelScope.launch { save(language) }
    }
}
