package de.geosphere.congregationplaner.presentation.state

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * The state of a screen that ViewModel and state holders change together (ADR-0025). [derive] recomputes dependent
 * values after every change, e.g. the rights from user and list.
 */
class UiStateStore<S>(initial: S, private val derive: (S) -> S = { it }) {
    private val mutableState = MutableStateFlow(derive(initial))
    val state: StateFlow<S> = mutableState.asStateFlow()
    val value: S get() = mutableState.value

    fun update(transform: (S) -> S) = mutableState.update { derive(transform(it)) }
}
