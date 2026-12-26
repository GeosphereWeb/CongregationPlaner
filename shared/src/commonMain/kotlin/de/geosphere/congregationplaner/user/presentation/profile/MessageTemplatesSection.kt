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
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.name
import congregationplaner.shared.generated.resources.placeholders_hide
import congregationplaner.shared.generated.resources.placeholders_insert
import congregationplaner.shared.generated.resources.placeholders_show
import congregationplaner.shared.generated.resources.raw_text
import congregationplaner.shared.generated.resources.remove
import congregationplaner.shared.generated.resources.save
import congregationplaner.shared.generated.resources.saved
import congregationplaner.shared.generated.resources.saving
import congregationplaner.shared.generated.resources.template_add
import congregationplaner.shared.generated.resources.template_attach_calendar
import congregationplaner.shared.generated.resources.template_calendar_hint
import congregationplaner.shared.generated.resources.template_default
import congregationplaner.shared.generated.resources.template_edit
import congregationplaner.shared.generated.resources.template_make_default
import congregationplaner.shared.generated.resources.template_move
import congregationplaner.shared.generated.resources.template_new
import congregationplaner.shared.generated.resources.template_remove_message
import congregationplaner.shared.generated.resources.template_remove_title
import congregationplaner.shared.generated.resources.template_text
import congregationplaner.shared.generated.resources.templates_intro
import congregationplaner.shared.generated.resources.templates_title
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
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
import org.jetbrains.compose.resources.stringResource

/** "WhatsApp templates" under "settings"; only for members with their own account in a congregation. */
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
 * Callbacks of the templates; [onOpen], [onRemove] and [onMakeDefault] get the position in the list, [onMove] the old
 * and the new position. Everything except [onEditDraft] and [onCloseDraft] saves immediately.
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
internal fun MessageTemplatesForm(
    state: MessageTemplatesUiState,
    actions: MessageTemplatesActions,
    modifier: Modifier = Modifier,
    scrollState: ScrollState? = null,
) {
    val enabled = !state.isSaving
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(Res.string.templates_title), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(Res.string.templates_intro),
            style = MaterialTheme.typography.bodySmall,
            color = NightColors.OnBackgroundMuted,
        )
        // The long placeholder list stays folded; the template page offers the placeholders for insertion anyway.
        var showPlaceholders by remember { mutableStateOf(false) }
        TextButton(onClick = { showPlaceholders = !showPlaceholders }) {
            Text(stringResource(if (showPlaceholders) Res.string.placeholders_hide else Res.string.placeholders_show))
        }
        if (showPlaceholders) {
            Text(
                placeholderHelpText(MessagePlaceholder.entries.map { stringResource(it.description) }),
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
        if (state.canAdd) TextButton(onClick = actions.onAdd) { Text(stringResource(Res.string.template_add)) }
        // Errors of an open page show on the page itself.
        state.message?.takeIf { state.draft == null }?.let { message ->
            Text(
                message.resolve(),
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.isError) MaterialTheme.colorScheme.error else NightColors.OnBackgroundMuted,
            )
        }
    }
    state.draft?.let { draft -> TemplatePage(draft, state, actions) }
}

/** A template as a compact row so that many are visible while dragging; a tap opens [TemplatePage]. */
@Composable
private fun TemplateRow(index: Int, template: MessageTemplate, enabled: Boolean, handle: Modifier, onOpen: () -> Unit) {
    Card(onClick = onOpen, enabled = enabled, colors = nightCardColors()) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                dragHandleIcon,
                contentDescription = stringResource(Res.string.template_move),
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
                        Text(
                            stringResource(Res.string.template_default),
                            color = NightColors.Mint,
                            modifier = Modifier.padding(start = 8.dp),
                        )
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

/** Edit a template; "save", "set as default" and "remove" save immediately and close the page. */
@Composable
internal fun TemplatePage(draft: TemplateDraft, state: MessageTemplatesUiState, actions: MessageTemplatesActions) {
    val enabled = !state.isSaving
    var confirmRemove by remember { mutableStateOf(false) }
    SidePage(
        title = stringResource(if (draft.isNew) Res.string.template_new else Res.string.template_edit),
        onDismiss = actions.onCloseDraft,
        enabled = enabled,
        errorMessage = state.message?.takeIf { state.isError }?.resolve(),
        hasUnsavedChanges = draft.isDirty,
        actions = {
            val index = draft.index
            if (index != null && state.canRemove) {
                PageCancelButton(
                    text = stringResource(Res.string.remove),
                    enabled = enabled,
                    onClick = { confirmRemove = true },
                )
            }
            Spacer(Modifier.weight(1f))
            if (index != null && draft.canMakeDefault) {
                PageCancelButton(
                    text = stringResource(Res.string.template_make_default),
                    enabled = enabled,
                    onClick = { actions.onMakeDefault(index) },
                )
            }
            PageConfirmButton(
                stringResource(if (state.isSaving) Res.string.saving else Res.string.save),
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
            title = stringResource(Res.string.template_remove_title),
            message = stringResource(Res.string.template_remove_message, draft.original.name),
            onConfirm = {
                confirmRemove = false
                actions.onRemove(index)
            },
            onDismiss = { confirmRemove = false },
            confirmText = stringResource(Res.string.remove),
            isDangerous = true,
            enabled = enabled,
        )
    }
}

/** Name, text with placeholders to insert and the switch for the calendar entry. */
@Composable
private fun TemplateFields(draft: TemplateDraft, enabled: Boolean, onEdit: (MessageTemplate) -> Unit) {
    val template = draft.template
    // With cursor so that placeholders are inserted there; changes from outside (cutting) are taken over.
    var textValue by remember(draft.index) {
        mutableStateOf(TextFieldValue(template.text, TextRange(template.text.length)))
    }
    textValue = textValue.syncedWith(template.text)
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (draft.index == 0) Text(stringResource(Res.string.template_default), color = NightColors.Mint)
        ProfileField(template.name, stringResource(Res.string.name), enabled, { onEdit(template.copy(name = it)) })
        OutlinedTextField(
            value = textValue,
            onValueChange = {
                textValue = it
                onEdit(template.copy(text = it.text))
            },
            label = { Text(stringResource(Res.string.template_text)) },
            enabled = enabled,
            minLines = 6,
            modifier = Modifier.fillMaxWidth(),
        )
        SwitchRow(stringResource(Res.string.template_attach_calendar), template.attachCalendar, enabled) {
            onEdit(template.copy(attachCalendar = it))
        }
        Text(
            stringResource(Res.string.template_calendar_hint),
            style = MaterialTheme.typography.bodySmall,
            color = NightColors.OnBackgroundMuted,
        )
        Text(stringResource(Res.string.placeholders_insert), style = MaterialTheme.typography.titleSmall)
        MessagePlaceholder.entries.forEach { placeholder ->
            Row(
                Modifier.fillMaxWidth().clickable(enabled = enabled) {
                    textValue = textValue.withPlaceholder(placeholder.key)
                    onEdit(template.copy(text = textValue.text))
                }.padding(vertical = 4.dp),
            ) {
                Text(placeholder.key, color = NightColors.Mint, modifier = Modifier.width(PLACEHOLDER_KEY_WIDTH))
                Text(stringResource(placeholder.description), color = NightColors.OnBackgroundMuted)
            }
        }
    }
}

/** Width of the placeholder column so that the explanations line up. */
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
    val message = UiText(Res.string.raw_text, listOf("offline"))
    val state = MessageTemplatesUiState(previewSaved, draft, true, true, message = message, isError = true)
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
            state = MessageTemplatesUiState(saved = previewSaved.take(1), message = UiText(Res.string.saved)),
            actions = MessageTemplatesActions(),
        )
        MessageTemplatesForm(
            state = MessageTemplatesUiState(saved = previewSaved, isSaving = true),
            actions = MessageTemplatesActions(),
        )
    }
}
