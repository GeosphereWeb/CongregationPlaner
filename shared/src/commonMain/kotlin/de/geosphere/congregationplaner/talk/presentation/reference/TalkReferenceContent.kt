package de.geosphere.congregationplaner.talk.presentation.reference

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_choose_country
import congregationplaner.shared.generated.resources.catalog_create_event
import congregationplaner.shared.generated.resources.catalog_create_talk
import congregationplaner.shared.generated.resources.catalog_delete_event_title
import congregationplaner.shared.generated.resources.catalog_delete_message
import congregationplaner.shared.generated.resources.catalog_delete_talk_title
import congregationplaner.shared.generated.resources.catalog_edit_event
import congregationplaner.shared.generated.resources.catalog_edit_talk
import congregationplaner.shared.generated.resources.catalog_empty
import congregationplaner.shared.generated.resources.catalog_empty_events
import congregationplaner.shared.generated.resources.catalog_new_event
import congregationplaner.shared.generated.resources.catalog_new_talk
import congregationplaner.shared.generated.resources.catalog_number
import congregationplaner.shared.generated.resources.catalog_number_fixed
import congregationplaner.shared.generated.resources.catalog_select_event
import congregationplaner.shared.generated.resources.catalog_select_talk
import congregationplaner.shared.generated.resources.close
import congregationplaner.shared.generated.resources.import_source_week_events
import congregationplaner.shared.generated.resources.name
import congregationplaner.shared.generated.resources.planning_talk
import congregationplaner.shared.generated.resources.planning_talk_cancelled
import congregationplaner.shared.generated.resources.planning_week_event
import congregationplaner.shared.generated.resources.section_congregation_talks_tab
import de.geosphere.congregationplaner.organization.domain.model.CountryOption
import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.organization.presentation.country.CountryChoiceState
import de.geosphere.congregationplaner.organization.presentation.country.CountryPicker
import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.presentation.components.rememberListDetailNavigation
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
import de.geosphere.congregationplaner.talk.domain.usecase.TalkVersionEdit
import de.geosphere.congregationplaner.talk.presentation.common.TalkPauseActions
import de.geosphere.congregationplaner.talk.presentation.common.TalkPausePage
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightCardColors
import de.geosphere.congregationplaner.ui.appbar.NightTabRow
import de.geosphere.congregationplaner.ui.button.AddFab
import de.geosphere.congregationplaner.ui.button.FabClearance
import de.geosphere.congregationplaner.ui.button.SpeedDialFabEdgePadding
import de.geosphere.congregationplaner.ui.common.EmptyState
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.common.LoadingState
import de.geosphere.congregationplaner.ui.common.NoPermissionState
import de.geosphere.congregationplaner.ui.field.AppSwitch
import de.geosphere.congregationplaner.ui.form.EditorBottomBar
import de.geosphere.congregationplaner.ui.list.SelectableListCard
import de.geosphere.congregationplaner.ui.overlay.rememberFormLeave
import de.geosphere.congregationplaner.ui.pane.DetailPane
import de.geosphere.congregationplaner.ui.pane.DetailPlaceholder
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/** Callbacks of the maintenance UI; bundled so that the composables keep manageable signatures. */
internal data class TalkCatalogActions(
    val onNew: () -> Unit = {},
    val onEdit: (Talk) -> Unit = {},
    val onEditorChange: (TalkEditorState) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: (Talk) -> Unit = {},
    val onCancel: () -> Unit = {},
    val onDismissError: () -> Unit = {},
    val onVersionEdit: (TalkVersionEdit) -> Unit = {},
    /** Switch of the country pause: on = no pause. */
    val onPauseSwitch: (number: Int, on: Boolean) -> Unit = { _, _ -> },
    val onOpenPause: (number: Int) -> Unit = {},
    val pause: TalkPauseActions = TalkPauseActions(),
    /** Selects the country for talk list and week events at once. */
    val onSelectCountry: (CountryRef) -> Unit = {},
    val onRetryCountries: () -> Unit = {},
)

internal data class WeekEventActions(
    val onNew: () -> Unit = {},
    val onEdit: (WeekEvent) -> Unit = {},
    val onEditorChange: (WeekEventEditorState) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: (WeekEvent) -> Unit = {},
    val onCancel: () -> Unit = {},
    val onDismissError: () -> Unit = {},
)

@Composable
fun TalkReferenceScreen(
    catalogViewModel: TalkCatalogManagementViewModel,
    eventViewModel: WeekEventManagementViewModel,
    modifier: Modifier = Modifier,
) {
    val catalogState by catalogViewModel.uiState.collectAsState()
    val eventState by eventViewModel.uiState.collectAsState()
    val talkDirty = catalogState.editor?.isDirty == true
    rememberFormLeave(talkDirty)
    val eventDirty = eventState.editor?.isDirty == true
    val leave = rememberFormLeave(eventDirty)
    TalkReferenceContent(
        catalogState = catalogState,
        catalogActions = TalkCatalogActions(
            onNew = { leave(catalogViewModel::newTalk) },
            onEdit = { talk -> leave { catalogViewModel.editTalk(talk) } },
            onEditorChange = catalogViewModel::updateEditor,
            onSave = catalogViewModel::save,
            onDelete = catalogViewModel::delete,
            onCancel = catalogViewModel::cancelEditing,
            onDismissError = catalogViewModel::dismissError,
            onVersionEdit = catalogViewModel.versions::edit,
            onPauseSwitch = catalogViewModel.pause::onSwitch,
            onOpenPause = catalogViewModel.pause::open,
            pause = TalkPauseActions(
                onFromChange = catalogViewModel.pause::onFromChange,
                onToChange = catalogViewModel.pause::onToChange,
                onSave = catalogViewModel.pause::save,
                onClose = catalogViewModel.pause::close,
                onDismissError = catalogViewModel::dismissError,
            ),
            onSelectCountry = { country ->
                leave {
                    catalogViewModel.countries.select(country)
                    eventViewModel.countries.select(country)
                }
            },
            onRetryCountries = {
                catalogViewModel.countries.retry()
                eventViewModel.countries.retry()
            },
        ),
        eventState = eventState,
        eventActions = WeekEventActions(
            onNew = { leave(eventViewModel::newEvent) },
            onEdit = { event -> leave { eventViewModel.editEvent(event) } },
            onEditorChange = eventViewModel::updateEditor,
            onSave = eventViewModel::save,
            onDelete = eventViewModel::delete,
            onCancel = eventViewModel::cancelEditing,
            onDismissError = eventViewModel::dismissError,
        ),
        modifier = modifier,
    )
}

@Composable
internal fun TalkReferenceContent(
    catalogState: TalkCatalogUiState,
    catalogActions: TalkCatalogActions,
    eventState: WeekEventUiState,
    eventActions: WeekEventActions,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // The title is already shown by the area header of the global administration.
        if (!catalogState.canManage) {
            NoPermissionState()
            return@Column
        }
        CountryPicker(
            catalogState.country,
            onSelect = catalogActions.onSelectCountry,
            onRetry = catalogActions.onRetryCountries,
            enabled = !catalogState.isSaving && !eventState.isSaving,
        )
        if (catalogState.country.selected == null) {
            if (catalogState.country.countries.isNotEmpty()) Text(stringResource(Res.string.catalog_choose_country))
            return@Column
        }
        val tabs = listOf(
            stringResource(Res.string.section_congregation_talks_tab),
            stringResource(Res.string.import_source_week_events),
        )
        NightTabRow(tabs, selectedIndex = selectedTab, onSelect = { selectedTab = it })
        if (selectedTab == 0) {
            TalkCatalogTab(catalogState, catalogActions)
        } else {
            WeekEventTab(eventState, eventActions)
        }
    }
}

@Composable
internal fun ErrorRow(message: String?, onDismiss: () -> Unit) {
    message?.let {
        ErrorBanner(it, onDismiss)
    }
}

/** List left, detail right; on small screens one after the other (see [rememberListDetailNavigation]). */
@Composable
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
internal fun ReferenceListDetail(
    state: ListDetailState,
    onClose: () -> Unit,
    createLabel: String,
    onCreate: () -> Unit,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
    detailTitle: String = "",
    bottomBar: (@Composable () -> Unit)? = null,
) {
    val navigator = rememberListDetailNavigation(state, onClose = onClose)
    val singlePane = navigator.scaffoldDirective.maxHorizontalPartitions == 1
    Box(Modifier.fillMaxSize()) {
        ListDetailPaneScaffold(
            directive = navigator.scaffoldDirective,
            scaffoldState = navigator.scaffoldState,
            modifier = Modifier.fillMaxSize(),
            listPane = { AnimatedPane { list() } },
            detailPane = {
                AnimatedPane {
                    DetailPane(
                        showBack = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] == PaneAdaptedValue.Hidden,
                        onBack = onClose,
                        backEnabled = !state.isSaving,
                        title = detailTitle,
                        bottomBar = bottomBar,
                    ) {
                        detail()
                    }
                }
            },
        )
        // On a phone the detail covers the list; the FAB would overlay it there.
        if (!singlePane || !state.hasDetail) {
            AddFab(
                onClick = onCreate,
                contentDescription = createLabel,
                modifier = Modifier.align(Alignment.BottomEnd).padding(SpeedDialFabEdgePadding),
                enabled = !state.isSaving,
            )
        }
    }
}

@Composable
private fun TalkCatalogTab(state: TalkCatalogUiState, actions: TalkCatalogActions) {
    ErrorRow(state.errorMessage?.resolve(), actions.onDismissError)
    var talkToDelete by remember { mutableStateOf<Talk?>(null) }
    talkToDelete?.let { talk ->
        DeleteConfirm(
            title = stringResource(Res.string.catalog_delete_talk_title),
            message = stringResource(
                Res.string.catalog_delete_message,
                "${talk.number} – ${talk.titleOn(state.today)}",
            ),
            enabled = !state.isSaving,
            onConfirm = {
                actions.onDelete(talk)
                talkToDelete = null
            },
            onDismiss = { talkToDelete = null },
        )
    }
    if (state.isLoading) {
        LoadingState()
        return
    }
    val emptyText = stringResource(Res.string.catalog_empty)
    ReferenceListDetail(
        state = state,
        onClose = actions.onCancel,
        createLabel = stringResource(Res.string.catalog_create_talk),
        onCreate = actions.onNew,
        list = { ReferenceList { talkCards(state, actions, emptyText, onDelete = { talkToDelete = it }) } },
        detail = {
            state.editor?.let { TalkEditorCard(it, state.isSaving, state.today, actions) }
                ?: DetailPlaceholder(stringResource(Res.string.catalog_select_talk))
        },
        detailTitle = stringResource(Res.string.planning_talk),
        bottomBar = state.editor?.let { editor ->
            {
                EditorBottomBar(
                    state.isSaving,
                    editor.isDirty,
                    actions.onSave,
                    actions.onCancel,
                    stringResource(Res.string.close),
                )
            }
        },
    )
    state.pauseEditor?.let { TalkPausePage(it, state.today, actions.pause, state.errorMessage?.resolve()) }
}

@Composable
private fun TalkEditorCard(editor: TalkEditorState, isSaving: Boolean, today: LocalDate, actions: TalkCatalogActions) {
    Card(colors = nightCardColors()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(if (editor.isNew) Res.string.catalog_new_talk else Res.string.catalog_edit_talk),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = editor.numberText,
                onValueChange = { actions.onEditorChange(editor.copy(numberText = it)) },
                label = { Text(stringResource(Res.string.catalog_number)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                enabled = editor.isNew,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = { if (!editor.isNew) Text(stringResource(Res.string.catalog_number_fixed)) },
            )
            TalkVersions(editor, isSaving, today, actions.onVersionEdit)
        }
    }
}

@Composable
private fun WeekEventTab(state: WeekEventUiState, actions: WeekEventActions) {
    ErrorRow(state.errorMessage?.resolve(), actions.onDismissError)
    var eventToDelete by remember { mutableStateOf<WeekEvent?>(null) }
    eventToDelete?.let { event ->
        DeleteConfirm(
            title = stringResource(Res.string.catalog_delete_event_title),
            message = stringResource(Res.string.catalog_delete_message, event.name),
            enabled = !state.isSaving,
            onConfirm = {
                actions.onDelete(event)
                eventToDelete = null
            },
            onDismiss = { eventToDelete = null },
        )
    }
    if (state.isLoading) {
        LoadingState()
        return
    }
    ReferenceListDetail(
        state = state,
        onClose = actions.onCancel,
        createLabel = stringResource(Res.string.catalog_create_event),
        onCreate = actions.onNew,
        list = {
            ReferenceList {
                if (state.events.isEmpty()) item { EmptyState(stringResource(Res.string.catalog_empty_events)) }
                items(state.events, key = { it.id }) { event ->
                    SelectableListCard(
                        selected = state.editor?.original?.id == event.id,
                        onSelect = { actions.onEdit(event) },
                        onDelete = { eventToDelete = event },
                        actionsEnabled = !state.isSaving,
                        canDelete = true,
                    ) {
                        Text(event.name, style = MaterialTheme.typography.titleMedium)
                        if (event.cancelsTalk) Text(stringResource(Res.string.planning_talk_cancelled))
                    }
                }
            }
        },
        detail = {
            state.editor?.let { WeekEventEditorCard(it, actions) }
                ?: DetailPlaceholder(stringResource(Res.string.catalog_select_event))
        },
        detailTitle = stringResource(Res.string.planning_week_event),
        bottomBar = state.editor?.let { editor ->
            {
                EditorBottomBar(
                    state.isSaving,
                    editor.isDirty,
                    actions.onSave,
                    actions.onCancel,
                    stringResource(Res.string.close),
                )
            }
        },
    )
}

@Composable
private fun WeekEventEditorCard(editor: WeekEventEditorState, actions: WeekEventActions) {
    Card(colors = nightCardColors()) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(if (editor.isNew) Res.string.catalog_new_event else Res.string.catalog_edit_event),
                style = MaterialTheme.typography.titleMedium,
            )
            OutlinedTextField(
                value = editor.name,
                onValueChange = { actions.onEditorChange(editor.copy(name = it)) },
                label = { Text(stringResource(Res.string.name)) },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(Res.string.planning_talk_cancelled), modifier = Modifier.weight(1f))
                AppSwitch(
                    checked = editor.cancelsTalk,
                    onCheckedChange = { actions.onEditorChange(editor.copy(cancelsTalk = it)) },
                )
            }
        }
    }
}

private val previewCountry = CountryOption(CountryRef("EMEA", "europe", "central-europe", "de"), "Deutschland")

@ThemePreviews
@Composable
private fun TalkReferenceContentPreview() = PreviewThemeWrapper {
    TalkReferenceContent(
        catalogState = TalkCatalogUiState(
            talks = listOf(
                Talk(1, "Beispielvortrag"),
                Talk(2, listOf(TalkVersion("Zurückgezogener Vortrag", validTo = LocalDate(2000, 1, 1)))),
            ),
            isLoading = false,
            canManage = true,
            country = CountryChoiceState(listOf(previewCountry), previewCountry.ref),
            editor = TalkEditorState(
                "3",
                versions = listOf(
                    TalkVersion("Alter Titel", validTo = LocalDate(2026, 12, 31)),
                    TalkVersion("Neuer Titel", validFrom = LocalDate(2027, 1, 1)),
                ),
                canAddVersion = true,
                canRemoveVersion = true,
            ),
        ),
        catalogActions = TalkCatalogActions(),
        eventState = WeekEventUiState(
            events = listOf(WeekEvent("kongress", "Kongress", cancelsTalk = true)),
            isLoading = false,
            canManage = true,
        ),
        eventActions = WeekEventActions(),
    )
}

/** A reference list; its end stays clear of the add button. */
@Composable
private fun ReferenceList(content: LazyListScope.() -> Unit) = LazyColumn(
    modifier = Modifier.fillMaxSize(),
    verticalArrangement = Arrangement.spacedBy(8.dp),
    contentPadding = PaddingValues(bottom = FabClearance),
    content = content,
)
