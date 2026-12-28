package de.geosphere.congregationplaner.user.presentation.access

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.access_account_created
import congregationplaner.shared.generated.resources.access_almost
import congregationplaner.shared.generated.resources.access_approval
import congregationplaner.shared.generated.resources.access_approval_hint
import congregationplaner.shared.generated.resources.access_approval_pending
import congregationplaner.shared.generated.resources.access_check_failed
import congregationplaner.shared.generated.resources.access_check_status
import congregationplaner.shared.generated.resources.access_error
import congregationplaner.shared.generated.resources.access_global_admin
import congregationplaner.shared.generated.resources.access_no_access
import congregationplaner.shared.generated.resources.access_not_checked
import congregationplaner.shared.generated.resources.access_not_global_admin
import congregationplaner.shared.generated.resources.access_not_registered
import congregationplaner.shared.generated.resources.access_other_congregation
import congregationplaner.shared.generated.resources.access_profile_missing
import congregationplaner.shared.generated.resources.access_registered_hint
import congregationplaner.shared.generated.resources.access_status_failed
import congregationplaner.shared.generated.resources.access_waiting
import congregationplaner.shared.generated.resources.catalog_retry
import congregationplaner.shared.generated.resources.select_step_access
import congregationplaner.shared.generated.resources.sign_out
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPhonePreview
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightTextStyle
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.chip.StatusChip
import de.geosphere.congregationplaner.ui.chip.StatusTone
import de.geosphere.congregationplaner.ui.header.NightScreen
import de.geosphere.congregationplaner.user.domain.model.AdminContact
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.UserAccessState
import org.jetbrains.compose.resources.stringResource

/**
 * Shown while a signed-in user does not (yet) have access to the app.
 */
@Composable
internal fun UserAccessGateScreen(
    state: UserAccessState,
    adminContacts: AdminContactsState,
    onRefresh: () -> Unit,
    onChangeCongregation: () -> Unit,
    onSignOut: () -> Unit,
    onConfirmEmail: () -> Unit = {},
    onResendEmail: () -> Unit = {},
) {
    when (state) {
        UserAccessState.Loading,
        UserAccessState.Unauthenticated,
        UserAccessState.CongregationRequired,
        is UserAccessState.Authorized,
        -> Box(
            modifier = Modifier.fillMaxSize().background(NightColors.Background),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(color = NightColors.Lavender)
        }

        is UserAccessState.NeedsApproval -> GateContent(
            current = stringResource(Res.string.access_waiting),
            chipText = stringResource(Res.string.access_approval_pending),
            chipTone = StatusTone.Gold,
            title = stringResource(Res.string.access_almost),
            message = accountMessage(
                stringResource(Res.string.access_approval, state.user.email.orEmpty()),
                state.user.email.orEmpty(),
            ),
            adminContacts = adminContacts,
            hint = stringResource(Res.string.access_approval_hint),
            primaryAction = stringResource(Res.string.access_check_status),
            onPrimaryAction = onRefresh,
            onChangeCongregation = onChangeCongregation,
            onSignOut = onSignOut,
        )

        is UserAccessState.EmailVerificationRequired ->
            EmailVerificationGate(state.email, onConfirmEmail, onResendEmail, onChangeCongregation, onSignOut)

        is UserAccessState.NotGlobalAdmin -> GateContent(
            current = stringResource(Res.string.access_not_global_admin),
            chipText = stringResource(Res.string.access_not_registered),
            chipTone = StatusTone.Gold,
            title = stringResource(Res.string.access_no_access),
            message = accountMessage(
                stringResource(Res.string.access_global_admin, state.email.orEmpty()),
                state.email.orEmpty(),
            ),
            adminContacts = null,
            hint = stringResource(Res.string.access_registered_hint),
            primaryAction = stringResource(Res.string.access_check_status),
            onPrimaryAction = onRefresh,
            onChangeCongregation = null,
            onSignOut = onSignOut,
        )

        is UserAccessState.Error -> ErrorGate(state, onRefresh, onChangeCongregation, onSignOut)
    }
}

@Composable
private fun ErrorGate(
    state: UserAccessState.Error,
    onRefresh: () -> Unit,
    onChangeCongregation: () -> Unit,
    onSignOut: () -> Unit,
) = GateContent(
    current = stringResource(Res.string.access_not_checked),
    chipText = stringResource(Res.string.access_error),
    chipTone = StatusTone.Coral,
    title = stringResource(Res.string.access_check_failed),
    message = AnnotatedString(
        state.message ?: stringResource(
            if (state.missingProfile) Res.string.access_profile_missing else Res.string.access_status_failed,
        ),
    ),
    adminContacts = null,
    hint = null,
    primaryAction = stringResource(Res.string.catalog_retry),
    onPrimaryAction = onRefresh,
    onChangeCongregation = onChangeCongregation,
    onSignOut = onSignOut,
)

@Composable
@Suppress("LongParameterList", "LongMethod")
internal fun GateContent(
    current: String,
    chipText: String,
    chipTone: StatusTone,
    title: String,
    message: AnnotatedString,
    adminContacts: AdminContactsState?,
    hint: String?,
    primaryAction: String,
    onPrimaryAction: () -> Unit,
    onChangeCongregation: (() -> Unit)?,
    onSignOut: () -> Unit,
    secondaryAction: Pair<String, () -> Unit>? = null,
) {
    NightScreen(
        stepLabel = stringResource(Res.string.select_step_access),
        current = current,
        previous = listOf(stringResource(Res.string.access_account_created)),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StatusChip(chipText, chipTone)
            Text(title, style = nightTextStyle(28.sp, FontWeight.Bold, letterSpacing = (-0.56).sp))
            Text(message, style = nightTextStyle(16.sp, color = NightColors.OnBackgroundBody, lineHeight = 24.sp))
            if (adminContacts != null) AdminContactList(adminContacts)
            if (hint != null) HintCard(hint)
        }
        Spacer(Modifier.weight(1f))
        Column(modifier = Modifier.padding(top = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(primaryAction, onPrimaryAction, Modifier.fillMaxWidth())
            secondaryAction?.let { (text, onClick) -> SecondaryButton(text, onClick, Modifier.fillMaxWidth()) }
            if (onChangeCongregation != null) {
                SecondaryButton(
                    stringResource(Res.string.access_other_congregation),
                    onChangeCongregation,
                    Modifier.fillMaxWidth(),
                )
            }
            SecondaryButton(stringResource(Res.string.sign_out), onSignOut, Modifier.fillMaxWidth(), outlined = false)
        }
    }
}

@Composable
@Suppress("MagicNumber")
private fun HintCard(text: String) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier.fillMaxWidth().background(NightColors.Surface, shape)
            .border(1.dp, NightColors.Border, shape).padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(20.dp)) {
            val unit = size.width / 24f
            drawCircle(NightColors.Sky, radius = 9f * unit, style = Stroke(1.7f * unit, cap = StrokeCap.Round))
            // Exclamation-mark-like stroke and dot of the info symbol
            for ((from, to) in listOf(11f to 16f, 7.5f to 8f)) {
                val start = Offset(12f * unit, from * unit)
                drawLine(NightColors.Sky, start, Offset(12f * unit, to * unit), 1.7f * unit, StrokeCap.Round)
            }
        }
        Text(text, style = nightTextStyle(14.sp, color = NightColors.OnBackgroundMuted, lineHeight = 20.sp))
    }
}

@Composable
private fun GatePreview(state: UserAccessState, adminContacts: AdminContactsState = AdminContactsState.Loading) =
    NightPhonePreview {
        UserAccessGateScreen(
            state = state,
            adminContacts = adminContacts,
            onRefresh = {},
            onChangeCongregation = {},
            onSignOut = {},
        )
    }

private val previewApproval = UserAccessState.NeedsApproval(AppUser(uid = "1", email = "name@beispiel.de"))

@ThemePreviews
@Composable
private fun UserAccessGateNeedsApprovalPreview() = GatePreview(
    previewApproval,
    AdminContactsState.Loaded(listOf(AdminContact("a", "Anna", "Admin"), AdminContact("b", "Bernd", "Beispiel"))),
)

@ThemePreviews
@Composable
private fun UserAccessGateNoAdminPreview() = GatePreview(previewApproval, AdminContactsState.Loaded(emptyList()))

@ThemePreviews
@Composable
private fun UserAccessGateAdminsFailedPreview() = GatePreview(previewApproval, AdminContactsState.Failed)

@ThemePreviews
@Composable
private fun UserAccessGateNotGlobalAdminPreview() = GatePreview(UserAccessState.NotGlobalAdmin("name@beispiel.de"))

@ThemePreviews
@Composable
private fun UserAccessGateErrorPreview() = GatePreview(UserAccessState.Error("Firestore is not configured for iOS."))
