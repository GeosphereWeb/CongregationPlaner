package de.geosphere.congregationplaner.talk.presentation.directory

import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.presentation.state.followLatest
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.SpeakerVisits
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import kotlinx.datetime.LocalDate

/** Der Eintrag im Detail; `original` ist `null`, solange der Eintrag neu und noch nicht gespeichert ist. */
sealed interface ExternalDirectoryEditor {
    val id: String?
    val isDirty: Boolean

    data class Circuit(val circuit: ExternalCircuit, val original: ExternalCircuit? = null) :
        ExternalDirectoryEditor {
        override val id: String? get() = original?.id
        override val isDirty: Boolean get() = circuit != original
    }

    data class Congregation(val congregation: ExternalCongregation, val original: ExternalCongregation? = null) :
        ExternalDirectoryEditor {
        override val id: String? get() = original?.id
        override val isDirty: Boolean get() = congregation != original
    }

    /** [talksText] ist die Eingabe der Vortragsnummern; sie wird erst beim Speichern in Zahlen umgewandelt. */
    data class Speaker(val speaker: VisitingSpeaker, val talksText: String, val original: VisitingSpeaker? = null) :
        ExternalDirectoryEditor {
        override val id: String? get() = original?.id
        override val isDirty: Boolean
            get() = speaker != original || talksText != speaker.talkNumbers.toText()
    }
}

/** Was der FAB anlegen kann; [CIRCUIT] braucht keinen Elternteil, die anderen den Kreis bzw. die Versammlung. */
enum class AddTarget(val label: String) {
    CIRCUIT("Kreis hinzufügen"),
    CONGREGATION("Versammlung hinzufügen"),
    SPEAKER("Redner hinzufügen"),
}

data class AddAction(val target: AddTarget, val parentId: String = "")

/**
 * Die Anlege-Aktion des FAB: Ist ein gespeicherter Kreis bzw. eine gespeicherte Versammlung geöffnet, legt er nur
 * die Unterebene dort an (Versammlung bzw. Redner); sonst einen Kreis.
 */
val ExternalDirectoryUiState.addAction: AddAction
    get() = when (val current = editor) {
        is ExternalDirectoryEditor.Circuit ->
            current.original?.let { AddAction(AddTarget.CONGREGATION, it.id) }

        is ExternalDirectoryEditor.Congregation ->
            current.original?.let { AddAction(AddTarget.SPEAKER, it.id) }

        else -> null
    } ?: AddAction(AddTarget.CIRCUIT)

internal fun List<Int>.toText(): String = joinToString(", ")

/**
 * Zu jeder eingegebenen Vortragsnummer eine Zeile mit dem Titel, der am [date] gilt, in der Reihenfolge der Eingabe;
 * Nummern ohne Vortrag in der Liste sind markiert, Einträge, die keine Zahl sind, fehlen.
 */
internal fun talkTitleLines(text: String, talks: List<Talk>, date: LocalDate): List<String> {
    val byNumber = talks.associateBy { it.number }
    return talkNumbersIn(text).map { number ->
        "$number – ${byNumber[number]?.titleOn(date) ?: "nicht in der Vortragsliste"}"
    }
}

/** Die Nummern der Eingabe in ihrer Reihenfolge, ohne Doppelte; Einträge, die keine Zahl sind, fehlen. */
internal fun talkNumbersIn(text: String): List<Int> =
    text.split(',', ';', ' ').mapNotNull { it.trim().toIntOrNull() }.distinct()

/** Die Eingabe aufsteigend sortiert; Einträge ohne Zahl bleiben am Ende stehen, damit nichts verloren geht. */
internal fun sortedTalkText(text: String): String {
    val entries = text.split(',', ';', ' ').map(String::trim).filter(String::isNotEmpty)
    val (numbers, others) = entries.partition { it.toIntOrNull() != null }
    return (numbers.map(String::toInt).distinct().sorted().map(Int::toString) + others.distinct()).joinToString(", ")
}

/**
 * Übernimmt die Auswahl [selected] aus der Vortragsliste in die Eingabe [text]: Nummern, die die Auswahl nicht zeigt
 * (nicht verfügbare oder unbekannte Vorträge), bleiben erhalten, Einträge ohne Zahl fallen weg; das Ergebnis ist
 * aufsteigend sortiert.
 */
internal fun withTalkSelection(text: String, selected: Set<Int>, talks: List<Talk>, today: LocalDate): String {
    val listed = talks.filter { it.isAvailableOn(today) }.map { it.number }.toSet()
    return sortedTalkText((talkNumbersIn(text).filterNot { it in listed } + selected).toText())
}

internal fun Set<Int>.toggled(number: Int): Set<Int> = if (number in this) this - number else this + number

/** Zahlen getrennt durch Komma, Semikolon oder Leerzeichen; `null`, wenn ein Eintrag keine Zahl ist. */
internal fun parseTalkNumbers(text: String): List<Int>? {
    val numbers = text.split(',', ';', ' ').filter(String::isNotBlank).map { it.toIntOrNull() ?: return null }
    return numbers.distinct().sorted()
}

data class ExternalDirectoryUiState(
    val directory: ExternalDirectory = ExternalDirectory(),
    val editor: ExternalDirectoryEditor? = null,
    val isLoading: Boolean = true,
    val canView: Boolean = false,
    val canPlan: Boolean = false,
    override val isSaving: Boolean = false,
    val isDeleting: Boolean = false,
    val filter: DirectoryFilter = DirectoryFilter(),
    val congregationQuery: String = "",
    /** Die Suche nach Rednern (Familien-, Vorname oder Versammlung), zusätzlich zum Filter. */
    val speakerQuery: String = "",
    /** Die Vortragsliste, damit der Editor zu den Nummern die Titel zeigt; leer, solange sie fehlt. */
    val talks: List<Talk> = emptyList(),
    /** Ob der Redner ins Telefonbuch übernommen werden kann (Android und Leserecht), CP-211. */
    val canSaveToContacts: Boolean = false,
    val isSavingContact: Boolean = false,
    /** Ergebnis der letzten Übernahme ins Telefonbuch, z. B. „Kontakt angelegt“. */
    val contactsMessage: String? = null,
    /** Besuche je Redner (CP-193); `null`, solange sie nicht geladen sind oder nicht gelesen werden dürfen. */
    val visits: Map<String, SpeakerVisits>? = null,
    /** Flache Liste nach letztem Besuch statt des Baums. */
    val sortByLastVisit: Boolean = false,
    override val errorMessage: String? = null,
) : ListDetailState {
    override val hasDetail: Boolean get() = editor != null

    /** „In Kontakte übernehmen“ gibt es nur für einen gespeicherten Redner. */
    val showSaveToContacts: Boolean
        get() = canSaveToContacts && (editor as? ExternalDirectoryEditor.Speaker)?.original != null

    /** Das Verzeichnis, wie es die Liste zeigt: auf Kreis, Versammlung und die Rednersuche eingegrenzt. */
    val visibleDirectory: ExternalDirectory get() = directory.filtered(filter).searched(speakerQuery)

    val isFiltered: Boolean get() = filter.isActive || speakerQuery.isNotBlank()

    /** Nach letztem Besuch sortieren geht nur mit geladenen Besuchen; ohne sie (oder ohne Leserecht) kein Schalter. */
    val canSortByLastVisit: Boolean get() = visits != null

    /** Die flache Liste braucht die Besuche; ohne sie bleibt der Baum. */
    val showsVisitList: Boolean get() = sortByLastVisit && canSortByLastVisit
}

internal fun <T> List<T>.upsert(item: T, id: (T) -> String): List<T> =
    if (any { id(it) == id(item) }) map { if (id(it) == id(item)) item else it } else this + item

/** Folgt Änderungen von außen, solange im Editor nichts geändert ist und nichts gespeichert wird (CP-218). */
internal fun ExternalDirectoryEditor.following(
    directory: ExternalDirectory,
    isSaving: Boolean,
): ExternalDirectoryEditor {
    val keep = isDirty || isSaving
    return when (this) {
        is ExternalDirectoryEditor.Circuit -> followLatest(
            original,
            directory.circuits.find {
                it.id == original?.id
            },
            keep,
        )
            ?.let { ExternalDirectoryEditor.Circuit(it, it) }
        is ExternalDirectoryEditor.Congregation ->
            followLatest(original, directory.congregations.find { it.id == original?.id }, keep)
                ?.let { ExternalDirectoryEditor.Congregation(it, it) }
        is ExternalDirectoryEditor.Speaker -> followLatest(
            original,
            directory.speakers.find {
                it.id == original?.id
            },
            keep,
        )
            ?.let { ExternalDirectoryEditor.Speaker(it, it.talkNumbers.toText(), it) }
    } ?: this
}
