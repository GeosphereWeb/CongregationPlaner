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
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile

/** Mehrfachauswahl der Redner aus dem Verzeichnis, die Mitglieder der eigenen Versammlung werden. */
@Composable
internal fun AdoptSpeakersDialog(
    dialog: AdoptSpeakersDialogState,
    onToggle: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    onFilter: (String?) -> Unit = {},
) {
    TransferPage(
        title = "Redner als Mitglieder übernehmen",
        hint = "Die gewählten Redner werden Personen ohne Konto in deiner Versammlung; ihre geplanten Termine " +
            "zeigen danach auf sie, und sie verschwinden aus dem Rednerverzeichnis.",
        isWorking = dialog.isWorking,
        canConfirm = dialog.canConfirm,
        confirmText = if (dialog.isWorking) "Übernimmt …" else "Übernehmen (${dialog.selected.size})",
        onConfirm = onConfirm,
        onDismiss = onDismiss,
    ) {
        if (dialog.congregations.size > 1) {
            CongregationFilter(dialog, onFilter)
        }
        when {
            dialog.isLoading -> CircularProgressIndicator()
            dialog.speakers.isEmpty() -> Text("Das Rednerverzeichnis ist leer.")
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

/** Gemeinsame Seite der Übernahmen: Hinweis, Auswahl, „Abbrechen“ und Bestätigen; während der Arbeit gesperrt. */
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

/** Auswahl „Alle Versammlungen“ oder eine Versammlung des Verzeichnisses. */
@Composable
private fun CongregationFilter(dialog: AdoptSpeakersDialogState, onFilter: (String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { expanded = true }, enabled = !dialog.isWorking) {
            Text("Versammlung: ${dialog.congregationFilter ?: "Alle"} ▾")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            (listOf<String?>(null) + dialog.congregations).forEach { congregation ->
                DropdownMenuItem(
                    text = { Text(congregation ?: "Alle Versammlungen") },
                    onClick = {
                        expanded = false
                        onFilter(congregation)
                    },
                )
            }
        }
    }
}

/** Auswahl der Person ohne Konto, deren Angaben und Termine auf das Konto übergehen. */
@Composable
internal fun LinkAccountDialog(
    dialog: LinkAccountDialogState,
    candidates: List<AppUser>,
    onSelect: (String) -> Unit,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    TransferPage(
        title = "Mit Person ohne Konto verknüpfen",
        hint = "Die Angaben der gewählten Person gehen auf das Konto ${dialog.account.label} über, ihre Termine " +
            "zeigen danach auf das Konto, und die Person ohne Konto wird entfernt.",
        isWorking = dialog.isWorking,
        canConfirm = dialog.canConfirm,
        confirmText = if (dialog.isWorking) "Verknüpft …" else "Verknüpfen",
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
