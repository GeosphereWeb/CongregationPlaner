package de.geosphere.congregationplaner.importer.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.cancel
import congregationplaner.shared.generated.resources.close
import congregationplaner.shared.generated.resources.import_action
import congregationplaner.shared.generated.resources.import_country_hint
import congregationplaner.shared.generated.resources.import_errors_title
import congregationplaner.shared.generated.resources.import_export_talk_list
import congregationplaner.shared.generated.resources.import_intro
import congregationplaner.shared.generated.resources.import_invalid_date
import congregationplaner.shared.generated.resources.import_label_slots
import congregationplaner.shared.generated.resources.import_label_speakers
import congregationplaner.shared.generated.resources.import_preview_title
import congregationplaner.shared.generated.resources.import_problems_count
import congregationplaner.shared.generated.resources.import_read_failed
import congregationplaner.shared.generated.resources.import_result_title
import congregationplaner.shared.generated.resources.import_saved_file
import congregationplaner.shared.generated.resources.import_speaker_unknown_name_only
import congregationplaner.shared.generated.resources.import_subject_slot
import congregationplaner.shared.generated.resources.import_title
import congregationplaner.shared.generated.resources.import_warnings_title
import congregationplaner.shared.generated.resources.ok
import congregationplaner.uilib.generated.resources.Res
import congregationplaner.uilib.generated.resources.ic_cp_tray_arrow_down
import de.geosphere.congregationplaner.importer.di.ImportGraph
import de.geosphere.congregationplaner.importer.domain.export.ExportKind
import de.geosphere.congregationplaner.importer.domain.model.ImportError
import de.geosphere.congregationplaner.importer.domain.model.ImportReport
import de.geosphere.congregationplaner.importer.domain.usecase.ImportSource
import de.geosphere.congregationplaner.importer.domain.usecase.PlanSummary
import de.geosphere.congregationplaner.importer.domain.usecase.PreparedImport
import de.geosphere.congregationplaner.organization.domain.model.CountryOption
import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.organization.presentation.country.CountryChoiceState
import de.geosphere.congregationplaner.organization.presentation.country.CountryPicker
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import congregationplaner.shared.generated.resources.Res as SharedRes

internal data class ImportActions(
    val onChoose: (ImportSource, String) -> Unit = { _, _ -> },
    val onExport: (ExportKind, Int?) -> Unit = { _, _ -> },
    val onExportTalkCatalog: () -> Unit = {},
    val onDismissSaved: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onDismissReport: () -> Unit = {},
    val onDismissError: () -> Unit = {},
    val onSelectCountry: (CountryRef) -> Unit = {},
    val onRetryCountries: () -> Unit = {},
)

/** The import section of the settings; shows nothing where the user cannot import or the platform has no file dialog. */
@Composable
fun ImportSection(currentUser: AppUser, modifier: Modifier = Modifier) {
    val viewModel = rememberScopedViewModel { createGraph<ImportGraph>().importViewModel }
    LaunchedEffect(viewModel, currentUser) { viewModel.onCurrentUserChanged(currentUser) }
    val state by viewModel.uiState.collectAsState()
    if (state.allowedSources.isEmpty()) return
    ImportContent(
        state,
        ImportActions(
            onChoose = viewModel::choose,
            onExportTalkCatalog = viewModel::exportTalkCatalog,
            onDismissSaved = viewModel::dismissSaved,
            onConfirm = viewModel::confirm,
            onCancel = viewModel::cancel,
            onDismissReport = viewModel::dismissReport,
            onDismissError = viewModel::dismissError,
            onSelectCountry = viewModel.countries::select,
            onRetryCountries = viewModel.countries::retry,
        ),
        modifier,
    )
}

@Composable
internal fun IconHeading(icon: DrawableResource, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp))
        Text(text, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
internal fun ImportContent(state: ImportUiState, actions: ImportActions, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IconHeading(Res.drawable.ic_cp_tray_arrow_down, stringResource(SharedRes.string.import_title))
        Text(
            stringResource(SharedRes.string.import_intro),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (state.needsCountry) {
            Text(
                stringResource(SharedRes.string.import_country_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            CountryPicker(
                state.country,
                onSelect = actions.onSelectCountry,
                onRetry = actions.onRetryCountries,
                enabled = !state.isBusy && state.pending == null,
            )
        }
        state.allowedSources.forEach { source ->
            val dialogTitle = "${stringResource(source.label)}: ${source.fileHint}"
            OutlinedButton(
                onClick = { actions.onChoose(source, dialogTitle) },
                enabled = !state.isBusy && state.pending == null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(source.buttonLabel.resolve()) }
        }
        if (state.canExportTalkCatalog) {
            OutlinedButton(
                onClick = actions.onExportTalkCatalog,
                enabled = !state.isBusy && state.pending == null && state.country.selected != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(SharedRes.string.import_export_talk_list)) }
        }
        state.savedFile?.let { file ->
            Text(stringResource(SharedRes.string.import_saved_file, file), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = actions.onDismissSaved) { Text(stringResource(SharedRes.string.ok)) }
        }
        if (state.isBusy) CircularProgressIndicator()
        state.errorMessage?.let { message ->
            Text(message.resolve(), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = actions.onDismissError) { Text(stringResource(SharedRes.string.close)) }
        }
        state.pending?.let { PendingPreview(it, state.isBusy, actions) }
        state.report?.let { ReportView(state.reportSource, it, actions.onDismissReport) }
    }
}

@Composable
private fun PendingPreview(pending: PendingImport, isBusy: Boolean, actions: ImportActions) {
    val prepared = pending.prepared
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            stringResource(SharedRes.string.import_preview_title, stringResource(pending.source.label)),
            style = MaterialTheme.typography.titleSmall,
        )
        prepared.summaries.forEach { Text(it.description.resolve(), style = MaterialTheme.typography.bodyMedium) }
        Problems(stringResource(SharedRes.string.import_errors_title), prepared.errors, MaterialTheme.colorScheme.error)
        Problems(
            stringResource(SharedRes.string.import_warnings_title),
            prepared.warnings,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            Button(onClick = actions.onConfirm, enabled = !isBusy) {
                Text(stringResource(SharedRes.string.import_action))
            }
            TextButton(onClick = actions.onCancel, enabled = !isBusy) { Text(stringResource(SharedRes.string.cancel)) }
        }
    }
}

@Composable
private fun Problems(title: String, problems: List<ImportError>, color: Color) {
    if (problems.isEmpty()) return
    Text(
        stringResource(SharedRes.string.import_problems_count, title, problems.size),
        style = MaterialTheme.typography.labelLarge,
        color = color,
    )
    problems.shownProblems().forEach { Text(it.description.resolve(), style = MaterialTheme.typography.bodySmall) }
}

@Composable
private fun ReportView(source: ImportSource?, report: ImportReport, onDismiss: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val sourceName = source?.let { stringResource(it.label) }.orEmpty()
        Text(
            stringResource(SharedRes.string.import_result_title, sourceName),
            style = MaterialTheme.typography.titleSmall,
        )
        Text(report.description.resolve(), style = MaterialTheme.typography.bodyMedium)
        report.failures.shownProblems().forEach {
            Text(it.resolve(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        TextButton(onClick = onDismiss) { Text(stringResource(SharedRes.string.close)) }
    }
}

private val previewPending = PendingImport(
    ImportSource.SCHEDULE,
    PreparedImport(
        summaries = listOf(
            PlanSummary(SharedRes.string.import_label_slots, 199, 12, 50),
            PlanSummary(SharedRes.string.import_label_speakers, 80, 0, 0),
        ),
        errors = listOf(ImportError(17, UiText(SharedRes.string.import_invalid_date, listOf("abc")))),
        warnings = listOf(ImportError(4, UiText(SharedRes.string.import_speaker_unknown_name_only, listOf(77)))),
        run = { ImportReport() },
    ),
)

@ThemePreviews
@Composable
private fun ImportContentPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(16.dp)) {
        val sources = ImportSource.entries
        val germany = CountryOption(CountryRef("EMEA", "europe", "central-europe", "de"), "Deutschland")
        ImportContent(
            ImportUiState(
                allowedSources = sources,
                country = CountryChoiceState(listOf(germany), germany.ref),
                canExportTalkCatalog = true,
                savedFile = "Export_tblVortaege.xlsx",
            ),
            ImportActions(),
        )
        ImportContent(
            ImportUiState(allowedSources = sources, step = ImportStep.Preview(previewPending)),
            ImportActions(),
        )
        ImportContent(
            ImportUiState(
                allowedSources = sources,
                step = ImportStep.Done(
                    ImportSource.SCHEDULE,
                    ImportReport(
                        created = 199,
                        updated = 12,
                        skipped = 50,
                        failures = listOf(UiText(SharedRes.string.import_subject_slot, listOf("2023-05-07"))),
                    ),
                ),
                errorMessage = UiText(SharedRes.string.import_read_failed, listOf(".xlsx")),
                isBusy = true,
            ),
            ImportActions(),
        )
    }
}
