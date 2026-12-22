package de.geosphere.congregationplaner.release.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.release.di.ReleaseGraph
import de.geosphere.congregationplaner.theming.NightPreviewWrapper
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import dev.zacsweers.metro.createGraph

/** Settings → "Allgemein": the version of this build and "Was ist neu" with all releases. */
@Composable
fun ReleaseVersionSection(modifier: Modifier = Modifier) {
    val viewModel = rememberScopedViewModel { createGraph<ReleaseGraph>().releaseNotesViewModel }
    val state by viewModel.state.collectAsState()
    var showLibraries by remember { mutableStateOf(false) }
    VersionInfo(state.versionLabel, viewModel::openHistory, { showLibraries = true }, modifier)
    if (state.showHistory) ReleaseNotesPage("Was ist neu", state.history, viewModel::closeHistory)
    if (showLibraries) OpenSourceLicensesPage(onDismiss = { showLibraries = false })
}

/** Home page: once after an update, the notes of every release since the last confirmed one. */
@Composable
fun ReleaseNoticeHost() {
    val viewModel = rememberScopedViewModel { createGraph<ReleaseGraph>().releaseNotesViewModel }
    val state by viewModel.state.collectAsState()
    state.notice?.let { ReleaseNotesPage(state.noticeTitle, it, viewModel::dismissNotice, confirm = true) }
}

@Composable
private fun VersionInfo(
    label: String,
    onOpenHistory: () -> Unit,
    onOpenLibraries: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text("App", style = MaterialTheme.typography.titleSmall)
        Text(label, style = MaterialTheme.typography.bodyMedium)
        TextButton(onClick = onOpenHistory) { Text("Was ist neu") }
        TextButton(onClick = onOpenLibraries) { Text("Verwendete Bibliotheken") }
    }
}

@Composable
private fun ReleaseNotesPage(
    title: String,
    sections: List<ReleaseSection>,
    onDismiss: () -> Unit,
    confirm: Boolean = false,
) {
    SidePage(
        title = title,
        onDismiss = onDismiss,
        actions = if (confirm) {
            { PageConfirmButton("Verstanden", onClick = onDismiss) }
        } else {
            null
        },
    ) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            sections.forEach { ReleaseSectionView(it) }
        }
    }
}

@Composable
private fun ReleaseSectionView(section: ReleaseSection) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(section.title, style = MaterialTheme.typography.titleMedium)
        if (section.isInternalOnly) {
            Text("Nur interne Verbesserungen.", style = MaterialTheme.typography.bodyMedium)
        }
        NoteGroup("Neue Funktionen", section.newNotes)
        NoteGroup("Bugfix", section.fixedNotes)
    }
}

@Composable
private fun NoteGroup(label: String, notes: List<String>) {
    if (notes.isEmpty()) return
    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    notes.forEach { Text("• $it", style = MaterialTheme.typography.bodyMedium) }
}

private val previewSections = listOf(
    ReleaseSection("Noch nicht veröffentlicht", emptyList(), listOf("Der Aushang zeigt wieder alle Vorträge.")),
    ReleaseSection(
        "Version 1.2.0 · 20.12.2026",
        listOf("Die App zeigt ihre Version und was sich in jedem Update geändert hat."),
        listOf("Rollen lassen sich wieder zuweisen."),
    ),
    ReleaseSection("Version 1.1.0 · 16.12.2026", emptyList(), emptyList()),
)

@ThemePreviews
@Composable
private fun VersionInfoPreview() = PreviewThemeWrapper {
    VersionInfo("Version 1.2.0", onOpenHistory = {}, onOpenLibraries = {})
}

@ThemePreviews
@Composable
private fun ReleaseHistoryPreview() = NightPreviewWrapper {
    ReleaseNotesPage("Was ist neu", previewSections, onDismiss = {})
}

@ThemePreviews
@Composable
private fun ReleaseNoticePreview() = NightPreviewWrapper {
    ReleaseNotesPage("Neu in Version 1.2.0", previewSections.drop(1).take(1), onDismiss = {}, confirm = true)
}
