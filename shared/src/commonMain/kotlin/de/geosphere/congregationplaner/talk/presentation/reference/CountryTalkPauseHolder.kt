package de.geosphere.congregationplaner.talk.presentation.reference

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_pause_failed
import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.usecase.SetCountryTalkPauseUseCase
import de.geosphere.congregationplaner.talk.presentation.common.TalkPauseEditor
import de.geosphere.congregationplaner.user.domain.model.AppUser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate

/**
 * Switch and "pause" page of the country list (ADR-0025): the switch saves immediately, the page optionally sets the
 * period. As for the talk planner, switching off opens the page with a permanent pause.
 */
class CountryTalkPauseHolder(
    private val state: MutableStateFlow<TalkCatalogUiState>,
    private val scope: CoroutineScope,
    private val setPause: SetCountryTalkPauseUseCase,
    private val user: () -> AppUser?,
    private val country: () -> CountryRef?,
) {
    /** Off: a pause without date and the page for it; on: the pause is removed. On an error everything stays. */
    fun onSwitch(number: Int, on: Boolean) {
        save(number, if (on) null else TalkPause()) {
            it.copy(pauseEditor = if (on) null else TalkPauseEditor(number, from = null, to = null))
        }
    }

    /** Opens the page of a paused talk with its period. */
    fun open(number: Int) {
        val pause = state.value.talks.firstOrNull { it.number == number }?.pause ?: return
        state.update { it.copy(pauseEditor = TalkPauseEditor(number, pause.from, pause.to)) }
    }

    fun onFromChange(date: LocalDate?) {
        state.update { it.copy(pauseEditor = it.pauseEditor?.copy(from = date)) }
    }

    fun onToChange(date: LocalDate?) {
        state.update { it.copy(pauseEditor = it.pauseEditor?.copy(to = date)) }
    }

    fun save() {
        val editor = state.value.pauseEditor?.takeIf { it.isValid } ?: return
        save(editor.number, TalkPause(editor.from, editor.to)) { it.copy(pauseEditor = null) }
    }

    /** Closes the page; the pause saved so far stays. */
    fun close() {
        state.update { it.copy(pauseEditor = null) }
    }

    /** Saves the [pause] and shows it immediately (the snapshot may lag); [onSaved] only after success. */
    private fun save(number: Int, pause: TalkPause?, onSaved: (TalkCatalogUiState) -> TalkCatalogUiState) {
        val user = user() ?: return
        val country = country() ?: return
        scope.launch {
            setPause(user, country, number, pause)
                .onSuccess { state.update { onSaved(it.withPause(number, pause)) } }
                .onFailure { exception ->
                    val message = exception.catalogMessage(Res.string.catalog_pause_failed)
                    state.update { it.copy(errorMessage = message) }
                }
        }
    }
}

/** The list and the open editor with the new pause of the talk [number]; the versions stay. */
private fun TalkCatalogUiState.withPause(number: Int, pause: TalkPause?) = copy(
    talks = talks.map { if (it.number == number) it.copy(pause = pause) else it },
    editor = editor?.let { e ->
        e.original?.takeIf { it.number == number }?.let { e.copy(original = it.copy(pause = pause)) } ?: e
    },
)
