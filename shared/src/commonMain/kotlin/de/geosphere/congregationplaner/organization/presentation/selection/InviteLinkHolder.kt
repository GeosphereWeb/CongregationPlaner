package de.geosphere.congregationplaner.organization.presentation.selection

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.select_clipboard_empty
import congregationplaner.shared.generated.resources.select_link_invalid
import congregationplaner.shared.generated.resources.select_link_unknown
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.organization.domain.usecase.LoadOrganizationUnitsUseCase
import de.geosphere.congregationplaner.presentation.state.UiStateStore
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.knownText
import de.geosphere.congregationplaner.presentation.text.rawText

/**
 * Selects the congregation via an invitation link. [launchLoad] replaces a running load so that the selection in the
 * tree and the link do not overtake each other.
 */
class InviteLinkHolder(
    private val store: UiStateStore<CongregationSelectionUiState>,
    private val loadUnits: LoadOrganizationUnitsUseCase,
    private val launchLoad: (suspend () -> Unit) -> Unit,
    private val onResolved: (SelectedCongregation) -> Unit,
) {
    fun change(input: String) = store.update { it.copy(inviteLinkInput = input, errorMessage = null) }

    /** Takes an invitation link from the clipboard; without text there is an error message. */
    fun paste(clipboardText: String?) {
        if (clipboardText.isNullOrBlank()) {
            store.update { it.copy(errorMessage = EMPTY_CLIPBOARD_MESSAGE) }
        } else {
            change(clipboardText)
            applyLink(clipboardText)
        }
    }

    /**
     * An invitation link from outside (deeplink, start argument). If a congregation is already selected or a new one
     * noted, it only lands in the input field and is applied with "Link übernehmen", so that a foreign link does not
     * replace the selection without asking (CP-246).
     */
    fun offer(link: String) {
        val state = store.value
        if (state.selected != null || state.newCongregation != null) {
            change(link)
        } else {
            applyLink(link)
        }
    }

    /** Takes over the congregation from an invitation link after checking that it exists. */
    fun applyLink(link: String = store.value.inviteLinkInput) {
        val ref = CongregationRef.parse(link)
        if (ref == null) {
            store.update { it.copy(errorMessage = INVALID_LINK_MESSAGE) }
            return
        }
        store.update { it.copy(isResolvingLink = true, errorMessage = null) }
        launchLoad {
            loadUnits(OrgLevel.CONGREGATION, ref.ids.dropLast(1))
                .onSuccess { congregations ->
                    val congregation = congregations.firstOrNull { it.id == ref.congregationId }
                    if (congregation == null) {
                        store.update { it.copy(isResolvingLink = false, errorMessage = UNKNOWN_LINK_MESSAGE) }
                    } else {
                        val circuitName = loadUnits(OrgLevel.CIRCUIT, ref.ids.dropLast(2)).getOrNull()
                            ?.firstOrNull { it.id == ref.circuitId }?.name.orEmpty()
                        onResolved(SelectedCongregation(ref, congregation.name, circuitName))
                    }
                }.onFailure { exception ->
                    store.update {
                        it.copy(
                            isResolvingLink = false,
                            errorMessage =
                            exception.knownText() ?: exception.message?.let(::rawText) ?: UNKNOWN_LINK_MESSAGE,
                        )
                    }
                }
        }
    }

    private companion object {
        val INVALID_LINK_MESSAGE = UiText(Res.string.select_link_invalid)
        val EMPTY_CLIPBOARD_MESSAGE = UiText(Res.string.select_clipboard_empty)
        val UNKNOWN_LINK_MESSAGE = UiText(Res.string.select_link_unknown)
    }
}
