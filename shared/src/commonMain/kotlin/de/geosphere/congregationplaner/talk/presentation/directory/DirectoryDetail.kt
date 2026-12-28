package de.geosphere.congregationplaner.talk.presentation.directory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_circuit_line
import congregationplaner.shared.generated.resources.directory_circuit_name
import congregationplaner.shared.generated.resources.directory_congregation_name
import congregationplaner.shared.generated.resources.directory_delete_circuit_question
import congregationplaner.shared.generated.resources.directory_delete_congregation_question
import congregationplaner.shared.generated.resources.directory_delete_speaker_question
import congregationplaner.shared.generated.resources.directory_edit_circuit
import congregationplaner.shared.generated.resources.directory_edit_congregation
import congregationplaner.shared.generated.resources.directory_edit_speaker
import congregationplaner.shared.generated.resources.directory_new_circuit
import congregationplaner.shared.generated.resources.directory_new_congregation
import congregationplaner.shared.generated.resources.directory_new_speaker
import congregationplaner.shared.generated.resources.directory_select_hint
import congregationplaner.shared.generated.resources.planning_delete
import de.geosphere.congregationplaner.HostPlatform
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.presentation.common.SpeakerContactMenu
import de.geosphere.congregationplaner.talk.presentation.common.contactMenuEntries
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import de.geosphere.congregationplaner.ui.field.FormTextField
import de.geosphere.congregationplaner.ui.form.DeleteEntryButton
import de.geosphere.congregationplaner.ui.pane.DetailPlaceholder
import org.jetbrains.compose.resources.stringResource

/** What is deleted after the confirmation. */
internal class DeleteRequest(val text: UiText, val confirm: () -> Unit)

@Composable
internal fun ExternalDirectoryDetail(
    state: ExternalDirectoryUiState,
    actions: ExternalDirectoryActions,
    isBusy: Boolean,
    onRequestDelete: (DeleteRequest) -> Unit,
) {
    val directory = state.directory
    val editor = state.editor
    if (editor != null && !state.canPlan) {
        ReadOnlyCard(readOnlyView(editor, directory))
        SaveToContacts(state, actions)
        return
    }
    when (editor) {
        null -> DetailPlaceholder(stringResource(Res.string.directory_select_hint))

        is ExternalDirectoryEditor.Circuit -> EditorCard(
            title = stringResource(
                if (editor.original == null) Res.string.directory_new_circuit else Res.string.directory_edit_circuit,
            ),
            isBusy = isBusy,
            onDelete = editor.original?.let { circuit ->
                {
                    onRequestDelete(
                        DeleteRequest(UiText(Res.string.directory_delete_circuit_question, listOf(circuit.name))) {
                            actions.onDeleteCircuit(circuit)
                        },
                    )
                }
            },
        ) {
            FormTextField(stringResource(Res.string.directory_circuit_name), editor.circuit.name) {
                actions.onEditorChange(editor.copy(circuit = editor.circuit.copy(name = it)))
            }
        }

        is ExternalDirectoryEditor.Congregation -> EditorCard(
            title = stringResource(
                if (editor.original == null) {
                    Res.string.directory_new_congregation
                } else {
                    Res.string.directory_edit_congregation
                },
            ),
            isBusy = isBusy,
            onDelete = editor.original?.let { congregation ->
                {
                    onRequestDelete(
                        DeleteRequest(
                            UiText(Res.string.directory_delete_congregation_question, listOf(congregation.name)),
                        ) {
                            actions.onDeleteCongregation(congregation)
                        },
                    )
                }
            },
        ) {
            Text(
                stringResource(
                    Res.string.directory_circuit_line,
                    directory.circuitName(editor.congregation.circuitId),
                ),
            )
            FormTextField(stringResource(Res.string.directory_congregation_name), editor.congregation.name) {
                actions.onEditorChange(editor.copy(congregation = editor.congregation.copy(name = it)))
            }
        }

        is ExternalDirectoryEditor.Speaker -> EditorCard(
            title = stringResource(
                if (editor.original == null) Res.string.directory_new_speaker else Res.string.directory_edit_speaker,
            ),
            isBusy = isBusy,
            onDelete = editor.original?.let { speaker ->
                {
                    onRequestDelete(
                        DeleteRequest(
                            UiText(Res.string.directory_delete_speaker_question, listOf(speaker.displayName())),
                        ) {
                            actions.onDeleteSpeaker(speaker)
                        },
                    )
                }
            },
        ) {
            editor.original?.let { SavedSpeakerContact(it) }
            SaveToContacts(state, actions)
            SpeakerFields(editor, directory, state.talks) { actions.onEditorChange(it) }
        }
    }
}

@Composable
private fun SaveToContacts(state: ExternalDirectoryUiState, actions: ExternalDirectoryActions) {
    if (state.showSaveToContacts) {
        SaveToContactsRow(
            state.isSavingContact,
            state.contactsMessage,
            actions.onSaveToContacts,
            actions.onDismissContactsMessage,
        )
    }
}

/** The name of the saved speaker as contact menu; without number or e-mail the row is dropped. */
@Composable
private fun SavedSpeakerContact(saved: VisitingSpeaker) {
    val entries = contactMenuEntries(saved.contact(), includeCalls = !HostPlatform.isDesktop)
    if (entries.isNotEmpty()) SpeakerContactMenu(saved.displayName(), entries)
}

/** Read-only view for the helper: the same information as in the editor but without fields and actions. */
@Composable
internal fun ReadOnlyCard(view: ReadOnlyView) {
    Card(modifier = Modifier.fillMaxWidth(), colors = nightCardColors()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(view.title.resolve(), style = MaterialTheme.typography.titleMedium)
            val entries = contactMenuEntries(view.contact, includeCalls = !HostPlatform.isDesktop)
            view.lines.forEachIndexed { index, text ->
                val line = text.resolve()
                if (index == 0 && entries.isNotEmpty()) SpeakerContactMenu(line, entries) else Text(line)
            }
        }
    }
}

@Composable
internal fun EditorCard(title: String, isBusy: Boolean, onDelete: (() -> Unit)?, fields: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), colors = nightCardColors()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            fields()
            // Only a saved entry can be deleted; a new one has not been created yet.
            onDelete?.let { DeleteEntryButton(stringResource(Res.string.planning_delete), it, enabled = !isBusy) }
        }
    }
}

@ThemePreviews
@Composable
private fun ExternalDirectoryDetailPreview() = PreviewThemeWrapper {
    Column {
        ExternalDirectoryDetail(previewDirectoryState, ExternalDirectoryActions(), isBusy = false, onRequestDelete = {})
        // View only: the entry appears without fields.
        ExternalDirectoryDetail(
            previewDirectoryState.copy(canPlan = false),
            ExternalDirectoryActions(),
            isBusy = false,
            onRequestDelete = {},
        )
    }
}
