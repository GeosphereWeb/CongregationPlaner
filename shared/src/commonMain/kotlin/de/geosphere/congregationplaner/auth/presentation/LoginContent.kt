package de.geosphere.congregationplaner.auth.presentation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.auth_error_sign_in
import congregationplaner.shared.generated.resources.login_as_global_admin
import congregationplaner.shared.generated.resources.login_follows
import congregationplaner.shared.generated.resources.login_select_before
import congregationplaner.shared.generated.resources.select_title
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.organization.presentation.selection.CongregationSelectionUiState
import de.geosphere.congregationplaner.organization.presentation.selection.CongregationSelector
import de.geosphere.congregationplaner.organization.presentation.selection.OrgLevelSelection
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPhonePreview
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightTextStyle
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.header.NightScreen
import de.geosphere.congregationplaner.ui.header.PanelTitle
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Two-step sign-in in the night blue design: first the congregation (via [congregationSelector]), then the
 * credentials. [step] determines which step currently applies.
 */
@Composable
fun LoginContent(
    state: LoginUiState,
    step: LoginStep,
    firebaseStatus: StringResource?,
    actions: LoginActions,
    congregationSelector: @Composable () -> Unit = {},
) {
    NightScreen(
        stepLabel = step.stepLabel.resolve(),
        current = step.title.resolve(),
        previous = step.previousSteps.map { it.resolve() },
    ) {
        if (step.showCredentials) {
            congregationSelector()
            CredentialsForm(state, step.canSignIn, actions)
        } else {
            if (!step.isNewCongregationFlow) {
                PanelTitle(stringResource(Res.string.select_title), stringResource(Res.string.login_select_before))
                Spacer(Modifier.height(14.dp))
            }
            congregationSelector()
            Spacer(Modifier.weight(1f))
            if (!step.isNewCongregationFlow) {
                SecondaryButton(
                    text = stringResource(Res.string.login_as_global_admin),
                    onClick = actions.onGlobalAdminLogin,
                    modifier = Modifier.fillMaxWidth(),
                    outlined = false,
                )
                Text(
                    text = stringResource(Res.string.login_follows),
                    modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
                    textAlign = TextAlign.Center,
                    style = nightTextStyle(13.sp, color = NightColors.OnBackgroundMuted),
                )
            }
        }
        if (firebaseStatus != null) {
            Text(
                text = stringResource(firebaseStatus),
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                textAlign = TextAlign.Center,
                style = nightTextStyle(11.sp, color = NightColors.OnBackgroundMuted, monospace = true),
            )
        }
    }
}

private val previewRef = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin-mitte")

private val pickingState = CongregationSelectionUiState(
    levels = listOf(
        OrgLevelSelection(OrgLevel.REGION, listOf(OrgUnit("EMEA")), selectedId = "EMEA"),
        OrgLevelSelection(OrgLevel.SUBREGION, listOf(OrgUnit("europe", "Europa")), selectedId = "europe"),
        OrgLevelSelection(OrgLevel.BRANCH, isLoading = true),
    ),
)

private val selectedState = CongregationSelectionUiState(
    selected = SelectedCongregation(previewRef, "Berlin-Mitte", "609a"),
)

@Composable
private fun LoginPreviewContent(selection: CongregationSelectionUiState, state: LoginUiState = LoginUiState()) =
    NightPhonePreview {
        LoginContent(
            state = state.copy(form = LoginForm(email = "name@beispiel.de", password = "geheimeswort")),
            step = loginStep(selection, globalLogin = false),
            firebaseStatus = null,
            actions = LoginActions(),
            congregationSelector = {
                CongregationSelector(
                    state = selection,
                    onStartPicking = {},
                    onCancelPicking = {},
                    onSelectUnit = { _, _ -> },
                    onInviteLinkChange = {},
                    onApplyInviteLink = {},
                    onPasteInviteLink = {},
                    onRetry = {},
                )
            },
        )
    }

@Preview(name = "Congregation Planer Login")
@Composable
fun AppPreview() = LoginPreviewContent(selectedState)

/** Step 1: selection is in progress. */
@ThemePreviews
@Composable
private fun LoginSelectionPreview() = LoginPreviewContent(pickingState)

/** Step 2: congregation selected, sign-in. */
@ThemePreviews
@Composable
private fun LoginCongregationSelectedPreview() = LoginPreviewContent(selectedState)

@ThemePreviews
@Composable
private fun LoginRegisterPreview() = LoginPreviewContent(selectedState, LoginUiState(mode = AuthMode.REGISTER))

@ThemePreviews
@Composable
private fun LoginErrorPreview() =
    LoginPreviewContent(selectedState, LoginUiState(errorMessage = UiText(Res.string.auth_error_sign_in)))
