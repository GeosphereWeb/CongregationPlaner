package de.geosphere.congregationplaner.theming

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun PreviewThemeWrapper(content: @Composable () -> Unit) {
    AppTheme {
        Box(modifier = Modifier.background(NightColors.Background).padding(36.dp)) {
            // Like the app's scaffold: text without its own color is light on the dark background.
            CompositionLocalProvider(LocalContentColor provides NightColors.OnBackground, content = content)
        }
    }
}
