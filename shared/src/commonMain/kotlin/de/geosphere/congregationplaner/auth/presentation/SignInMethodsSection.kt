package de.geosphere.congregationplaner.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.auth.di.AuthGraph
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.GOOGLE
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.PASSWORD
import de.geosphere.congregationplaner.auth.domain.model.SignInOptions
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.field.FieldBox
import de.geosphere.congregationplaner.ui.field.PasswordVisibilityButton
import dev.zacsweers.metro.createGraph

/** „Anmeldung“ unter „Einstellungen“: verknüpfte Anmeldewege zeigen, Google verknüpfen oder ein Passwort festlegen. */
@Composable
internal fun SignInMethodsSection(modifier: Modifier = Modifier) {
    val viewModel = rememberScopedViewModel { createGraph<AuthGraph>().signInMethodsViewModel }
    LaunchedEffect(viewModel) { viewModel.load() }
    val state by viewModel.uiState.collectAsState()
    SignInMethodsContent(
        state = state,
        actions = SignInMethodsActions(
            onLinkGoogle = viewModel::linkGoogle,
            onPasswordChange = viewModel::onPasswordChange,
            onConfirmationChange = viewModel::onConfirmationChange,
            onSetPassword = viewModel::setPassword,
            onCurrentPasswordChange = viewModel::onCurrentPasswordChange,
            onChangePassword = viewModel::changePassword,
        ),
        modifier = modifier,
    )
}

/** Callbacks des Reiters „Anmeldung“. */
internal data class SignInMethodsActions(
    val onLinkGoogle: () -> Unit = {},
    val onPasswordChange: (String) -> Unit = {},
    val onConfirmationChange: (String) -> Unit = {},
    val onSetPassword: () -> Unit = {},
    val onCurrentPasswordChange: (String) -> Unit = {},
    val onChangePassword: () -> Unit = {},
)

@Composable
private fun SignInMethodsContent(
    state: SignInMethodsUiState,
    actions: SignInMethodsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Verknüpfte Anmeldewege führen alle zu diesem Konto.",
            style = MaterialTheme.typography.bodyMedium,
            color = NightColors.OnBackgroundMuted,
        )
        state.rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(row.label, style = MaterialTheme.typography.bodyLarge)
                Text(
                    row.status,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (row.linked) NightColors.Lavender else NightColors.OnBackgroundMuted,
                )
            }
            when (row.method) {
                GOOGLE -> if (state.canLinkGoogle) {
                    SecondaryButton(
                        text = "Google verknüpfen",
                        onClick = actions.onLinkGoogle,
                        enabled = !state.isBusy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                PASSWORD -> {
                    if (state.canSetPassword) PasswordFields(state, actions)
                    if (state.canChangePassword) ChangePasswordFields(state, actions)
                }
            }
        }
        state.message?.let { message ->
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isError) MaterialTheme.colorScheme.error else NightColors.OnBackgroundMuted,
            )
        }
    }
}

@Composable
private fun PasswordFields(state: SignInMethodsUiState, actions: SignInMethodsActions) {
    SecretField(
        label = "Passwort",
        value = state.password,
        onValueChange = actions.onPasswordChange,
    )
    PasswordChecklist(state.passwordHints)
    SecretField(
        label = "Passwort wiederholen",
        value = state.passwordConfirmation,
        onValueChange = actions.onConfirmationChange,
        isValid = state.passwordConfirmed,
    )
    PrimaryButton(
        text = "Passwort festlegen",
        onClick = actions.onSetPassword,
        enabled = !state.isBusy,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Passwort ändern: bisheriges Passwort, neues Passwort mit Checkliste und Wiederholung. */
@Composable
private fun ChangePasswordFields(state: SignInMethodsUiState, actions: SignInMethodsActions) {
    Text("Passwort ändern", style = MaterialTheme.typography.titleSmall)
    SecretField(
        label = "Bisheriges Passwort",
        value = state.currentPassword,
        onValueChange = actions.onCurrentPasswordChange,
    )
    SecretField(
        label = "Neues Passwort",
        value = state.password,
        onValueChange = actions.onPasswordChange,
    )
    PasswordChecklist(state.passwordHints)
    SecretField(
        label = "Neues Passwort wiederholen",
        value = state.passwordConfirmation,
        onValueChange = actions.onConfirmationChange,
        isValid = state.passwordConfirmed,
    )
    PrimaryButton(
        text = "Passwort ändern",
        onClick = actions.onChangePassword,
        enabled = !state.isBusy,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Passwortfeld mit eigenem Knopf zum Anzeigen; [isValid] rahmt es grün (z. B. passende Wiederholung). */
@Composable
private fun SecretField(label: String, value: String, onValueChange: (String) -> Unit, isValid: Boolean = false) {
    var visible by remember { mutableStateOf(false) }
    FieldBox(
        label = label,
        value = value,
        onValueChange = onValueChange,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
        isValid = isValid,
        trailing = { PasswordVisibilityButton(visible, onToggle = { visible = !visible }) },
    )
}

@ThemePreviews
@Composable
private fun SignInMethodsContentPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(32.dp)) {
        // Nur Passwort, Google verknüpfbar
        SignInMethodsContent(SignInMethodsUiState(SignInOptions(setOf(PASSWORD), true)), SignInMethodsActions())
        // Nur Google: Passwort festlegen, Checkliste teilweise erfüllt
        SignInMethodsContent(
            SignInMethodsUiState(SignInOptions(setOf(GOOGLE), true), password = "sonntag"),
            SignInMethodsActions(),
        )
        // Passwort ändern mit Fehler
        SignInMethodsContent(
            SignInMethodsUiState(
                SignInOptions(setOf(PASSWORD), false),
                currentPassword = "alt",
                password = "Sonntag!2026",
                passwordConfirmation = "Sonntag!2026",
                message = "Das bisherige Passwort stimmt nicht.",
                isError = true,
            ),
            SignInMethodsActions(),
        )
        // Beide verknüpft
        SignInMethodsContent(
            SignInMethodsUiState(SignInOptions(setOf(PASSWORD, GOOGLE), true), message = "Google ist jetzt verknüpft."),
            SignInMethodsActions(),
        )
        // Fehler
        SignInMethodsContent(
            SignInMethodsUiState(
                SignInOptions(setOf(PASSWORD), true),
                message = "Dieses Google-Konto gehört schon zu einem anderen Konto der App.",
                isError = true,
            ),
            SignInMethodsActions(),
        )
        // Desktop: Google nicht verfügbar
        SignInMethodsContent(SignInMethodsUiState(SignInOptions(setOf(PASSWORD), false)), SignInMethodsActions())
    }
}
