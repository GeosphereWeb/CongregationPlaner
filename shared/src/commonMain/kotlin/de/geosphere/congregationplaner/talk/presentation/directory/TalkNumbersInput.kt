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
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_choose_from_list
import congregationplaner.shared.generated.resources.directory_choose_talks
import congregationplaner.shared.generated.resources.directory_no_talk
import congregationplaner.shared.generated.resources.directory_sort_ascending
import congregationplaner.shared.generated.resources.directory_talk_numbers
import congregationplaner.shared.generated.resources.directory_talk_numbers_hint
import congregationplaner.shared.generated.resources.picker_search_talk
import congregationplaner.shared.generated.resources.planning_apply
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
import org.jetbrains.compose.resources.stringResource

/**
 * The talk numbers of a speaker: type them, choose from the talk list or sort ascending; below the titles for the
 * numbers (speakers in the directory and members, CP-215).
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
        label = { Text(stringResource(Res.string.directory_talk_numbers)) },
        supportingText = { Text(stringResource(Res.string.directory_talk_numbers_hint)) },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth(),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { picking = true }, enabled = enabled && talks.isNotEmpty()) {
            Text(stringResource(Res.string.directory_choose_from_list))
        }
        OutlinedButton(onClick = { onTextChange(sortedTalkText(text)) }, enabled = enabled) {
            Text(stringResource(Res.string.directory_sort_ascending))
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

/** Multiple selection from the talks available today with search by number or title. */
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
        title = stringResource(Res.string.directory_choose_talks),
        onDismiss = onDismiss,
        actions = {
            PageCancelButton(onClick = onDismiss)
            PageConfirmButton(stringResource(Res.string.planning_apply), onClick = { onConfirm(selected) })
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(stringResource(Res.string.picker_search_talk)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            val noMatch = stringResource(Res.string.directory_no_talk)
            LazyColumn(modifier = Modifier.weight(1f)) {
                if (matches.isEmpty()) item { Text(noMatch) }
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
