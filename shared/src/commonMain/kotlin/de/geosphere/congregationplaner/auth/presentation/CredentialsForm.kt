package de.geosphere.congregationplaner.auth.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.auth_error_email_mismatch
import congregationplaner.shared.generated.resources.auth_error_password_mismatch
import congregationplaner.shared.generated.resources.login_continue_congregation
import congregationplaner.shared.generated.resources.login_create_account
import congregationplaner.shared.generated.resources.login_email
import congregationplaner.shared.generated.resources.login_email_placeholder
import congregationplaner.shared.generated.resources.login_email_repeat
import congregationplaner.shared.generated.resources.login_first_name
import congregationplaner.shared.generated.resources.login_google
import congregationplaner.shared.generated.resources.login_last_name
import congregationplaner.shared.generated.resources.login_new_account
import congregationplaner.shared.generated.resources.login_no_account
import congregationplaner.shared.generated.resources.login_or
import congregationplaner.shared.generated.resources.login_password
import congregationplaner.shared.generated.resources.login_password_repeat
import congregationplaner.shared.generated.resources.login_register_congregation
import congregationplaner.shared.generated.resources.login_registered
import congregationplaner.shared.generated.resources.login_sign_in
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPhonePreview
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightTextStyle
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.field.FieldBox
import de.geosphere.congregationplaner.ui.field.PasswordVisibilityButton
import de.geosphere.congregationplaner.ui.header.NightScreen
import de.geosphere.congregationplaner.ui.header.PanelTitle
import org.jetbrains.compose.resources.stringResource

/** Second step of the sign-in: credentials, as soon as the congregation is fixed. */
@Suppress("LongMethod", "MagicNumber")
@Composable
internal fun ColumnScope.CredentialsForm(state: LoginUiState, canSignIn: Boolean, actions: LoginActions) {
    val isLogin = state.isLogin
    Column(modifier = Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        PanelTitle(
            title = if (isLogin) {
                stringResource(
                    Res.string.login_sign_in,
                )
            } else {
                stringResource(Res.string.login_create_account)
            },
            subtitle = if (isLogin) {
                stringResource(Res.string.login_continue_congregation)
            } else {
                stringResource(Res.string.login_register_congregation)
            },
        )
        CredentialFields(state, actions.onFormChange)
        state.errorMessage?.let { Text(it.resolve(), style = nightTextStyle(14.sp, color = NightColors.Coral)) }
        state.infoMessage?.let { Text(it.resolve(), style = nightTextStyle(14.sp, color = NightColors.Sky)) }
        PrimaryButton(
            text = if (isLogin) {
                stringResource(
                    Res.string.login_sign_in,
                )
            } else {
                stringResource(Res.string.login_create_account)
            },
            onClick = actions.onSubmit,
            modifier = Modifier.fillMaxWidth(),
            enabled = canSignIn && state.hasRequiredNames && !state.isBusy,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = NightColors.Border)
            Text(
                stringResource(Res.string.login_or),
                style = nightTextStyle(13.sp, FontWeight.Medium, NightColors.OnBackgroundMuted),
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = NightColors.Border)
        }
        SecondaryButton(
            text = stringResource(Res.string.login_google),
            onClick = actions.onGoogleClick,
            modifier = Modifier.fillMaxWidth(),
            enabled = canSignIn && !state.isBusy,
            height = 56.dp,
        )
    }
    Spacer(Modifier.weight(1f))
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (isLogin) {
                stringResource(
                    Res.string.login_no_account,
                )
            } else {
                stringResource(Res.string.login_registered)
            },
            style = nightTextStyle(14.sp, color = NightColors.OnBackgroundMuted),
        )
        SecondaryButton(
            text = if (isLogin) {
                stringResource(
                    Res.string.login_new_account,
                )
            } else {
                stringResource(Res.string.login_sign_in)
            },
            onClick = actions.onToggleMode,
            outlined = false,
            contentColor = NightColors.OnBackground,
        )
    }
}

/** Input fields of the sign-in; when registering, name and the repetition of e-mail and password are added. */
@Composable
private fun CredentialFields(state: LoginUiState, onFormChange: (LoginForm) -> Unit) {
    val form = state.form
    val isRegister = !state.isLogin
    var passwordVisible by remember { mutableStateOf(false) }
    if (isRegister) NameFields(form, onFormChange)
    val isError = state.errorMessage != null
    val emailKeyboard = KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        keyboardType = KeyboardType.Email,
    )
    val passwordKeyboard = emailKeyboard.copy(keyboardType = KeyboardType.Password)
    val passwordTransformation =
        if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation()
    FieldBox(
        label = stringResource(Res.string.login_email),
        value = form.email,
        onValueChange = { onFormChange(form.copy(email = it)) },
        placeholder = stringResource(Res.string.login_email_placeholder),
        isError = isError,
        keyboardOptions = emailKeyboard,
    )
    if (isRegister) {
        FieldBox(
            label = stringResource(Res.string.login_email_repeat),
            value = form.emailConfirmation,
            onValueChange = { onFormChange(form.copy(emailConfirmation = it)) },
            placeholder = stringResource(Res.string.login_email_placeholder),
            isError = isError,
            keyboardOptions = emailKeyboard,
        )
    }
    FieldBox(
        label = stringResource(Res.string.login_password),
        value = form.password,
        onValueChange = { onFormChange(form.copy(password = it)) },
        isError = isError,
        visualTransformation = passwordTransformation,
        trailing = { PasswordVisibilityButton(passwordVisible, onToggle = { passwordVisible = !passwordVisible }) },
        keyboardOptions = passwordKeyboard,
    )
    PasswordChecklist(state.passwordHints)
    if (isRegister) {
        FieldBox(
            label = stringResource(Res.string.login_password_repeat),
            value = form.passwordConfirmation,
            onValueChange = { onFormChange(form.copy(passwordConfirmation = it)) },
            isError = isError,
            isValid = state.passwordConfirmed,
            visualTransformation = passwordTransformation,
            keyboardOptions = passwordKeyboard,
        )
    }
}

/** First and last name, only when registering. */
@Composable
private fun NameFields(form: LoginForm, onFormChange: (LoginForm) -> Unit) {
    FieldBox(
        label = stringResource(Res.string.login_first_name),
        value = form.firstName,
        onValueChange = { onFormChange(form.copy(firstName = it)) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
    FieldBox(
        label = stringResource(Res.string.login_last_name),
        value = form.lastName,
        onValueChange = { onFormChange(form.copy(lastName = it)) },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
    )
}

@ThemePreviews
@Composable
private fun CredentialsFormPreview() = NightPhonePreview {
    NightScreen(stepLabel = "SCHRITT 2 / 2", current = "Berlin-Mitte") {
        CredentialsForm(
            state = LoginUiState(
                mode = AuthMode.REGISTER,
                form = LoginForm(
                    email = "name@beispiel.de",
                    emailConfirmation = "name@beispiel.de",
                    password = "geheim",
                    passwordConfirmation = "geheimm",
                    firstName = "Max",
                ),
                errorMessage = UiText(Res.string.auth_error_password_mismatch),
            ),
            canSignIn = true,
            actions = LoginActions(),
        )
    }
}

@ThemePreviews
@Composable
private fun CredentialFieldsPreview() = NightPhonePreview {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        CredentialFields(LoginUiState(form = LoginForm(email = "name@beispiel.de")), onFormChange = {})
        CredentialFields(
            LoginUiState(
                mode = AuthMode.REGISTER,
                form = LoginForm(email = "name@beispiel.de", emailConfirmation = "name@beispeil.de"),
                errorMessage = UiText(Res.string.auth_error_email_mismatch),
            ),
            onFormChange = {},
        )
    }
}

@ThemePreviews
@Composable
private fun NameFieldsPreview() = NightPhonePreview {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        NameFields(LoginForm(firstName = "Max", lastName = "Muster"), onFormChange = {})
        NameFields(LoginForm(), onFormChange = {})
    }
}
