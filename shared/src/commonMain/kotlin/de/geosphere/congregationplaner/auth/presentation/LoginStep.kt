package de.geosphere.congregationplaner.auth.presentation

import de.geosphere.congregationplaner.organization.presentation.selection.CongregationSelectionUiState

/** What the header and the content of the sign-in show in the current step. */
data class LoginStep(
    val stepLabel: String,
    val title: String,
    val previousSteps: List<String> = emptyList(),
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
            showCredentials -> congregationName(selection, globalLogin) ?: "Anmelden"
            isNewFlow -> "Neue Versammlung"
            else -> "Welche Versammlung?"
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

private fun stepLabel(showCredentials: Boolean, isNewFlow: Boolean): String {
    val totalSteps = if (isNewFlow) NEW_CONGREGATION_STEPS else SELECTION_STEPS
    val step = when {
        showCredentials -> totalSteps
        isNewFlow -> NEW_CONGREGATION_NAME_STEP
        else -> 1
    }
    return "SCHRITT $step / $totalSteps"
}

private fun congregationName(selection: CongregationSelectionUiState, globalLogin: Boolean): String? =
    if (globalLogin) "Globale Verwaltung" else selection.newCongregation?.name ?: selection.selected?.displayName

private fun circuitStep(selection: CongregationSelectionUiState): List<String> =
    (selection.newCongregation?.circuitName ?: selection.selected?.circuitDisplayName)
        ?.let { listOf("Kreis $it") }
        .orEmpty()

private const val SELECTION_STEPS = 2
private const val NEW_CONGREGATION_STEPS = 3
private const val NEW_CONGREGATION_NAME_STEP = 2
