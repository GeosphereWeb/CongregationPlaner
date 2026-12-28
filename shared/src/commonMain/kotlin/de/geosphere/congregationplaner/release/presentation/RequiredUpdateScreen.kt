package de.geosphere.congregationplaner.release.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.update_current
import congregationplaner.shared.generated.resources.update_download
import congregationplaner.shared.generated.resources.update_link_manual
import congregationplaner.shared.generated.resources.update_minimum
import congregationplaner.shared.generated.resources.update_title
import congregationplaner.shared.generated.resources.update_unsupported
import de.geosphere.congregationplaner.release.domain.model.RequiredUpdate
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPhonePreview
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightTextStyle
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.header.NightScreen
import org.jetbrains.compose.resources.stringResource

/** Shows [content] only while this app may be used; otherwise nothing but the way to the update. */
@Composable
internal fun RequiredUpdateGate(update: RequiredUpdate?, content: @Composable () -> Unit) {
    if (update == null) {
        content()
        return
    }
    val uriHandler = LocalUriHandler.current
    var linkFailed by remember(update) { mutableStateOf(false) }
    RequiredUpdateScreen(update, linkFailed) {
        linkFailed = runCatching { uriHandler.openUri(update.downloadUrl) }.isFailure
    }
}

/** With [showLink] the address is shown as text, because this device could not open it. */
@Composable
private fun RequiredUpdateScreen(update: RequiredUpdate, showLink: Boolean, onDownload: () -> Unit) {
    val body = nightTextStyle(16.sp, color = NightColors.OnBackgroundBody, lineHeight = 24.sp)
    NightScreen(stepLabel = "UPDATE", current = stringResource(Res.string.update_current)) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(
                stringResource(Res.string.update_title),
                style = nightTextStyle(28.sp, FontWeight.Bold, letterSpacing = (-0.56).sp),
            )
            Text(stringResource(Res.string.update_unsupported, update.currentVersion), style = body)
            Text(stringResource(Res.string.update_minimum, update.minVersion), style = body)
            if (showLink) {
                Text(stringResource(Res.string.update_link_manual), style = body)
                SelectionContainer { Text(update.downloadUrl, style = body) }
            }
        }
        Spacer(Modifier.weight(1f))
        PrimaryButton(stringResource(Res.string.update_download), onDownload, Modifier.fillMaxWidth())
    }
}

private val previewUpdate = RequiredUpdate("0.6.0", "0.7.0", "https://1drv.ms/f/beispiel")

@ThemePreviews
@Composable
private fun RequiredUpdateScreenPreview() = NightPhonePreview {
    RequiredUpdateScreen(previewUpdate, showLink = false) {}
}

@ThemePreviews
@Composable
private fun RequiredUpdateScreenLinkPreview() = NightPhonePreview {
    RequiredUpdateScreen(previewUpdate, showLink = true) {}
}
