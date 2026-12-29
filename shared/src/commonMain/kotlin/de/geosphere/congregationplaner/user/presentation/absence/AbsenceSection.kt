package de.geosphere.congregationplaner.user.presentation.absence

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.absence_add
import congregationplaner.shared.generated.resources.absence_assigned
import congregationplaner.shared.generated.resources.absence_calendar_hint
import congregationplaner.shared.generated.resources.absence_calendar_marked
import congregationplaner.shared.generated.resources.absence_calendar_pick
import congregationplaner.shared.generated.resources.absence_calendar_selected
import congregationplaner.shared.generated.resources.absence_delete
import congregationplaner.shared.generated.resources.absence_delete_question
import congregationplaner.shared.generated.resources.absence_new
import congregationplaner.shared.generated.resources.absence_none
import congregationplaner.shared.generated.resources.absence_person
import congregationplaner.shared.generated.resources.absence_range
import congregationplaner.shared.generated.resources.absence_save
import congregationplaner.shared.generated.resources.absence_title
import congregationplaner.shared.generated.resources.absence_warning
import congregationplaner.shared.generated.resources.absence_warning_confirm
import congregationplaner.shared.generated.resources.absence_warning_title
import congregationplaner.shared.generated.resources.planning_delete
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.presentation.text.DateTexts
import de.geosphere.congregationplaner.presentation.text.rememberDateTexts
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.presentation.common.rememberToday
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.DangerButton
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.calendar.CalendarDayTexts
import de.geosphere.congregationplaner.ui.calendar.MonthCalendar
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import de.geosphere.congregationplaner.ui.overlay.rememberUnsavedForm
import de.geosphere.congregationplaner.user.di.AbsenceGraph
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * The absences of [memberId], maintained by [user] (CP-304); with [withPersons] admins and planners choose the member.
 */
@Composable
internal fun AbsenceSection(user: AppUser, memberId: String, withPersons: Boolean, modifier: Modifier = Modifier) {
    val viewModel = rememberScopedViewModel { createGraph<AbsenceGraph>().absenceViewModel }
    val today = rememberToday()
    LaunchedEffect(viewModel, user, memberId, today) { viewModel.bind(user, memberId, today, withPersons) }
    val state by viewModel.uiState.collectAsState()
    rememberUnsavedForm(state.isDirty)
    // Before the first binding there is nothing to show.
    if (state.memberId.isEmpty()) return
    AbsenceForm(
        state = state,
        actions = AbsenceActions(
            onSelectPerson = viewModel::selectPerson,
            onOpen = viewModel.calendar::open,
            onClose = viewModel.calendar::close,
            onPreviousMonth = viewModel.calendar::showPreviousMonth,
            onNextMonth = viewModel.calendar::showNextMonth,
            onPickDay = viewModel.calendar::pickDay,
            onSave = { viewModel.save() },
            onConfirm = { viewModel.save(confirmed = true) },
            onDismissWarning = viewModel::dismissWarning,
            onDelete = viewModel::delete,
        ),
        modifier = modifier,
    )
}

@Composable
internal fun AbsenceForm(state: AbsenceUiState, actions: AbsenceActions, modifier: Modifier = Modifier) {
    val dates = rememberDateTexts()
    var toDelete by remember { mutableStateOf<Absence?>(null) }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(Res.string.absence_title), style = MaterialTheme.typography.titleSmall)
        if (state.persons.isNotEmpty()) PersonDropdown(state, actions.onSelectPerson)
        if (state.absences?.isEmpty() == true) {
            Text(stringResource(Res.string.absence_none), color = NightColors.OnBackgroundMuted)
        }
        state.absences.orEmpty().forEach { absence ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(rangeText(absence.from, absence.to, dates), Modifier.weight(1f))
                DangerButton(stringResource(Res.string.planning_delete), onClick = { toDelete = absence })
            }
        }
        state.errorMessage?.takeUnless { state.isAdding }?.let {
            Text(it.resolve(), color = MaterialTheme.colorScheme.error)
        }
        PrimaryButton(
            text = stringResource(Res.string.absence_add),
            onClick = actions.onOpen,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    if (state.isAdding) NewAbsencePage(state, actions, dates)
    state.confirmDays?.let { days ->
        ConfirmBar(
            title = stringResource(Res.string.absence_warning_title),
            message = stringResource(Res.string.absence_warning, days.joinToString { dates.dayMonthYear(it) }),
            confirmText = stringResource(Res.string.absence_warning_confirm),
            onConfirm = actions.onConfirm,
            onDismiss = actions.onDismissWarning,
        )
    }
    toDelete?.let { absence ->
        ConfirmBar(
            title = stringResource(Res.string.absence_delete_question),
            message = rangeText(absence.from, absence.to, dates),
            confirmText = stringResource(Res.string.absence_delete),
            isDangerous = true,
            onConfirm = {
                toDelete = null
                actions.onDelete(absence)
            },
            onDismiss = { toDelete = null },
        )
    }
}

/** The window in which one day or a range of days is chosen in a month calendar. */
@Composable
private fun NewAbsencePage(state: AbsenceUiState, actions: AbsenceActions, dates: DateTexts) {
    SidePage(
        title = stringResource(Res.string.absence_new),
        onDismiss = actions.onClose,
        enabled = !state.isSaving,
        actions = {
            PageCancelButton(onClick = actions.onClose, enabled = !state.isSaving)
            PageConfirmButton(
                stringResource(Res.string.absence_save),
                onClick = actions.onSave,
                enabled = state.start != null && !state.isSaving,
            )
        },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.persons.firstOrNull { it.id == state.memberId }?.let {
                Text(it.name, style = MaterialTheme.typography.titleSmall)
            }
            MonthCalendar(
                month = state.month,
                highlighted = state.selectedDays,
                today = state.today,
                onPick = actions.onPickDay,
                onPrevious = actions.onPreviousMonth.takeIf { state.canGoBack },
                onNext = actions.onNextMonth,
                clickable = state.selectableDays,
                marked = state.markedDays,
                texts = CalendarDayTexts(
                    highlighted = stringResource(Res.string.absence_calendar_selected),
                    marked = stringResource(Res.string.absence_calendar_marked),
                    click = stringResource(Res.string.absence_calendar_pick),
                ),
            )
            Text(
                state.start?.let { rangeText(it, state.end ?: it, dates) }
                    ?: stringResource(Res.string.absence_calendar_hint),
            )
            state.blockedDays?.let { days ->
                Text(
                    stringResource(Res.string.absence_assigned, days.joinToString { dates.dayMonthYear(it) }),
                    color = MaterialTheme.colorScheme.error,
                )
            }
            state.errorMessage?.let { Text(it.resolve(), color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun rangeText(from: LocalDate, to: LocalDate, dates: DateTexts): String = if (from == to) {
    dates.dayMonthYear(from)
} else {
    stringResource(Res.string.absence_range, dates.dayMonthYear(from), dates.dayMonthYear(to))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PersonDropdown(state: AbsenceUiState, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
        OutlinedTextField(
            value = state.persons.firstOrNull { it.id == state.memberId }?.name.orEmpty(),
            onValueChange = {},
            readOnly = true,
            label = { Text(stringResource(Res.string.absence_person)) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            state.persons.forEach { person ->
                DropdownMenuItem(
                    text = { Text(person.name) },
                    onClick = {
                        onSelect(person.id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@ThemePreviews
@Composable
private fun AbsenceFormPreview() = PreviewThemeWrapper {
    val day = LocalDate(2027, 1, 3)
    AbsenceForm(
        state = AbsenceUiState(
            today = day,
            memberId = "1",
            absences = listOf(
                Absence("a", "1", day, day),
                Absence("b", "1", LocalDate(2027, 2, 1), LocalDate(2027, 2, 14)),
            ),
        ),
        actions = AbsenceActions(),
    )
}

@ThemePreviews
@Composable
private fun AbsenceFormBlockedPreview() = PreviewThemeWrapper {
    val day = LocalDate(2027, 1, 17)
    AbsenceForm(
        state = AbsenceUiState(
            today = day,
            memberId = "1",
            persons = listOf(AbsencePerson("1", "Muster, Max")),
            isAdding = true,
            start = day,
            blockedDays = listOf(day),
        ),
        actions = AbsenceActions(),
    )
}

@ThemePreviews
@Composable
private fun AbsenceFormWarningPreview() = PreviewThemeWrapper {
    val day = LocalDate(2027, 1, 17)
    AbsenceForm(AbsenceUiState(today = day, memberId = "1", confirmDays = listOf(day)), AbsenceActions())
}
