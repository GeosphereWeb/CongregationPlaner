package de.geosphere.congregationplaner.user.presentation.profile

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import de.geosphere.congregationplaner.ui.form.SwitchRow
import de.geosphere.congregationplaner.ui.icon.dragHandleIcon
import de.geosphere.congregationplaner.ui.list.ReorderableColumn
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import de.geosphere.congregationplaner.user.di.OwnProfileGraph
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.DEFAULT_MESSAGE_TEMPLATES
import de.geosphere.congregationplaner.user.domain.model.MessagePlaceholder
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.usecase.MessageTemplateEdit
import de.geosphere.congregationplaner.user.domain.usecase.canKeepMessageTemplates
import de.geosphere.congregationplaner.user.presentation.contact.ProfileField
import dev.zacsweers.metro.createGraph

/** „WhatsApp-Vorlagen“ unter „Einstellungen“; nur für Mitglieder mit eigenem Konto in einer Versammlung. */
@Composable
internal fun MessageTemplatesSection(user: AppUser, modifier: Modifier = Modifier, scrollState: ScrollState? = null) {
    if (!user.canKeepMessageTemplates) return
    val viewModel = rememberScopedViewModel { createGraph<OwnProfileGraph>().messageTemplatesViewModel }
    LaunchedEffect(viewModel, user) { viewModel.onUserChanged(user) }
    val state by viewModel.uiState.collectAsState()
    MessageTemplatesForm(
        state = state,
        actions = MessageTemplatesActions(
            onOpen = viewModel::openTemplate,
            onAdd = viewModel::openNewTemplate,
            onEditDraft = viewModel::editDraft,
            onCloseDraft = viewModel::closeDraft,
            onSaveDraft = viewModel::saveDraft,
            onRemove = { viewModel.edit(MessageTemplateEdit.Remove(it)) },
            onMakeDefault = { viewModel.edit(MessageTemplateEdit.MakeDefault(it)) },
            onMove = { from, to -> viewModel.edit(MessageTemplateEdit.Move(from, to)) },
        ),
        modifier = modifier,
        scrollState = scrollState,
    )
}

/**
 * Callbacks der Vorlagen; [onOpen], [onRemove] und [onMakeDefault] bekommen die Stelle in der Liste, [onMove] die
 * alte und die neue Stelle. Alles außer [onEditDraft] und [onCloseDraft] speichert sofort.
 */
internal data class MessageTemplatesActions(
    val onOpen: (Int) -> Unit = {},
    val onAdd: () -> Unit = {},
    val onEditDraft: (MessageTemplate) -> Unit = {},
    val onCloseDraft: () -> Unit = {},
    val onSaveDraft: () -> Unit = {},
    val onRemove: (Int) -> Unit = {},
    val onMakeDefault: (Int) -> Unit = {},
    val onMove: (Int, Int) -> Unit = { _, _ -> },
)

@Composable
private fun MessageTemplatesForm(
    state: MessageTemplatesUiState,
    actions: MessageTemplatesActions,
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
) {
    val enabled = !state.isSaving
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("WhatsApp-Vorlagen", style = MaterialTheme.typography.titleMedium)
        Text(
            "Beim Wischen eines Termins nach links öffnet WhatsApp mit der Standardvorlage; langes Drücken zeigt " +
                "alle Vorlagen. Änderungen gelten sofort.",
            style = MaterialTheme.typography.bodySmall,
            color = NightColors.OnBackgroundMuted,
        )
        // The long placeholder list stays folded; the template page offers the placeholders for insertion anyway.
        var showPlaceholders by remember { mutableStateOf(false) }
        TextButton(onClick = { showPlaceholders = !showPlaceholders }) {
            Text(if (showPlaceholders) "Platzhalter ausblenden" else "Platzhalter anzeigen")
        }
        if (showPlaceholders) {
            Text(
                placeholderHelpText(),
                style = MaterialTheme.typography.bodySmall,
                color = NightColors.OnBackgroundMuted,
            )
        }
        ReorderableColumn(
            count = state.saved.size,
            onMove = actions.onMove,
            scrollState = scrollState,
            enabled = enabled,
        ) { index, handle, _ ->
            TemplateRow(index, state.saved[index], enabled, handle, onOpen = { actions.onOpen(index) })
        }
        if (state.canAdd) TextButton(onClick = actions.onAdd) { Text("Vorlage hinzufügen") }
        // Errors of an open page show on the page itself.
        state.message?.takeIf { state.draft == null }?.let { message ->
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isError) MaterialTheme.colorScheme.error else NightColors.OnBackgroundMuted,
            )
        }
    }
    state.draft?.let { draft -> TemplatePage(draft, state, actions) }
}

/** Eine Vorlage als kompakte Zeile, damit beim Ziehen viele zu sehen sind; Antippen öffnet [TemplatePage]. */
@Composable
private fun TemplateRow(index: Int, template: MessageTemplate, enabled: Boolean, handle: Modifier, onOpen: () -> Unit) {
    Card(onClick = onOpen, enabled = enabled, colors = nightCardColors()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                dragHandleIcon,
                contentDescription = "Verschieben",
                tint = NightColors.OnBackgroundMuted,
                modifier = handle.padding(end = 12.dp),
            )
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        template.name,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (index == 0) {
                        Text("Standard", color = NightColors.Mint, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                Text(
                    template.text,
                    style = MaterialTheme.typography.bodySmall,
                    color = NightColors.OnBackgroundMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Eine Vorlage bearbeiten; „Speichern“, „Als Standard“ und „Entfernen“ speichern sofort und schließen die Seite. */
@Composable
private fun TemplatePage(draft: TemplateDraft, state: MessageTemplatesUiState, actions: MessageTemplatesActions) {
    val enabled = !state.isSaving
    var confirmRemove by remember { mutableStateOf(false) }
    SidePage(
        title = if (draft.isNew) "Neue Vorlage" else "Vorlage bearbeiten",
        onDismiss = actions.onCloseDraft,
        enabled = enabled,
        errorMessage = state.message?.takeIf { state.isError },
        hasUnsavedChanges = draft.isDirty,
        actions = {
            val index = draft.index
            if (index != null && state.canRemove) {
                PageCancelButton(text = "Entfernen", enabled = enabled, onClick = { confirmRemove = true })
            }
            Spacer(Modifier.weight(1f))
            if (index != null && draft.canMakeDefault) {
                PageCancelButton(text = "Als Standard", enabled = enabled, onClick = { actions.onMakeDefault(index) })
            }
            PageConfirmButton(
                if (state.isSaving) "Speichert …" else "Speichern",
                enabled = state.canSaveDraft,
                onClick = actions.onSaveDraft,
            )
        },
    ) {
        TemplateFields(draft, enabled, actions.onEditDraft)
    }
    val index = draft.index
    if (confirmRemove && index != null) {
        ConfirmBar(
            title = "Vorlage entfernen?",
            message = "„${draft.original.name}“ wird endgültig gelöscht.",
            onConfirm = {
                confirmRemove = false
                actions.onRemove(index)
            },
            onDismiss = { confirmRemove = false },
            confirmText = "Entfernen",
            isDangerous = true,
            enabled = enabled,
        )
    }
}

/** Name, Text mit Platzhaltern zum Einfügen und der Schalter für den Kalendertermin. */
@Composable
private fun TemplateFields(draft: TemplateDraft, enabled: Boolean, onEdit: (MessageTemplate) -> Unit) {
    val template = draft.template
    // Mit Cursor, damit Platzhalter dort eingefügt werden; Änderungen von außen (Kürzen) werden übernommen.
    var textValue by remember(draft.index) {
        mutableStateOf(TextFieldValue(template.text, TextRange(template.text.length)))
    }
    textValue = textValue.syncedWith(template.text)
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (draft.index == 0) Text("Standard", color = NightColors.Mint)
        ProfileField(template.name, "Name", enabled, { onEdit(template.copy(name = it)) })
        OutlinedTextField(
            value = textValue,
            onValueChange = {
                textValue = it
                onEdit(template.copy(text = it.text))
            },
            label = { Text("Text") },
            enabled = enabled,
            minLines = 6,
            modifier = Modifier.fillMaxWidth(),
        )
        SwitchRow("Kalendertermin anhängen", template.attachCalendar, enabled) {
            onEdit(template.copy(attachCalendar = it))
        }
        Text(
            "Der Redner bekommt den Termin als Datei und übernimmt ihn mit einem Tipp in seinen Kalender.",
            style = MaterialTheme.typography.bodySmall,
            color = NightColors.OnBackgroundMuted,
        )
        Text("Platzhalter (antippen zum Einfügen)", style = MaterialTheme.typography.titleSmall)
        MessagePlaceholder.entries.forEach { placeholder ->
            Row(
                Modifier.fillMaxWidth().clickable(enabled = enabled) {
                    textValue = textValue.withPlaceholder(placeholder.key)
                    onEdit(template.copy(text = textValue.text))
                }.padding(vertical = 4.dp),
            ) {
                Text(placeholder.key, color = NightColors.Mint, modifier = Modifier.width(PLACEHOLDER_KEY_WIDTH))
                Text(placeholder.description, color = NightColors.OnBackgroundMuted)
            }
        }
    }
}

/** Breite der Platzhalter-Spalte, damit die Erklärungen bündig untereinander stehen. */
private val PLACEHOLDER_KEY_WIDTH = 150.dp

private val previewSaved = DEFAULT_MESSAGE_TEMPLATES

@ThemePreviews
@Composable
private fun TemplatePageChangedPreview() = PreviewThemeWrapper {
    val changed = previewSaved[0].copy(text = "Hallo {Vorname}!", attachCalendar = true)
    val draft = TemplateDraft(0, previewSaved[0], changed, isValid = true)
    TemplatePage(draft, MessageTemplatesUiState(previewSaved, draft, true, true), MessageTemplatesActions())
}

@ThemePreviews
@Composable
private fun TemplatePageNewPreview() = PreviewThemeWrapper {
    val template = MessageTemplate("Vorlage 4", "Hallo {Vorname}, ")
    val draft = TemplateDraft(null, template, template, isValid = true)
    TemplatePage(draft, MessageTemplatesUiState(previewSaved, draft, true, true), MessageTemplatesActions())
}

@ThemePreviews
@Composable
private fun TemplatePageErrorPreview() = PreviewThemeWrapper {
    val draft = TemplateDraft(2, previewSaved[2], previewSaved[2].copy(name = "Danke"), isValid = true)
    val state = MessageTemplatesUiState(previewSaved, draft, true, true, message = "offline", isError = true)
    TemplatePage(draft, state, MessageTemplatesActions())
}

@ThemePreviews
@Composable
private fun MessageTemplatesFormPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        MessageTemplatesForm(
            state = MessageTemplatesUiState(saved = previewSaved, canAddTemplate = true, canRemoveTemplate = true),
            actions = MessageTemplatesActions(),
        )
        MessageTemplatesForm(
            state = MessageTemplatesUiState(saved = previewSaved.take(1), message = "Gespeichert."),
            actions = MessageTemplatesActions(),
        )
        MessageTemplatesForm(
            state = MessageTemplatesUiState(saved = previewSaved, isSaving = true),
            actions = MessageTemplatesActions(),
        )
    }
}
