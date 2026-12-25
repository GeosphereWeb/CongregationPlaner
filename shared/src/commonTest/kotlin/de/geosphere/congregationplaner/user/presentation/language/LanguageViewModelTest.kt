package de.geosphere.congregationplaner.user.presentation.language

import de.geosphere.congregationplaner.organization.data.InMemoryKeyValueStorage
import de.geosphere.congregationplaner.user.data.KeyValueLanguagePreferenceRepository
import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import de.geosphere.congregationplaner.user.domain.usecase.ObserveLanguagePreferenceUseCase
import de.geosphere.congregationplaner.user.domain.usecase.SaveLanguagePreferenceUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class LanguageViewModelTest {
    private val repository = KeyValueLanguagePreferenceRepository(InMemoryKeyValueStorage())
    private val viewModel by lazy {
        LanguageViewModel(ObserveLanguagePreferenceUseCase(repository), SaveLanguagePreferenceUseCase(repository))
    }

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `selected language is applied and saved`() {
        viewModel.select(AppLanguage.ENGLISH)

        assertEquals(AppLanguage.ENGLISH, viewModel.language.value)
        assertEquals(AppLanguage.ENGLISH, repository.language.value)
    }
}
