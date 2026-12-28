package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_adopt_count
import congregationplaner.shared.generated.resources.member_adopt_hint
import congregationplaner.shared.generated.resources.member_adopt_speakers
import congregationplaner.shared.generated.resources.member_adopting
import congregationplaner.shared.generated.resources.member_directory_empty
import congregationplaner.shared.generated.resources.member_filter_all
import congregationplaner.shared.generated.resources.member_filter_all_congregations
import congregationplaner.shared.generated.resources.member_filter_congregation
import congregationplaner.shared.generated.resources.member_link
import congregationplaner.shared.generated.resources.member_link_hint
import congregationplaner.shared.generated.resources.member_link_person
import congregationplaner.shared.generated.resources.member_linking
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import org.jetbrains.compose.resources.stringResource

/** Multiple selection of the speakers from the directory who become members of the own congregation. */
@Composable
internal fun AdoptSpeakersDialog(
    dialog: AdoptSpeakersDialogState,
    onToggle: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onFilter: (String?) -> Unit = {},
) {
    TransferPage(
        title = stringResource(Res.string.member_adopt_speakers),
        hint = stringResource(Res.string.member_adopt_hint),
        isWorking = dialog.isWorking,
        canConfirm = dialog.canConfirm,
        confirmText = if (dialog.isWorking) {
            stringResource(Res.string.member_adopting)
        } else {
            stringResource(Res.string.member_adopt_count, dialog.selected.size)
        },
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    ) {
        if (dialog.congregations.size > 1) {
            CongregationFilter(dialog, onFilter)
        }
        when {
            dialog.isLoading -> CircularProgressIndicator()
            dialog.speakers.isEmpty() -> Text(stringResource(Res.string.member_directory_empty))
            else -> LazyColumn(Modifier.weight(1f)) {
                items(dialog.visibleSpeakers, key = { it.id }) { speaker ->
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = !dialog.isWorking) { onToggle(speaker.id) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = speaker.id in dialog.selected,
                            onCheckedChange = { onToggle(speaker.id) },
                            enabled = !dialog.isWorking,
                        )
                        Column {
                            Text(speaker.name)
                            Text(speaker.congregation, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
    }
}

/** Shared page of the takeovers: hint, selection, "cancel" and confirm; locked while working. */
@Composable
@Suppress("LongParameterList")
private fun TransferPage(
    title: String,
    hint: String,
    isWorking: Boolean,
    canConfirm: Boolean,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    SidePage(
        title = title,
        onDismiss = onDismiss,
        enabled = !isWorking,
        actions = {
            PageCancelButton(onClick = onDismiss, enabled = !isWorking)
            PageConfirmButton(confirmText, onClick = onConfirm, enabled = canConfirm)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(hint, style = MaterialTheme.typography.bodySmall)
            content()
        }
    }
}

/** Selection "all congregations" or one congregation of the directory. */
@Composable
private fun CongregationFilter(dialog: AdoptSpeakersDialogState, onFilter: (String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = !dialog.isWorking) {
            val chosen = dialog.congregationFilter ?: stringResource(Res.string.member_filter_all)
            Text(stringResource(Res.string.member_filter_congregation, chosen) + " ▾")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (listOf<String?>(null) + dialog.congregations).forEach { congregation ->
                DropdownMenuItem(
                    text = { Text(congregation ?: stringResource(Res.string.member_filter_all_congregations)) },
                    onClick = {
                        expanded = false
                        onFilter(congregation)
                    },
                )
            }
        }
    }
}

/** Selection of the person without account whose data and slots move to the account. */
@Composable
internal fun LinkAccountDialog(
    dialog: LinkAccountDialogState,
    candidates: List<AppUser>,
    onSelect: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TransferPage(
        title = stringResource(Res.string.member_link_person),
        hint = stringResource(Res.string.member_link_hint, dialog.account.label),
        isWorking = dialog.isWorking,
        canConfirm = dialog.canConfirm,
        confirmText = if (dialog.isWorking) {
            stringResource(Res.string.member_linking)
        } else {
            stringResource(Res.string.member_link)
        },
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    ) {
        LazyColumn(Modifier.weight(1f)) {
            items(candidates, key = { it.uid }) { person ->
                Row(
                    Modifier.fillMaxWidth().clickable(enabled = !dialog.isWorking) { onSelect(person.uid) },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RadioButton(
                        selected = person.uid == dialog.selectedPersonId,
                        onClick = { onSelect(person.uid) },
                        enabled = !dialog.isWorking,
                    )
                    Text(person.label)
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun AdoptSpeakersDialogPreview() = PreviewThemeWrapper {
    AdoptSpeakersDialog(
        dialog = AdoptSpeakersDialogState(
            speakers = listOf(SpeakerChoice("1", "Berg, Lea", "Musterstadt"), SpeakerChoice("2", "Kern, Tom", "Nord")),
            selected = setOf("1"),
            isLoading = false,
        ),
        onToggle = {},
        onConfirm = {},
        onDismiss = {},
    )
}

@ThemePreviews
@Composable
private fun AdoptSpeakersDialogFilteredPreview() = PreviewThemeWrapper {
    AdoptSpeakersDialog(
        dialog = AdoptSpeakersDialogState(
            speakers = listOf(SpeakerChoice("1", "Berg, Lea", "Musterstadt"), SpeakerChoice("2", "Kern, Tom", "Nord")),
            isLoading = false,
            congregationFilter = "Nord",
        ),
        onToggle = {},
        onConfirm = {},
        onDismiss = {},
    )
}

@ThemePreviews
@Composable
private fun AdoptSpeakersDialogLoadingPreview() = PreviewThemeWrapper {
    AdoptSpeakersDialog(dialog = AdoptSpeakersDialogState(), onToggle = {}, onConfirm = {}, onDismiss = {})
}

@ThemePreviews
@Composable
private fun LinkAccountDialogPreview() = PreviewThemeWrapper {
    LinkAccountDialog(
        dialog = LinkAccountDialogState(AppUser(uid = "a", email = "max@example.com"), selectedPersonId = "p1"),
        candidates = listOf(
            AppUser(uid = "p1", hasAccount = false, profile = MemberProfile(lastName = "Muster", firstName = "Max")),
            AppUser(uid = "p2", hasAccount = false, profile = MemberProfile(lastName = "Kind", firstName = "Lena")),
        ),
        onSelect = {},
        onConfirm = {},
        onDismiss = {},
    )
}
