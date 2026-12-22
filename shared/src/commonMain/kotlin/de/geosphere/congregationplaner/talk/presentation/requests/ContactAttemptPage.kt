package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.DatePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.presentation.common.dateFromPickerMillis
import de.geosphere.congregationplaner.talk.presentation.common.toDisplayText
import de.geosphere.congregationplaner.talk.presentation.common.toPickerMillis
import de.geosphere.congregationplaner.talk.presentation.schedule.TalkDateInput
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.ui.icon.checkIcon
import de.geosphere.congregationplaner.ui.icon.deleteOutlineIcon
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.PageCancelButton
import de.geosphere.congregationplaner.ui.overlay.PageConfirmButton
import de.geosphere.congregationplaner.ui.overlay.SidePage
import de.geosphere.congregationplaner.user.presentation.contact.callIcon
import de.geosphere.congregationplaner.user.presentation.contact.mailIcon
import de.geosphere.congregationplaner.user.presentation.contact.personIcon
import de.geosphere.congregationplaner.user.presentation.contact.whatsAppIcon
import kotlinx.datetime.LocalDate

/** The contact page: history, kind, result, date, optional reminder and note. */
@Composable
internal fun ContactAttemptPage(state: ContactPageState, actions: SpeakerRequestsActions) {
    val form = state.form
    val onChange = actions.onContactFormChange
    val onDismiss = actions.onDismissDialog
    SidePage(
        title = "Kontakt eintragen",
        onDismiss = onDismiss,
        enabled = !state.isSaving,
        errorMessage = state.error,
        onDismissError = actions.onDismissError,
        hasUnsavedChanges = form.isDirty,
        actions = {
            PageCancelButton(onClick = onDismiss)
            PageConfirmButton("Speichern", onClick = actions.onSaveContact, enabled = form.canSave && !state.isSaving)
        },
    ) {
        // The page is taller than a phone screen; the bottom fields must stay reachable.
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            state.subtitle?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = NightColors.OnBackgroundMuted)
            }
            if (state.history.isNotEmpty()) History(state.history, !state.isSaving, actions.onDeleteAttempt)
            ContactFields(form, onChange)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(checkIcon, contentDescription = null, tint = NightColors.Mint, modifier = Modifier.size(16.dp))
                Text(
                    "„Kontaktiert“ wird erst bei „Erreicht“ abgehakt. Alle Versuche bleiben im Verlauf.",
                    style = MaterialTheme.typography.bodySmall,
                    color = NightColors.OnBackgroundMuted,
                )
            }
        }
    }
}

/** Kind, result, date, reminder and note of the new attempt. */
@Composable
private fun ContactFields(form: ContactForm, onChange: (ContactForm) -> Unit) {
    Label("Art")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ContactKind.entries.forEach { kind ->
            AppFilterChip(
                selected = kind == form.kind,
                onClick = { onChange(form.copy(kind = kind)) },
                label = { Text(kind.label) },
                leadingIcon = { Icon(kind.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
            )
        }
    }
    Label("Ergebnis")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        ContactResult.entries.forEach { result ->
            AppFilterChip(
                selected = result == form.result,
                onClick = { onChange(form.copy(result = result)) },
                label = { Text(result.label) },
            )
        }
    }
    TalkDateInput(form.date, label = "Datum") { onChange(form.copy(date = it)) }
    ReminderInput(form.remindOn) { onChange(form.copy(remindOn = it)) }
    OutlinedTextField(
        value = form.note,
        onValueChange = { onChange(form.copy(note = it)) },
        label = { Text("Notiz (optional)") },
        placeholder = { Text("z. B. Mailbox, ruft nach 18 Uhr zurück") },
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = NightColors.OnBackgroundMuted)
}

@Composable
private fun History(history: List<ContactAttempt>, enabled: Boolean, onDelete: (ContactAttempt) -> Unit) {
    var toDelete by remember { mutableStateOf<ContactAttempt?>(null) }
    Column(
        Modifier.fillMaxWidth()
            .background(NightColors.Surface, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, top = 10.dp, bottom = 4.dp),
    ) {
        Text(
            "Bisherige Kontakte · ${history.size}",
            style = MaterialTheme.typography.labelMedium,
            color = NightColors.OnBackgroundMuted,
        )
        history.forEach { attempt ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(attempt.kind.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(attemptLine(attempt), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                // A mistaken entry can be removed; the page asks first.
                IconButton(onClick = { toDelete = attempt }, enabled = enabled) {
                    Icon(
                        deleteOutlineIcon,
                        contentDescription = "Kontaktversuch löschen",
                        tint = NightColors.Coral,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
    toDelete?.let { attempt ->
        ConfirmBar(
            title = "Kontaktversuch löschen?",
            message = attemptLine(attempt),
            confirmText = "Löschen",
            onConfirm = {
                onDelete(attempt)
                toDelete = null
            },
            onDismiss = { toDelete = null },
            isDangerous = true,
        )
    }
}

/** Optional date: a chip opens the date picker, which can also remove the reminder. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderInput(date: LocalDate?, onChange: (LocalDate?) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    AssistChip(
        onClick = { showPicker = true },
        label = { Text(date?.let { "Erinnern am ${it.toDisplayText()}" } ?: "Erinnern am … (optional)") },
    )
    if (showPicker) {
        // Read and written as UTC midnight so that the time zone does not shift the date.
        val state = rememberDatePickerState(initialSelectedDateMillis = date?.toPickerMillis())
        SidePage(
            title = "Erinnern am",
            onDismiss = { showPicker = false },
            actions = {
                PageCancelButton(text = "Keine Erinnerung", onClick = {
                    onChange(null)
                    showPicker = false
                })
                PageConfirmButton("Übernehmen", onClick = {
                    state.selectedDateMillis?.let { onChange(dateFromPickerMillis(it)) }
                    showPicker = false
                })
            },
        ) {
            Column(Modifier.verticalScroll(rememberScrollState())) { DatePicker(state = state) }
        }
    }
}

private val ContactKind.icon: ImageVector
    get() = when (this) {
        ContactKind.CALL -> callIcon
        ContactKind.EMAIL -> mailIcon
        ContactKind.WHATSAPP -> whatsAppIcon
        ContactKind.IN_PERSON -> personIcon
    }

private val previewToday = LocalDate(2026, 12, 17)
private val previewRequest = SpeakerRequest(
    "r1",
    LocalDate(2026, 11, 29),
    contactAttempts = listOf(
        ContactAttempt(LocalDate(2026, 12, 15), ContactKind.CALL, ContactResult.NOT_REACHED),
        ContactAttempt(LocalDate(2026, 12, 16), ContactKind.WHATSAPP, ContactResult.MESSAGE_SENT),
    ),
)

@ThemePreviews
@Composable
private fun ContactAttemptPageEmptyPreview() = PreviewThemeWrapper {
    ContactAttemptPage(
        ContactPageState(
            subtitle = "Burger, Marc · Bad Wiessee",
            history = emptyList(),
            form = ContactForm.opened(ContactKind.CALL, previewToday),
            isSaving = false,
            error = null,
        ),
        SpeakerRequestsActions(),
    )
}

@ThemePreviews
@Composable
private fun ContactAttemptPageHistoryPreview() = PreviewThemeWrapper {
    ContactAttemptPage(
        ContactPageState(
            subtitle = "Burger, Marc · Bad Wiessee",
            history = attemptHistory(previewRequest),
            form = ContactForm.opened(ContactKind.CALL, previewToday)
                .copy(result = ContactResult.NOT_REACHED, remindOn = LocalDate(2026, 12, 19)),
            isSaving = false,
            error = "Die Anfrage konnte nicht gespeichert werden.",
        ),
        SpeakerRequestsActions(),
    )
}
