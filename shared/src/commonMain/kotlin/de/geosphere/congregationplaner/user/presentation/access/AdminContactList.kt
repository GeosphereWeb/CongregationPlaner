package de.geosphere.congregationplaner.user.presentation.access

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.access_admins_failed
import congregationplaner.shared.generated.resources.access_admins_loading
import congregationplaner.shared.generated.resources.access_admins_title
import congregationplaner.shared.generated.resources.access_no_admin
import congregationplaner.shared.generated.resources.access_unknown_name
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightTextStyle
import org.jetbrains.compose.resources.stringResource

/** The congregation's admins the user can contact until approved. */
@Composable
@Suppress("MagicNumber")
internal fun AdminContactList(state: AdminContactsState) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            stringResource(Res.string.access_admins_title),
            style = nightTextStyle(
                11.sp,
                color = NightColors.OnBackgroundMuted,
                monospace = true,
                letterSpacing = 0.88.sp,
            ),
        )
        val muted = nightTextStyle(15.sp, color = NightColors.OnBackgroundMuted)
        when (state) {
            AdminContactsState.Loading -> Text(stringResource(Res.string.access_admins_loading), style = muted)
            AdminContactsState.Failed ->
                Text(
                    stringResource(Res.string.access_admins_failed),
                    style = nightTextStyle(15.sp, color = NightColors.Coral),
                )
            is AdminContactsState.Loaded -> if (state.contacts.isEmpty()) {
                Text(stringResource(Res.string.access_no_admin), style = muted)
            } else {
                val unknown = stringResource(Res.string.access_unknown_name)
                state.contacts.forEach {
                    Text(it.displayName(unknown), style = nightTextStyle(16.sp, FontWeight.Medium))
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun AdminContactListPreview() = PreviewThemeWrapper {
    AdminContactList(AdminContactsState.Loading)
}
