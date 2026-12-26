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
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.google_linked
import congregationplaner.shared.generated.resources.link_google
import congregationplaner.shared.generated.resources.password
import congregationplaner.shared.generated.resources.password_change
import congregationplaner.shared.generated.resources.password_current
import congregationplaner.shared.generated.resources.password_new
import congregationplaner.shared.generated.resources.password_new_repeat
import congregationplaner.shared.generated.resources.password_repeat
import congregationplaner.shared.generated.resources.password_set
import congregationplaner.shared.generated.resources.raw_text
import congregationplaner.shared.generated.resources.sign_in_methods_intro
import de.geosphere.congregationplaner.auth.di.AuthGraph
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.GOOGLE
import de.geosphere.congregationplaner.auth.domain.model.SignInMethod.PASSWORD
import de.geosphere.congregationplaner.auth.domain.model.SignInOptions
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.field.FieldBox
import de.geosphere.congregationplaner.ui.field.PasswordVisibilityButton
import dev.zacsweers.metro.createGraph
import org.jetbrains.compose.resources.stringResource

/** "Sign-in" under "Settings": show linked sign-in methods, link Google or set a password. */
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

/** Callbacks of the "sign-in" tab. */
internal data class SignInMethodsActions(
    val onLinkGoogle: () -> Unit = {},
    val onPasswordChange: (String) -> Unit = {},
    val onConfirmationChange: (String) -> Unit = {},
    val onSetPassword: () -> Unit = {},
    val onCurrentPasswordChange: (String) -> Unit = {},
    val onChangePassword: () -> Unit = {},
)

@Composable
internal fun SignInMethodsContent(
    state: SignInMethodsUiState,
    actions: SignInMethodsActions,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            stringResource(Res.string.sign_in_methods_intro),
            style = MaterialTheme.typography.bodyMedium,
            color = NightColors.OnBackgroundMuted,
        )
        state.rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(row.label), style = MaterialTheme.typography.bodyLarge)
                Text(
                    stringResource(row.status),
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (row.linked) NightColors.Lavender else NightColors.OnBackgroundMuted,
                )
            }
            when (row.method) {
                GOOGLE -> if (state.canLinkGoogle) {
                    SecondaryButton(
                        text = stringResource(Res.string.link_google),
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
                message.resolve(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isError) MaterialTheme.colorScheme.error else NightColors.OnBackgroundMuted,
            )
        }
    }
}

@Composable
private fun PasswordFields(state: SignInMethodsUiState, actions: SignInMethodsActions) {
    SecretField(
        label = stringResource(Res.string.password),
        value = state.password,
        onValueChange = actions.onPasswordChange,
    )
    PasswordChecklist(state.passwordHints)
    SecretField(
        label = stringResource(Res.string.password_repeat),
        value = state.passwordConfirmation,
        onValueChange = actions.onConfirmationChange,
        isValid = state.passwordConfirmed,
    )
    PrimaryButton(
        text = stringResource(Res.string.password_set),
        onClick = actions.onSetPassword,
        enabled = !state.isBusy,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Change password: current password, new password with checklist and repetition. */
@Composable
private fun ChangePasswordFields(state: SignInMethodsUiState, actions: SignInMethodsActions) {
    Text(stringResource(Res.string.password_change), style = MaterialTheme.typography.titleSmall)
    SecretField(
        label = stringResource(Res.string.password_current),
        value = state.currentPassword,
        onValueChange = actions.onCurrentPasswordChange,
    )
    SecretField(
        label = stringResource(Res.string.password_new),
        value = state.password,
        onValueChange = actions.onPasswordChange,
    )
    PasswordChecklist(state.passwordHints)
    SecretField(
        label = stringResource(Res.string.password_new_repeat),
        value = state.passwordConfirmation,
        onValueChange = actions.onConfirmationChange,
        isValid = state.passwordConfirmed,
    )
    PrimaryButton(
        text = stringResource(Res.string.password_change),
        onClick = actions.onChangePassword,
        enabled = !state.isBusy,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** Password field with its own button to show it; [isValid] frames it green (e.g. matching repetition). */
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
        // Password only, Google can be linked
        SignInMethodsContent(SignInMethodsUiState(SignInOptions(setOf(PASSWORD), true)), SignInMethodsActions())
        // Google only: set password, checklist partly fulfilled
        SignInMethodsContent(
            SignInMethodsUiState(SignInOptions(setOf(GOOGLE), true), password = "sonntag"),
            SignInMethodsActions(),
        )
        // Change password with error
        SignInMethodsContent(
            SignInMethodsUiState(
                SignInOptions(setOf(PASSWORD), false),
                currentPassword = "alt",
                password = "Sonntag!2026",
                passwordConfirmation = "Sonntag!2026",
                message = UiText(Res.string.raw_text, listOf("Das bisherige Passwort stimmt nicht.")),
                isError = true,
            ),
            SignInMethodsActions(),
        )
        // Both linked
        SignInMethodsContent(
            SignInMethodsUiState(
                SignInOptions(setOf(PASSWORD, GOOGLE), true),
                message = UiText(Res.string.google_linked),
            ),
            SignInMethodsActions(),
        )
        // Error
        SignInMethodsContent(
            SignInMethodsUiState(
                SignInOptions(setOf(PASSWORD), true),
                message = UiText(Res.string.raw_text, listOf("Dieses Google-Konto gehört zu einem anderen Konto.")),
                isError = true,
            ),
            SignInMethodsActions(),
        )
        // Desktop: Google not available
        SignInMethodsContent(SignInMethodsUiState(SignInOptions(setOf(PASSWORD), false)), SignInMethodsActions())
    }
}
