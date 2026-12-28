package de.geosphere.congregationplaner.organization.presentation.country

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.countries_load_failed
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.CountryOption
import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.organization.domain.model.preferredFor
import de.geosphere.congregationplaner.organization.domain.usecase.ListCountriesUseCase
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** The countries to choose from and the selected one; [errorMessage] if they could not be loaded. */
data class CountryChoiceState(
    val countries: List<CountryOption> = emptyList(),
    val selected: CountryRef? = null,
    val isLoading: Boolean = false,
    val errorMessage: UiText? = null,
) {
    val selectedOption: CountryOption? get() = countries.firstOrNull { it.ref == selected }
}

/**
 * Loads the countries once and holds the selection, e.g. when the global admin maintains the talk list (ADR-0025,
 * ADR-0034). [onSelected] learns of every newly selected country.
 */
class CountryChoiceHolder(
    private val scope: CoroutineScope,
    private val listCountries: ListCountriesUseCase,
    private val read: () -> CountryChoiceState,
    private val write: (CountryChoiceState) -> Unit,
    private val onSelected: (CountryRef?) -> Unit = {},
) {
    private var loadJob: Job? = null
    private var congregation: CongregationRef? = null

    /** Loads the countries if not done yet; the country of [ownCongregation] is preselected. */
    fun load(ownCongregation: CongregationRef?) {
        congregation = ownCongregation
        val state = read()
        if (loadJob?.isActive == true || state.countries.isNotEmpty()) return
        write(state.copy(isLoading = true, errorMessage = null))
        loadJob = scope.launch {
            listCountries()
                .onSuccess { countries ->
                    val selected = countries.preferredFor(congregation)
                    write(CountryChoiceState(countries, selected))
                    onSelected(selected)
                }.onFailure { exception ->
                    val message = exception.messageOr(Res.string.countries_load_failed)
                    write(read().copy(isLoading = false, errorMessage = message))
                }
        }
    }

    /** Reloads after an error. */
    fun retry() = load(congregation)

    fun select(country: CountryRef) {
        val state = read()
        if (state.selected == country || state.countries.none { it.ref == country }) return
        write(state.copy(selected = country))
        onSelected(country)
    }
}
