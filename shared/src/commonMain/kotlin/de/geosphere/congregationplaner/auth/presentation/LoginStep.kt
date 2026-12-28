package de.geosphere.congregationplaner.auth.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.login_global_admin_title
import congregationplaner.shared.generated.resources.login_new_congregation
import congregationplaner.shared.generated.resources.login_sign_in
import congregationplaner.shared.generated.resources.login_step
import congregationplaner.shared.generated.resources.login_which_congregation
import congregationplaner.shared.generated.resources.select_circuit_value
import de.geosphere.congregationplaner.organization.presentation.selection.CongregationSelectionUiState
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.rawText

/** What the header and the content of the sign-in show in the current step. */
data class LoginStep(
    val stepLabel: UiText,
    val title: UiText,
    val previousSteps: List<UiText> = emptyList(),
    /** The congregation is fixed; now come the credentials. */
    val showCredentials: Boolean = false,
    val canSignIn: Boolean = false,
    /** A new congregation inserts the step for the name between circuit and credentials. */
    val isNewCongregationFlow: Boolean = false,
)

/** Derives the step of the sign-in from the congregation selection; [globalLogin] skips the selection. */
fun loginStep(selection: CongregationSelectionUiState, globalLogin: Boolean): LoginStep {
    val isNewFlow = !globalLogin && selection.newCongregation != null
    val showCredentials = showsCredentials(selection, globalLogin)
    return LoginStep(
        stepLabel = stepLabel(showCredentials, isNewFlow),
        title = when {
            showCredentials -> congregationName(selection, globalLogin) ?: UiText(Res.string.login_sign_in)
            isNewFlow -> UiText(Res.string.login_new_congregation)
            else -> UiText(Res.string.login_which_congregation)
        },
        previousSteps = if (!globalLogin && (showCredentials || isNewFlow)) circuitStep(selection) else emptyList(),
        showCredentials = showCredentials,
        canSignIn = globalLogin || selection.activeSelection != null || selection.isNewCongregationReady,
        isNewCongregationFlow = isNewFlow,
    )
}

/** The congregation is fixed (or not needed for global admins); now come the credentials. */
private fun showsCredentials(selection: CongregationSelectionUiState, globalLogin: Boolean): Boolean = globalLogin ||
    selection.isNewCongregationConfirmed ||
    (selection.activeSelection != null && !selection.isPicking)

private fun stepLabel(showCredentials: Boolean, isNewFlow: Boolean): UiText {
    val totalSteps = if (isNewFlow) NEW_CONGREGATION_STEPS else SELECTION_STEPS
    val step = when {
        showCredentials -> totalSteps
        isNewFlow -> NEW_CONGREGATION_NAME_STEP
        else -> 1
    }
    return UiText(Res.string.login_step, listOf(step, totalSteps))
}

private fun congregationName(selection: CongregationSelectionUiState, globalLogin: Boolean): UiText? =
    if (globalLogin) {
        UiText(Res.string.login_global_admin_title)
    } else {
        (selection.newCongregation?.name ?: selection.selected?.displayName)?.let(::rawText)
    }

private fun circuitStep(selection: CongregationSelectionUiState): List<UiText> =
    (selection.newCongregation?.circuitName ?: selection.selected?.circuitDisplayName)
        ?.let { listOf(UiText(Res.string.select_circuit_value, listOf(it))) }
        .orEmpty()

private const val SELECTION_STEPS = 2
private const val NEW_CONGREGATION_STEPS = 3
private const val NEW_CONGREGATION_NAME_STEP = 2
