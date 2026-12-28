package de.geosphere.congregationplaner.organization.presentation.selection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_retry
import congregationplaner.shared.generated.resources.select_circuit_value
import congregationplaner.shared.generated.resources.select_create_text
import congregationplaner.shared.generated.resources.select_create_title
import congregationplaner.shared.generated.resources.select_creating
import congregationplaner.shared.generated.resources.select_new_label
import congregationplaner.shared.generated.resources.select_other_name
import congregationplaner.shared.generated.resources.select_relogin_hint
import congregationplaner.shared.generated.resources.select_resend
import congregationplaner.shared.generated.resources.select_verified
import congregationplaner.shared.generated.resources.select_verify_title
import congregationplaner.shared.generated.resources.sign_out
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightTextStyle
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.header.NightScreen
import de.geosphere.congregationplaner.ui.header.PanelTitle
import org.jetbrains.compose.resources.stringResource

/**
 * After sign-in: creates the noted congregation as soon as the e-mail address is confirmed. Until then the screen
 * explains how to confirm the address.
 */
@Composable
@Suppress("LongParameterList")
internal fun NewCongregationScreen(
    draft: NewCongregationDraft,
    emailVerified: Boolean,
    email: String?,
    isCreating: Boolean,
    errorMessage: String?,
    onCreate: () -> Unit,
    onRefresh: () -> Unit,
    onResend: () -> Unit,
    onChangeName: () -> Unit,
    onSignOut: () -> Unit,
) {
    // Runs once per draft and per confirmation; a failure does not restart by itself.
    LaunchedEffect(emailVerified, draft) { if (emailVerified) onCreate() }
    NightScreen(
        stepLabel = stringResource(Res.string.select_new_label),
        current = draft.name,
        previous = listOf(stringResource(Res.string.select_circuit_value, draft.circuitName)),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (emailVerified) {
                PanelTitle(
                    stringResource(Res.string.select_create_title),
                    stringResource(Res.string.select_create_text, draft.name),
                )
                if (isCreating) {
                    Text(
                        stringResource(Res.string.select_creating),
                        style = nightTextStyle(14.sp, color = NightColors.Sky),
                    )
                }
                if (errorMessage != null) {
                    Text(errorMessage, style = nightTextStyle(14.sp, color = NightColors.Coral))
                    PrimaryButton(
                        stringResource(Res.string.catalog_retry),
                        onCreate,
                        Modifier.fillMaxWidth(),
                        enabled = !isCreating,
                    )
                    SecondaryButton(
                        stringResource(Res.string.select_other_name),
                        onChangeName,
                        Modifier.fillMaxWidth(),
                        outlined = false,
                    )
                }
            } else {
                PanelTitle(
                    stringResource(Res.string.select_verify_title),
                    verificationHint(draft.name, email).resolve(),
                )
                PrimaryButton(stringResource(Res.string.select_verified), onRefresh, Modifier.fillMaxWidth())
                SecondaryButton(
                    stringResource(Res.string.select_resend),
                    onResend,
                    Modifier.fillMaxWidth(),
                    outlined = false,
                )
                Text(
                    stringResource(Res.string.select_relogin_hint),
                    style = nightTextStyle(13.sp, color = NightColors.OnBackgroundMuted),
                )
            }
        }
        Spacer(Modifier.weight(1f))
        SecondaryButton(stringResource(Res.string.sign_out), onSignOut, Modifier.fillMaxWidth(), outlined = false)
    }
}

@ThemePreviews
@Composable
private fun NewCongregationScreenPreview() = PreviewThemeWrapper {
    NewCongregationScreen(
        draft = NewCongregationDraft(circuitIds = listOf("c1"), circuitName = "Süd", name = "Musterstadt"),
        emailVerified = false,
        email = "max@example.com",
        isCreating = false,
        errorMessage = null,
        onCreate = {},
        onRefresh = {},
        onResend = {},
        onChangeName = {},
        onSignOut = {},
    )
}
