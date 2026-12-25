package de.geosphere.congregationplaner.user.di

import de.geosphere.congregationplaner.user.data.createLanguagePreferenceRepository
import de.geosphere.congregationplaner.user.domain.repository.LanguagePreferenceRepository
import de.geosphere.congregationplaner.user.presentation.language.LanguageViewModel
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph
interface LanguageGraph {
    val languageViewModel: LanguageViewModel

    @Provides
    fun provideLanguagePreferenceRepository(): LanguagePreferenceRepository = createLanguagePreferenceRepository()
}
