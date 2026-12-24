package de.geosphere.congregationplaner.talk.presentation.schedule

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.talk.domain.model.Chairman
import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.domain.model.MessageSender
import de.geosphere.congregationplaner.talk.domain.model.PlanningUsage
import de.geosphere.congregationplaner.talk.domain.model.Speaker
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import de.geosphere.congregationplaner.talk.domain.model.hasAssignment
import de.geosphere.congregationplaner.talk.domain.model.planningUsageOf
import de.geosphere.congregationplaner.talk.domain.usecase.SlotTalkCheck
import de.geosphere.congregationplaner.user.domain.model.DEFAULT_MESSAGE_TEMPLATES
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime

/**
 * Der gerade bearbeitete Termin; [original] ist `null`, solange ein neuer Termin entsteht. [usage] sagt den
 * Auswahldialogen, wann Redner und Vorträge zuletzt eingeplant sind und welche der Stichtag sperrt.
 */
data class TalkSlotEditorState(
    val slot: TalkSlot,
    val original: TalkSlot? = null,
    val usage: PlanningUsage = PlanningUsage(),
    /** Wie der Vortrag zur Vortragsliste passt (vom ViewModel über den UseCase abgeleitet). */
    val talkCheck: SlotTalkCheck = SlotTalkCheck(),
) {
    val isNew: Boolean get() = original == null
    val isDirty: Boolean get() = slot != original
}

/** Ein Termin wird umgeplant: [source] ist der Termin, dessen Vortrag wandert; [swapTarget] wartet auf „Tauschen?“. */
data class ReassignState(val source: TalkSlot, val swapTarget: TalkSlot? = null)

data class TalkScheduleUiState(
    val year: Int,
    /** Der Tag, zu dem die Liste springt (von der Startseite aus); sonst springt sie zum nächsten Termin. */
    val focusDate: LocalDate? = null,
    val slots: List<TalkSlot> = emptyList(),
    /** Gewählte Stände; leer zeigt das ganze Jahr. Bleibt beim Jahreswechsel erhalten. */
    val statusFilter: Set<SlotStatus> = emptySet(),
    val eventTypes: List<EventType> = emptyList(),
    val talks: List<Talk> = emptyList(),
    val speakers: List<Speaker> = emptyList(),
    val chairmen: List<Chairman> = emptyList(),
    val externalSpeakers: List<ExternalSpeaker> = emptyList(),
    /** Die Termine ab dem Stichtag über alle Jahre (nur für Planer), Grundlage der Vorschläge. */
    val planningSlots: List<TalkSlot> = emptyList(),
    /** Die Stichtage des Planungsassistenten der Versammlung. */
    val planningSettings: TalkPlanningSettings = TalkPlanningSettings(),
    /** Läuft gerade das Umplanen auf einen anderen Tag, wartet die Liste auf den Zieltag. */
    val reassign: ReassignState? = null,
    /** Die WhatsApp-Vorlagen des Nutzers (die erste ist der Standard) und sein Name für die Platzhalter. */
    val messageTemplates: List<MessageTemplate> = DEFAULT_MESSAGE_TEMPLATES,
    val messageSender: MessageSender = MessageSender(),
    /** Die ausgefüllten WhatsApp-Vorlagen je Termin-ID (vom ViewModel über den UseCase abgeleitet). */
    val whatsAppMessages: Map<String, List<WhatsAppMessage>> = emptyMap(),
    /** Die eigene Versammlung für den Kalendertermin der WhatsApp-Nachrichten; `null`, bis sie geladen ist. */
    val congregation: CongregationMetadata? = null,
    val isLoading: Boolean = true,
    val canView: Boolean = false,
    val canPlan: Boolean = false,
    /** Ohne diese Berechtigung können die Redner nicht geladen werden. */
    val canViewMembers: Boolean = false,
    val editor: TalkSlotEditorState? = null,
    /** Frage vor dem Speichern, wenn dabei eine offene Anfrage gelöscht würde (ADR-0039); `null` = keine. */
    val requestWarning: String? = null,
    /** `true`, solange die Rückfrage zu „Jahr anlegen“ offen ist. */
    val confirmCreateYear: Boolean = false,
    /** Die im Dialog „Uhrzeit ändern“ gewählte Uhrzeit; `null`, solange der Dialog zu ist. */
    val yearTimeDialog: LocalTime? = null,
    val infoMessage: String? = null,
    override val errorMessage: String? = null,
    override val isSaving: Boolean = false,
) : ListDetailState {
    override val hasDetail: Boolean get() = editor != null

    /** Ein gespeicherter, unveränderter Termin mit Vortrag oder Redner lässt sich auf einen anderen Tag umplanen. */
    val canStartReassign: Boolean
        get() = canPlan &&
            !isSaving &&
            reassign == null &&
            editor?.takeUnless { it.isDirty }?.original?.hasAssignment == true

    /** Der Editor samt Nutzung der Redner und Vorträge; der bearbeitete Termin selbst sperrt nichts. */
    val editorView: TalkSlotEditorState?
        get() = editor?.copy(usage = planningUsageOf(planningSlots, planningSettings, editor.original?.date))
}

/**
 * Zustand für die Listen-/Detail-Navigation des Wochenplans: Auf schmalen Bildschirmen öffnet der Editor als
 * Bottom-Sheet über der Liste ([SlotEditorSheet]), also wird nie zum Detail navigiert. Speichern schließt ihn
 * weiterhin.
 */
internal val TalkScheduleUiState.navigationState: ListDetailState
    get() = object : ListDetailState {
        override val hasDetail: Boolean = false
        override val isSaving: Boolean = this@navigationState.isSaving
        override val errorMessage: String? = this@navigationState.errorMessage
    }

/**
 * Übernimmt neue Termine aus der Datenbank. Ein offener Editor ohne eigene Änderungen zeigt den neuen Stand seines
 * Termins (z. B. eine Notiz, die jemand anderes geändert hat); mit eigenen Änderungen oder während des Speicherns
 * bleibt er, damit keine Eingabe verloren geht.
 */
internal fun TalkScheduleUiState.withSlots(slots: List<TalkSlot>): TalkScheduleUiState {
    val refreshed = editor?.takeUnless { it.isDirty || isSaving }?.original
        ?.let { open -> slots.firstOrNull { it.date == open.date } }
        ?.let { latest -> editor.copy(slot = latest, original = latest) }
    return copy(slots = slots, isLoading = false, editor = refreshed ?: editor)
}
