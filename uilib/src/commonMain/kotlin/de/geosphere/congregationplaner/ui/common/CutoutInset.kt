package de.geosphere.congregationplaner.ui.common

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp

/**
 * Space content must keep free at the top: camera cutout or, when it is currently shown, the status bar. The app runs
 * full screen (the bars are hidden) but the cutout remains. On the desktop it is 0.
 */
@Composable
fun topCutoutInset(): Dp = WindowInsets.displayCutout.union(WindowInsets.statusBars).asPaddingValues().calculateTopPadding()
