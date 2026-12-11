package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.talk.di.CongregationTalksGraph
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.common.EmptyState
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.common.LoadingState
import de.geosphere.congregationplaner.ui.field.AppSwitch
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph
import kotlinx.datetime.LocalDate

@Composable
internal fun CongregationTalksRoute(currentUser: AppUser) {
    val viewModel = rememberScopedViewModel { createGraph<CongregationTalksGraph>().congregationTalksViewModel }
    LaunchedEffect(viewModel, currentUser) { viewModel.onCurrentUserChanged(currentUser) }
    val state by viewModel.uiState.collectAsState()
    CongregationTalksContent(
        state = state,
        onQueryChange = viewModel::onQueryChange,
        onToggle = viewModel::onToggle,
        onDismissError = viewModel::dismissError,
    )
}

/** Suchfeld und die Vorträge der Landesliste; ein Schalter steht nur bei Vorträgen, die heute im Land gelten. */
@Composable
internal fun CongregationTalksContent(
    state: CongregationTalksUiState,
    onQueryChange: (String) -> Unit,
    onToggle: (number: Int, disabled: Boolean) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        state.errorMessage?.let { ErrorBanner(it, onDismissError) }
        OutlinedTextField(
            value = state.query,
            onValueChange = onQueryChange,
            label = { Text("Vortrag suchen") },
            supportingText = { Text("Nummer oder Titel; abgeschaltete Vorträge bietet die Planung nicht mehr an") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        when {
            state.isLoading -> LoadingState()
            state.rows.isEmpty() -> EmptyState("Keine Vorträge gefunden.")
            else -> LazyColumn(Modifier.fillMaxSize()) {
                items(state.rows, key = { it.number }) { row -> CongregationTalkItem(row, onToggle) }
            }
        }
    }
}

@Composable
private fun CongregationTalkItem(row: CongregationTalkRow, onToggle: (number: Int, disabled: Boolean) -> Unit) {
    ListItem(
        leadingContent = { Text(row.number.toString(), style = MaterialTheme.typography.titleMedium) },
        headlineContent = { Text(row.title) },
        trailingContent = {
            if (row.availableInCountry) {
                AppSwitch(checked = !row.disabled, onCheckedChange = { on -> onToggle(row.number, !on) })
            } else {
                Text(
                    "nicht verfügbar",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    )
}

@ThemePreviews
@Composable
private fun CongregationTalksContentPreview() = PreviewThemeWrapper {
    CongregationTalksContent(
        state = CongregationTalksUiState(
            talks = listOf(
                Talk(12, "Gottes Wort ist lebendig"),
                Talk(13, "Wie man echtes Glück findet").copy(congregationPause = TalkPause()),
                Talk(14, listOf(TalkVersion("Ein zurückgezogener Vortrag", validTo = LocalDate(2020, 1, 1)))),
            ),
            today = LocalDate(2027, 2, 7),
            isLoading = false,
            canPlan = true,
        ),
        onQueryChange = {},
        onToggle = { _, _ -> },
        onDismissError = {},
    )
}

@ThemePreviews
@Composable
private fun CongregationTalksEmptyPreview() = PreviewThemeWrapper {
    CongregationTalksContent(
        state = CongregationTalksUiState(query = "999", isLoading = false, canPlan = true),
        onQueryChange = {},
        onToggle = { _, _ -> },
        onDismissError = {},
    )
}

@ThemePreviews
@Composable
private fun CongregationTalksErrorPreview() = PreviewThemeWrapper {
    CongregationTalksContent(
        state = CongregationTalksUiState(
            talks = listOf(Talk(12, "Gottes Wort ist lebendig")),
            isLoading = false,
            canPlan = true,
            errorMessage = "Vortrag konnte nicht umgeschaltet werden.",
        ),
        onQueryChange = {},
        onToggle = { _, _ -> },
        onDismissError = {},
    )
}
