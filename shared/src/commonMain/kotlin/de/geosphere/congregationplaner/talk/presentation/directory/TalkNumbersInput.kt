package de.geosphere.congregationplaner.talk.presentation.directory

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.presentation.common.rememberToday
import de.geosphere.congregationplaner.talk.presentation.picker.label
import de.geosphere.congregationplaner.talk.presentation.picker.matching
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import kotlinx.datetime.LocalDate

/**
 * Die Vortragsnummern eines Redners: eintippen, aus der Vortragsliste wählen oder aufsteigend sortieren; darunter die
 * Titel zu den Nummern (Redner im Verzeichnis und Mitglieder, CP-215).
 */
@Composable
internal fun TalkNumbersInput(
    text: String,
    talks: List<Talk>,
    onTextChange: (String) -> Unit,
    enabled: Boolean = true,
) {
    var picking by remember { mutableStateOf(false) }
    OutlinedTextField(
        value = text,
        onValueChange = onTextChange,
        label = { Text("Vorträge (Nummern)") },
        supportingText = { Text("Nummern aus der Vortragsliste, z. B. 12, 45, 101") },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { picking = true }, enabled = enabled && talks.isNotEmpty()) {
            Text("Aus Vortragsliste wählen")
        }
        OutlinedButton(onClick = { onTextChange(sortedTalkText(text)) }, enabled = enabled) {
            Text("Aufsteigend sortieren")
        }
    }
    val today = rememberToday()
    TalkTitleLines(talkTitleLines(text, talks, today))
    if (picking) {
        TalkNumbersDialog(
            talks = talks,
            today = today,
            initial = talkNumbersIn(text).toSet(),
            onConfirm = {
                onTextChange(withTalkSelection(text, it, talks, today))
                picking = false
            },
            onDismiss = { picking = false },
        )
    }
}

/** Mehrfachauswahl aus den heute verfügbaren Vorträgen mit Suche nach Nummer oder Titel. */
@Composable
private fun TalkNumbersDialog(
    talks: List<Talk>,
    today: LocalDate,
    initial: Set<Int>,
    onConfirm: (Set<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var selected by remember { mutableStateOf(initial) }
    val matches = remember(talks, query, today) { talks.matching(query, today) }
    SidePage(
        title = "Vorträge wählen",
        onDismiss = onDismiss,
        actions = {
            PageCancelButton(onClick = onDismiss)
            PageConfirmButton("Übernehmen", onClick = { onConfirm(selected) })
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Nummer oder Titel suchen") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            LazyColumn(modifier = Modifier.weight(1f)) {
                if (matches.isEmpty()) item { Text("Kein passender Vortrag gefunden.") }
                items(matches, key = { it.number }) { talk ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().clickable { selected = selected.toggled(talk.number) },
                    ) {
                        Checkbox(checked = talk.number in selected, onCheckedChange = null)
                        Text(talk.label(today))
                    }
                }
            }
        }
    }
}

private val previewTalks = listOf(Talk(12, "Der Weg zum Glück"), Talk(45, "Gottes Wort ist lebendig"))

@ThemePreviews
@Composable
private fun TalkNumbersInputPreview() = PreviewThemeWrapper {
    Column {
        TalkNumbersInput("45, 12, 999", previewTalks, {})
        TalkNumbersInput("12", previewTalks, {}, enabled = false)
        TalkNumbersInput("", emptyList(), {})
    }
}

@ThemePreviews
@Composable
private fun TalkNumbersDialogPreview() = PreviewThemeWrapper {
    TalkNumbersDialog(previewTalks, LocalDate(2026, 12, 6), setOf(12), {}, {})
}
