package de.geosphere.congregationplaner.notice.presentation

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_title_field
import congregationplaner.shared.generated.resources.name
import congregationplaner.shared.generated.resources.notice_add_graphic
import congregationplaner.shared.generated.resources.notice_color_anthracite
import congregationplaner.shared.generated.resources.notice_color_blue
import congregationplaner.shared.generated.resources.notice_color_bordeaux
import congregationplaner.shared.generated.resources.notice_color_green
import congregationplaner.shared.generated.resources.notice_color_petrol
import congregationplaner.shared.generated.resources.notice_color_set
import congregationplaner.shared.generated.resources.notice_default
import congregationplaner.shared.generated.resources.notice_delete_graphic
import congregationplaner.shared.generated.resources.notice_delete_graphic_text
import congregationplaner.shared.generated.resources.notice_graphics
import congregationplaner.shared.generated.resources.notice_make_default
import congregationplaner.shared.generated.resources.notice_rename
import congregationplaner.shared.generated.resources.notice_rename_graphic
import congregationplaner.shared.generated.resources.notice_settings
import congregationplaner.shared.generated.resources.planning_delete
import congregationplaner.shared.generated.resources.save
import de.geosphere.congregationplaner.notice.domain.model.NoticeColorSet
import de.geosphere.congregationplaner.notice.domain.model.NoticeImage
import de.geosphere.congregationplaner.notice.domain.model.TalkNoticeSettings
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.ui.field.FormTextField
import de.geosphere.congregationplaner.ui.icon.deleteIcon
import de.geosphere.congregationplaner.ui.icon.editIcon
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import de.geosphere.congregationplaner.ui.overlay.rememberUnsavedForm
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

/** "Settings of the congregation": title, color set and graphics of the notice. */
@Composable
internal fun TalkNoticeSettingsContent(state: TalkNoticeUiState, actions: TalkNoticeActions) {
    var renaming by remember { mutableStateOf<NoticeImage?>(null) }
    rememberUnsavedForm(state.isTitleDirty)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.notice_settings), style = MaterialTheme.typography.titleSmall)
        FormTextField(
            stringResource(Res.string.catalog_title_field),
            state.titleDraft,
            !state.isBusy,
            actions.onEditTitle,
        )
        SecondaryButton(stringResource(Res.string.save), actions.onSaveTitle, enabled = !state.isBusy, outlined = false)
        Text(stringResource(Res.string.notice_color_set), style = MaterialTheme.typography.bodyMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NoticeColorSet.entries.forEach { set ->
                AppFilterChip(
                    selected = state.settings.colorSet == set,
                    onClick = { actions.onChooseColorSet(set) },
                    enabled = !state.isBusy,
                    label = { Text(stringResource(set.labelRes)) },
                    leadingIcon = { Swatch(set) },
                )
            }
        }
        GraphicsList(state, actions) { renaming = it }
    }
    renaming?.let { image ->
        var name by remember(image.id) { mutableStateOf(image.name) }
        RenameImageDialog(
            name = name,
            onNameChange = { name = it },
            canConfirm = actions.isValidImageName(name),
            isDirty = name != image.name,
            onConfirm = {
                actions.onRenameImage(image.id, name)
                renaming = null
            },
            onDismiss = { renaming = null },
        )
    }
    state.pendingDeleteImage?.let { image ->
        ConfirmBar(
            title = stringResource(Res.string.notice_delete_graphic),
            message = stringResource(Res.string.notice_delete_graphic_text, image.name),
            confirmText = stringResource(Res.string.planning_delete),
            onConfirm = actions.onConfirmDeleteImage,
            onDismiss = { actions.onRequestDeleteImage(null) },
            isDangerous = true,
        )
    }
}

@Composable
private fun ColumnScope.GraphicsList(
    state: TalkNoticeUiState,
    actions: TalkNoticeActions,
    onRename: (NoticeImage) -> Unit,
) {
    Text(stringResource(Res.string.notice_graphics), style = MaterialTheme.typography.bodyMedium)
    state.images.forEach { image ->
        ImageRow(image, image.id == state.settings.defaultImageId, !state.isBusy, actions) { onRename(image) }
    }
    PrimaryButton(
        stringResource(Res.string.notice_add_graphic),
        actions.onAddImage,
        Modifier.fillMaxWidth(),
        enabled = state.canAddImage,
    )
}

private val NoticeColorSet.labelRes: StringResource
    get() = when (this) {
        NoticeColorSet.BLUE -> Res.string.notice_color_blue
        NoticeColorSet.GREEN -> Res.string.notice_color_green
        NoticeColorSet.BORDEAUX -> Res.string.notice_color_bordeaux
        NoticeColorSet.ANTHRACITE -> Res.string.notice_color_anthracite
        NoticeColorSet.PETROL -> Res.string.notice_color_petrol
    }

@Composable
private fun Swatch(set: NoticeColorSet) {
    Row {
        Box(Modifier.size(14.dp).clip(CircleShape).background(Color(set.primary)))
        Box(Modifier.size(14.dp).clip(CircleShape).background(Color(set.stripe)))
    }
}

@Composable
private fun ImageRow(
    image: NoticeImage,
    isDefault: Boolean,
    enabled: Boolean,
    actions: TalkNoticeActions,
    onRename: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Thumbnail(image)
        Column(Modifier.weight(1f)) {
            Text(image.name, style = MaterialTheme.typography.bodyMedium)
            if (isDefault) {
                Text(
                    stringResource(Res.string.notice_default),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                TextButton(onClick = {
                    actions.onMakeDefault(image.id)
                }, enabled = enabled) { Text(stringResource(Res.string.notice_make_default)) }
            }
        }
        IconButton(onClick = onRename, enabled = enabled, modifier = Modifier.size(40.dp)) {
            Icon(editIcon, contentDescription = stringResource(Res.string.notice_rename), tint = NightColors.Lavender)
        }
        IconButton(
            onClick = { actions.onRequestDeleteImage(image) },
            enabled = enabled,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(deleteIcon, contentDescription = stringResource(Res.string.planning_delete), tint = NightColors.Coral)
        }
    }
}

/** A 40 dp preview of the PNG; an undecodable file leaves the box empty (name only). */
@Composable
private fun Thumbnail(image: NoticeImage) {
    val bitmap = remember(image.id) { runCatching { image.png.decodeToImageBitmap() }.getOrNull() }
    Box(Modifier.size(40.dp)) {
        bitmap?.let {
            Image(it, contentDescription = image.name, modifier = Modifier.size(40.dp), contentScale = ContentScale.Fit)
        }
    }
}

@Composable
internal fun RenameImageDialog(
    name: String,
    onNameChange: (String) -> Unit,
    canConfirm: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    isDirty: Boolean = false,
) {
    SidePage(
        title = stringResource(Res.string.notice_rename_graphic),
        onDismiss = onDismiss,
        hasUnsavedChanges = isDirty,
        actions = {
            PageCancelButton(onClick = onDismiss)
            PageConfirmButton(stringResource(Res.string.save), onClick = onConfirm, enabled = canConfirm)
        },
    ) {
        FormTextField(stringResource(Res.string.name), name, onValueChange = onNameChange)
    }
}

@ThemePreviews
@Composable
private fun RenameImageDialogPreview() = PreviewThemeWrapper {
    Column {
        RenameImageDialog("Saal", {}, canConfirm = true, onConfirm = {}, onDismiss = {})
        RenameImageDialog("", {}, canConfirm = false, onConfirm = {}, onDismiss = {})
    }
}

@ThemePreviews
@Composable
private fun TalkNoticeSettingsContentPreview() = PreviewThemeWrapper {
    Column {
        TalkNoticeSettingsContent(
            TalkNoticeUiState(
                settings = TalkNoticeSettings(defaultImageId = "a"),
                images = listOf(NoticeImage("a", "Saal", byteArrayOf(1)), NoticeImage("b", "Logo", byteArrayOf(2))),
            ),
            TalkNoticeActions(),
        )
    }
}
