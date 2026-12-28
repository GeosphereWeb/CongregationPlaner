package de.geosphere.congregationplaner.notification.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.announce_groups
import congregationplaner.shared.generated.resources.announce_new
import congregationplaner.shared.generated.resources.announce_roles
import congregationplaner.shared.generated.resources.announce_send
import congregationplaner.shared.generated.resources.announce_sending
import congregationplaner.shared.generated.resources.announce_sent
import congregationplaner.shared.generated.resources.announce_text
import congregationplaner.shared.generated.resources.announce_title
import congregationplaner.shared.generated.resources.server_offline
import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.event.presentation.labelRes
import de.geosphere.congregationplaner.notification.di.NotificationGraph
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.presentation.reference.ErrorRow
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.ui.common.NoPermissionState
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.presentation.labelRes
import dev.zacsweers.metro.createGraph
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AnnouncementRoute(currentUser: AppUser) {
    val viewModel = rememberScopedViewModel { createGraph<NotificationGraph>().announcementViewModel }
    LaunchedEffect(viewModel, currentUser) { viewModel.onCurrentUserChanged(currentUser) }
    val state by viewModel.uiState.collectAsState()
    AnnouncementContent(
        state = state,
        onDraftChange = viewModel::updateDraft,
        onSend = viewModel::send,
        onDismissError = viewModel::dismissError,
    )
}

@Composable
internal fun AnnouncementContent(
    state: AnnouncementUiState,
    onDraftChange: (AnnouncementDraft) -> Unit = {},
    onSend: () -> Unit = {},
    onDismissError: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (!state.canSend) {
            NoPermissionState()
            return@Column
        }
        ErrorRow(state.errorMessage?.resolve(), onDismissError)
        state.sentMessage?.let { Text(it.resolve(), color = MaterialTheme.colorScheme.primary) }
        AnnouncementForm(state, onDraftChange, onSend)
    }
}

@Composable
private fun AnnouncementForm(
    state: AnnouncementUiState,
    onDraftChange: (AnnouncementDraft) -> Unit,
    onSend: () -> Unit,
) {
    val draft = state.draft
    val enabled = !state.isSending
    Card(colors = nightCardColors()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.announce_new), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = draft.title,
                onValueChange = { onDraftChange(draft.copy(title = it)) },
                label = { Text(stringResource(Res.string.announce_title)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = enabled,
            )
            OutlinedTextField(
                value = draft.body,
                onValueChange = { onDraftChange(draft.copy(body = it)) },
                label = { Text(stringResource(Res.string.announce_text)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                enabled = enabled,
            )
            Text(stringResource(Res.string.announce_groups), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                EventAudience.entries.forEach { group ->
                    AppFilterChip(
                        selected = group in draft.groups,
                        onClick = { onDraftChange(draft.toggled(group)) },
                        label = { Text(stringResource(group.labelRes)) },
                        enabled = enabled,
                    )
                }
            }
            Text(stringResource(Res.string.announce_roles), style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CongregationRole.entries.forEach { role ->
                    AppFilterChip(
                        selected = role in draft.roles,
                        onClick = { onDraftChange(draft.toggled(role)) },
                        label = { Text(stringResource(role.labelRes)) },
                        enabled = enabled,
                    )
                }
            }
            Button(onClick = onSend, enabled = state.canSubmit) {
                Text(
                    if (state.isSending) {
                        stringResource(
                            Res.string.announce_sending,
                        )
                    } else {
                        stringResource(Res.string.announce_send)
                    },
                )
            }
        }
    }
}

private val previewDraft = AnnouncementDraft(
    title = "Kreiskongress",
    body = "Bitte bis Sonntag beim Ältesten anmelden.",
    groups = setOf(EventAudience.BROTHERS),
    roles = setOf(CongregationRole.TALK_PLANNER),
)

@ThemePreviews
@Composable
private fun AnnouncementContentPreview() = PreviewThemeWrapper {
    AnnouncementContent(AnnouncementUiState(canSend = true, draft = previewDraft))
}

@ThemePreviews
@Composable
private fun AnnouncementContentSentPreview() = PreviewThemeWrapper {
    AnnouncementContent(AnnouncementUiState(canSend = true, sentMessage = UiText(Res.string.announce_sent)))
}

@ThemePreviews
@Composable
private fun AnnouncementContentSendingErrorPreview() = PreviewThemeWrapper {
    AnnouncementContent(
        AnnouncementUiState(
            canSend = true,
            draft = previewDraft,
            isSending = true,
            errorMessage = UiText(Res.string.server_offline),
        ),
    )
}

@ThemePreviews
@Composable
private fun AnnouncementContentNotAllowedPreview() = PreviewThemeWrapper {
    AnnouncementContent(AnnouncementUiState())
}
