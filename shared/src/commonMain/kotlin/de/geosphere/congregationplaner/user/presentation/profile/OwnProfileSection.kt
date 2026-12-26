package de.geosphere.congregationplaner.user.presentation.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.first_name
import congregationplaner.shared.generated.resources.last_name
import congregationplaner.shared.generated.resources.save
import congregationplaner.shared.generated.resources.saved
import congregationplaner.shared.generated.resources.saving
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.overlay.rememberUnsavedForm
import de.geosphere.congregationplaner.user.di.OwnProfileGraph
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.EmergencyContact
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.presentation.contact.ContactFields
import de.geosphere.congregationplaner.user.presentation.contact.EmergencyContactFields
import de.geosphere.congregationplaner.user.presentation.contact.ProfileField
import dev.zacsweers.metro.createGraph
import org.jetbrains.compose.resources.stringResource

/** Which part of the own profile a tab of the settings shows. */
internal enum class OwnProfilePart { CONTACT, EMERGENCY_CONTACTS }

/**
 * The ViewModel of the own profile, once for both tabs so that unsaved inputs survive switching.
 */
@Composable
internal fun rememberOwnProfileViewModel(user: AppUser): OwnProfileViewModel {
    val viewModel = rememberScopedViewModel { createGraph<OwnProfileGraph>().ownProfileViewModel }
    LaunchedEffect(viewModel, user) { viewModel.onUserChanged(user) }
    return viewModel
}

/**
 * "My profile" or "emergency contacts" under "settings": maintain names, phone, e-mail and address or the emergency
 * contacts yourself; both parts save the same profile. Global admins maintain no address.
 */
@Composable
internal fun OwnProfileSection(
    user: AppUser,
    part: OwnProfilePart,
    viewModel: OwnProfileViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsState()
    rememberUnsavedForm(state.isDirty)
    OwnProfileForm(
        state = state,
        actions = OwnProfileActions(onFormChange = viewModel::onFormChange, onSave = viewModel::save),
        part = part,
        showAddress = !user.isGlobalAdmin,
        modifier = modifier,
    )
}

/** Callbacks of the own profile. */
internal data class OwnProfileActions(val onFormChange: (MemberProfile) -> Unit = {}, val onSave: () -> Unit = {})

@Composable
internal fun OwnProfileForm(
    state: OwnProfileUiState,
    actions: OwnProfileActions,
    part: OwnProfilePart,
    showAddress: Boolean,
    modifier: Modifier = Modifier,
) {
    val form = state.form
    val enabled = !state.isSaving
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (part) {
            OwnProfilePart.CONTACT -> {
                ProfileField(form.firstName, stringResource(Res.string.first_name), enabled, {
                    actions.onFormChange(form.copy(firstName = it))
                })
                ProfileField(form.lastName, stringResource(Res.string.last_name), enabled, {
                    actions.onFormChange(form.copy(lastName = it))
                })
                ContactFields(form, enabled, actions.onFormChange, showAddress, showEmergencyContacts = false)
            }
            OwnProfilePart.EMERGENCY_CONTACTS -> EmergencyContactFields(form, enabled, actions.onFormChange)
        }

        state.message?.let { message ->
            Text(
                message.resolve(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isError) MaterialTheme.colorScheme.error else NightColors.OnBackgroundMuted,
            )
        }
        PrimaryButton(
            text = stringResource(if (state.isSaving) Res.string.saving else Res.string.save),
            onClick = actions.onSave,
            enabled = state.canSave,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@ThemePreviews
@Composable
private fun OwnProfileFormPreview() = PreviewThemeWrapper {
    val saved = MemberProfile(lastName = "Muster", firstName = "Max", mobilePhone = "0170 1234567")
    Column {
        OwnProfileForm(
            state = OwnProfileUiState(form = saved.copy(city = "Berlin"), saved = saved),
            actions = OwnProfileActions(),
            part = OwnProfilePart.CONTACT,
            showAddress = true,
        )
        OwnProfileForm(
            state = OwnProfileUiState(form = saved, saved = saved, message = UiText(Res.string.saved)),
            actions = OwnProfileActions(),
            part = OwnProfilePart.CONTACT,
            showAddress = false,
        )
        OwnProfileForm(
            state = OwnProfileUiState(
                form = saved.copy(
                    emergencyContacts = listOf(EmergencyContact("Erika Muster", "", listOf("030 123456"))),
                ),
                saved = saved,
            ),
            actions = OwnProfileActions(),
            part = OwnProfilePart.EMERGENCY_CONTACTS,
            showAddress = true,
        )
    }
}
