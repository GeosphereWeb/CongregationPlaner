@file:Suppress("MagicNumber")

package de.geosphere.congregationplaner.ui.button

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightTextStyle

private val ButtonShape = RoundedCornerShape(8.dp)

/** Main action in purple. The caller determines the width (e.g. `fillMaxWidth()`). */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 56.dp,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(height),
        enabled = enabled,
        shape = ButtonShape,
        // Disabled like a surface with border so that it is not read as main action.
        border = if (enabled) null else BorderStroke(1.dp, NightColors.Border),
        colors = ButtonDefaults.buttonColors(
            containerColor = NightColors.Primary,
            contentColor = NightColors.OnBackground,
            disabledContainerColor = NightColors.Surface,
            disabledContentColor = NightColors.OnBackgroundDisabled,
        ),
    ) {
        Text(text, style = nightTextStyle(16.sp, FontWeight.Bold, Color.Unspecified))
    }
}

/**
 * Secondary action: with surface and border ([outlined]) or as text action without background.
 * [leading] is meant for an icon before the text.
 */
@Composable
@Suppress("LongParameterList")
fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    outlined: Boolean = true,
    contentColor: Color = if (outlined) NightColors.OnBackground else NightColors.Lavender,
    height: Dp = if (outlined) 52.dp else 44.dp,
    leading: (@Composable () -> Unit)? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(height),
        enabled = enabled,
        shape = ButtonShape,
        border = if (outlined) BorderStroke(1.dp, NightColors.BorderStrong) else null,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (outlined) NightColors.Surface else Color.Transparent,
            contentColor = contentColor,
            disabledContainerColor = if (outlined) NightColors.Surface else Color.Transparent,
            disabledContentColor = NightColors.OnBackgroundMuted,
        ),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            leading?.invoke()
            Text(text, style = nightTextStyle(15.sp, FontWeight.Medium, Color.Unspecified))
        }
    }
}

/**
 * Dangerous action (delete, remove): filled in the error colour of the theme so that it is recognisable as a button.
 */
@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    height: Dp = 44.dp,
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(height),
        enabled = enabled,
        shape = ButtonShape,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
        ),
    ) {
        Text(text, style = nightTextStyle(15.sp, FontWeight.Bold, Color.Unspecified))
    }
}

@ThemePreviews
@Composable
private fun ButtonsPreview() = NightPreviewWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PrimaryButton("Anmelden", {}, Modifier.fillMaxWidth())
        PrimaryButton("Link übernehmen", {}, Modifier.fillMaxWidth(), enabled = false, height = 48.dp)
        SecondaryButton("Mit Google fortfahren", {}, Modifier.fillMaxWidth())
        SecondaryButton("Abmelden", {}, Modifier.fillMaxWidth(), outlined = false)
        DangerButton("Termin löschen", {})
        DangerButton("Termin löschen", {}, enabled = false)
    }
}
