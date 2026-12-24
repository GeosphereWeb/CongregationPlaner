package de.geosphere.congregationplaner.release.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.geosphere.congregationplaner.release.domain.model.RequiredUpdate
import de.geosphere.congregationplaner.release.domain.usecase.GetCachedRequiredUpdateUseCase
import de.geosphere.congregationplaner.release.domain.usecase.ObserveRequiredUpdateUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** Tells the root of the app whether this version is too old; a remembered block counts from the first frame. */
@Inject
class RequiredUpdateViewModel(
    getCached: GetCachedRequiredUpdateUseCase,
    private val observe: ObserveRequiredUpdateUseCase,
) : ViewModel() {
    private val mutableRequiredUpdate = MutableStateFlow(getCached())
    val requiredUpdate: StateFlow<RequiredUpdate?> = mutableRequiredUpdate.asStateFlow()

    /** Call once Firebase is initialized. */
    fun start() {
        viewModelScope.launch { observe().collect { mutableRequiredUpdate.value = it } }
    }
}
