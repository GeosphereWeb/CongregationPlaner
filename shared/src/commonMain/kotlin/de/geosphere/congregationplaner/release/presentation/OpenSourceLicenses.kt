package de.geosphere.congregationplaner.release.presentation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.libraries_intro
import congregationplaner.shared.generated.resources.libraries_title
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.SidePage
import org.jetbrains.compose.resources.stringResource

/**
 * The third-party libraries in this build with their licenses; the plugin writes the list at build time for Android
 * and desktop. Other targets have no list and get null.
 */
internal suspend fun loadLibraries(): Libs? = runCatching {
    Libs.Builder().withJson(Res.readBytes("files/aboutlibraries.json").decodeToString()).build()
}.getOrNull()

/** Settings → "Allgemein": every third-party library with version and license; tapping one shows the license text. */
@Composable
internal fun OpenSourceLicensesPage(onDismiss: () -> Unit) {
    val libraries by produceState<Libs?>(null) { value = loadLibraries()?.let(::mergedByFamily) }
    OpenSourceLicensesPage(libraries, onDismiss)
}

@Composable
private fun OpenSourceLicensesPage(libraries: Libs?, onDismiss: () -> Unit) {
    SidePage(title = stringResource(Res.string.libraries_title), onDismiss = onDismiss) {
        Column {
            Text(stringResource(Res.string.libraries_intro))
            LibrariesContainer(libraries, Modifier.fillMaxSize())
        }
    }
}

@ThemePreviews
@Composable
private fun OpenSourceLicensesPreview() = NightPreviewWrapper {
    OpenSourceLicensesPage(libraries = null, onDismiss = {})
}
