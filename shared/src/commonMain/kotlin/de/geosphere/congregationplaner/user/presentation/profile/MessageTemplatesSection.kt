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
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.icon.dragHandleIcon
import de.geosphere.congregationplaner.ui.list.ReorderableColumn
import de.geosphere.congregationplaner.ui.overlay.FormChanges
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import de.geosphere.congregationplaner.ui.overlay.rememberUnsavedForm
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
    rememberUnsavedForm(FormChanges(state.isDirty, state.canSave, viewModel::save))
    MessageTemplatesForm(
        state = state,
        actions = MessageTemplatesActions(
            onChange = { index, template -> viewModel.edit(MessageTemplateEdit.Change(index, template)) },
            onAdd = { viewModel.edit(MessageTemplateEdit.Add) },
            onRemove = { viewModel.edit(MessageTemplateEdit.Remove(it)) },
            onMakeDefault = { viewModel.edit(MessageTemplateEdit.MakeDefault(it)) },
            onMove = { from, to -> viewModel.edit(MessageTemplateEdit.Move(from, to)) },
            onSave = viewModel::save,
        ),
        modifier = modifier,
        scrollState = scrollState,
    )
}

/**
 * Callbacks der Vorlagen; [onChange], [onRemove] und [onMakeDefault] bekommen die Stelle in der Liste, [onMove] die
 * alte und die neue Stelle.
 */
internal data class MessageTemplatesActions(
    val onChange: (Int, MessageTemplate) -> Unit = { _, _ -> },
    val onAdd: () -> Unit = {},
    val onRemove: (Int) -> Unit = {},
    val onMakeDefault: (Int) -> Unit = {},
    val onMove: (Int, Int) -> Unit = { _, _ -> },
    val onSave: () -> Unit = {},
)

@Composable
private fun MessageTemplatesForm(
    state: MessageTemplatesUiState,
    actions: MessageTemplatesActions,
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
) {
    val enabled = !state.isSaving
    // Stelle der Vorlage, deren Seite offen ist; verschwindet die Stelle, ist die Seite zu.
    var openIndex by remember { mutableStateOf<Int?>(null) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("WhatsApp-Vorlagen", style = MaterialTheme.typography.titleMedium)
        Text(
            "Beim Wischen eines Termins nach links öffnet WhatsApp mit der Standardvorlage; langes Drücken zeigt " +
                "alle Vorlagen.",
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
            count = state.form.size,
            onMove = actions.onMove,
            scrollState = scrollState,
            enabled = enabled,
        ) { index, handle, _ ->
            TemplateRow(index, state.form[index], enabled, handle, onOpen = { openIndex = index })
        }
        if (state.canAdd) TextButton(onClick = actions.onAdd) { Text("Vorlage hinzufügen") }
        state.message?.let { message ->
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isError) MaterialTheme.colorScheme.error else NightColors.OnBackgroundMuted,
            )
        }
        PrimaryButton(
            text = if (state.isSaving) "Speichert …" else "Vorlagen speichern",
            onClick = actions.onSave,
            enabled = state.canSave,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    openIndex?.let { index ->
        state.form.getOrNull(index)?.let { template ->
            TemplatePage(index, template, enabled, state.canRemove, actions, onClose = { openIndex = null })
        }
    }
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

/** Eine Vorlage bearbeiten; „Als Standard“ und „Entfernen“ schließen die Seite, weil sich die Stelle ändert. */
@Composable
@Suppress("LongParameterList")
private fun TemplatePage(
    index: Int,
    template: MessageTemplate,
    enabled: Boolean,
    canRemove: Boolean,
    actions: MessageTemplatesActions,
    onClose: () -> Unit,
) {
    // Mit Cursor, damit Platzhalter dort eingefügt werden; Änderungen von außen (Kürzen) werden übernommen.
    var textValue by remember(index) { mutableStateOf(TextFieldValue(template.text, TextRange(template.text.length))) }
    textValue = textValue.syncedWith(template.text)
    SidePage(
        title = "Vorlage bearbeiten",
        onDismiss = onClose,
        enabled = enabled,
        actions = {
            if (canRemove) {
                PageCancelButton(text = "Entfernen", enabled = enabled, onClick = {
                    actions.onRemove(index)
                    onClose()
                })
            }
            Spacer(Modifier.weight(1f))
            if (index == 0) {
                Text("Standard", color = NightColors.Mint)
            } else {
                PageConfirmButton("Als Standard", enabled = enabled, onClick = {
                    actions.onMakeDefault(index)
                    onClose()
                })
            }
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileField(template.name, "Name", enabled, { actions.onChange(index, template.copy(name = it)) })
            OutlinedTextField(
                value = textValue,
                onValueChange = {
                    textValue = it
                    actions.onChange(index, template.copy(text = it.text))
                },
                label = { Text("Text") },
                enabled = enabled,
                minLines = 6,
                modifier = Modifier.fillMaxWidth(),
            )
            Text("Platzhalter (antippen zum Einfügen)", style = MaterialTheme.typography.titleSmall)
            MessagePlaceholder.entries.forEach { placeholder ->
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = enabled) {
                        textValue = textValue.withPlaceholder(placeholder.key)
                        actions.onChange(index, template.copy(text = textValue.text))
                    }.padding(vertical = 4.dp),
                ) {
                    Text(placeholder.key, color = NightColors.Mint, modifier = Modifier.width(PLACEHOLDER_KEY_WIDTH))
                    Text(placeholder.description, color = NightColors.OnBackgroundMuted)
                }
            }
        }
    }
}

/** Breite der Platzhalter-Spalte, damit die Erklärungen bündig untereinander stehen. */
private val PLACEHOLDER_KEY_WIDTH = 150.dp

@ThemePreviews
@Composable
private fun TemplatePagePreview() = PreviewThemeWrapper {
    TemplatePage(1, DEFAULT_MESSAGE_TEMPLATES[0], true, true, MessageTemplatesActions(), onClose = {})
}

@ThemePreviews
@Composable
private fun MessageTemplatesFormPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
        MessageTemplatesForm(
            state = MessageTemplatesUiState(
                form = DEFAULT_MESSAGE_TEMPLATES.take(2),
                saved = DEFAULT_MESSAGE_TEMPLATES,
            ),
            actions = MessageTemplatesActions(),
        )
        MessageTemplatesForm(
            state = MessageTemplatesUiState(
                form = DEFAULT_MESSAGE_TEMPLATES.take(1),
                saved = DEFAULT_MESSAGE_TEMPLATES.take(1),
                message = "Gespeichert.",
            ),
            actions = MessageTemplatesActions(),
        )
        MessageTemplatesForm(
            state = MessageTemplatesUiState(
                form = DEFAULT_MESSAGE_TEMPLATES.take(2),
                saved = DEFAULT_MESSAGE_TEMPLATES,
                isSaving = true,
            ),
            actions = MessageTemplatesActions(),
        )
    }
}
