package de.geosphere.congregationplaner.talk.presentation.reference

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.presentation.common.TalkPauseActions
import de.geosphere.congregationplaner.talk.presentation.common.TalkPauseEditor
import de.geosphere.congregationplaner.talk.presentation.common.TalkPausePage
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.field.AppSwitch
import de.geosphere.congregationplaner.ui.list.SelectableListCard
import kotlinx.datetime.LocalDate

/** A card of the country list with the switch of the country pause; the period opens the "pause" page. */
@Composable
@Suppress("LongParameterList")
internal fun CatalogTalkCard(
    line: CatalogTalkLine,
    paused: Boolean,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    onDelete: () -> Unit,
    onSwitch: (on: Boolean) -> Unit,
    onOpenPause: () -> Unit,
) {
    SelectableListCard(
        selected = selected,
        onSelect = onSelect,
        onDelete = onDelete,
        actionsEnabled = enabled,
        canDelete = true,
        topAction = { AppSwitch(checked = !paused, onCheckedChange = onSwitch, enabled = enabled) },
    ) {
        Text(line.title, style = MaterialTheme.typography.titleMedium)
        if (line.unavailable) Text("nicht verfügbar", color = MaterialTheme.colorScheme.error)
        line.pauseText?.let { text ->
            Text(
                text.resolve(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.clickable(enabled = enabled, onClick = onOpenPause),
            )
        }
    }
}

@ThemePreviews
@Composable
private fun CatalogTalkCardPreview() = PreviewThemeWrapper {
    val today = LocalDate(2027, 2, 7)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Talk(12, "Gottes Wort ist lebendig"),
            Talk(13, "Wie man echtes Glück findet").copy(pause = TalkPause(to = LocalDate(2027, 5, 31))),
            Talk(14, "Was die Bibel über Frieden sagt").copy(pause = TalkPause()),
            Talk(15, listOf(TalkVersion("Ein zurückgezogener Vortrag", validTo = LocalDate(2020, 1, 1)))),
        ).forEach { talk ->
            CatalogTalkCard(
                line = catalogTalkLine(talk, today),
                paused = talk.pause != null,
                selected = talk.number == 12,
                enabled = true,
                onSelect = {},
                onDelete = {},
                onSwitch = {},
                onOpenPause = {},
            )
        }
    }
}

@ThemePreviews
@Composable
private fun TalkCatalogPausePagePreview() = PreviewThemeWrapper {
    TalkPausePage(
        editor = TalkPauseEditor(13, from = null, to = LocalDate(2027, 5, 31)),
        today = LocalDate(2027, 2, 7),
        actions = TalkPauseActions(),
    )
}
