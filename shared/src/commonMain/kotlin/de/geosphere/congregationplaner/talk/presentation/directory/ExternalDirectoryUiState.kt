package de.geosphere.congregationplaner.talk.presentation.directory

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_add_circuit
import congregationplaner.shared.generated.resources.directory_add_congregation
import congregationplaner.shared.generated.resources.directory_add_speaker
import congregationplaner.shared.generated.resources.directory_talk_unknown
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.presentation.components.ListDetailState
import de.geosphere.congregationplaner.presentation.state.followLatest
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalCongregation
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.SpeakerVisits
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

/** The entry in the detail; `original` is `null` while the entry is new and not saved yet. */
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

    /** [talksText] is the input of the talk numbers; it is converted to numbers only when saving. */
    data class Speaker(val speaker: VisitingSpeaker, val talksText: String, val original: VisitingSpeaker? = null) :
        ExternalDirectoryEditor {
        override val id: String? get() = original?.id
        override val isDirty: Boolean
            get() = speaker != original || talksText != speaker.talkNumbers.toText()
    }
}

/** What the FAB can create; [CIRCUIT] needs no parent, the others the circuit or congregation. */
enum class AddTarget(val label: StringResource) {
    CIRCUIT(Res.string.directory_add_circuit),
    CONGREGATION(Res.string.directory_add_congregation),
    SPEAKER(Res.string.directory_add_speaker),
}

data class AddAction(val target: AddTarget, val parentId: String = "")

/**
 * The create action of the FAB: if a saved circuit or congregation is open, it creates only the sub-level there
 * (congregation or speaker); otherwise a circuit.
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
 * For every entered talk number a line with the title valid on [date], in input order; numbers without a talk in the
 * list are marked, entries that are not a number are missing.
 */
internal fun talkTitleLines(text: String, talks: List<Talk>, date: LocalDate): List<UiText> {
    val byNumber = talks.associateBy { it.number }
    return talkNumbersIn(text).map { number ->
        byNumber[number]?.let { UiText(Res.string.raw_text, listOf("$number – ${it.titleOn(date)}")) }
            ?: UiText(Res.string.directory_talk_unknown, listOf(number))
    }
}

/** The numbers of the input in their order, without duplicates; entries that are not a number are missing. */
internal fun talkNumbersIn(text: String): List<Int> =
    text.split(',', ';', ' ').mapNotNull { it.trim().toIntOrNull() }.distinct()

/** The input sorted ascending; entries without a number stay at the end so that nothing gets lost. */
internal fun sortedTalkText(text: String): String {
    val entries = text.split(',', ';', ' ').map(String::trim).filter(String::isNotEmpty)
    val (numbers, others) = entries.partition { it.toIntOrNull() != null }
    return (numbers.map(String::toInt).distinct().sorted().map(Int::toString) + others.distinct()).joinToString(", ")
}

/**
 * Applies the selection [selected] from the talk list to the input [text]: numbers the selection does not show
 * (unavailable or unknown talks) are kept, entries without a number are dropped; the result is sorted ascending.
 */
internal fun withTalkSelection(text: String, selected: Set<Int>, talks: List<Talk>, today: LocalDate): String {
    val listed = talks.filter { it.isAvailableOn(today) }.map { it.number }.toSet()
    return sortedTalkText((talkNumbersIn(text).filterNot { it in listed } + selected).toText())
}

internal fun Set<Int>.toggled(number: Int): Set<Int> = if (number in this) this - number else this + number

/** Numbers separated by comma, semicolon or blanks; `null` if an entry is not a number. */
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
    /** The speaker search (family name, first name or congregation), in addition to the filter. */
    val speakerQuery: String = "",
    /** The talk list so that the editor shows the titles for the numbers; empty while it is missing. */
    val talks: List<Talk> = emptyList(),
    /** Whether the speaker can be copied into the phone book (Android and read permission), CP-211. */
    val canSaveToContacts: Boolean = false,
    val isSavingContact: Boolean = false,
    /** Result of the last copy into the phone book, e.g. "contact created". */
    val contactsMessage: UiText? = null,
    /** Visits per speaker (CP-193); `null` while they are not loaded or may not be read. */
    val visits: Map<String, SpeakerVisits>? = null,
    /** Flat list by last visit instead of the tree. */
    val sortByLastVisit: Boolean = false,
    override val errorMessage: UiText? = null,
) : ListDetailState {
    override val hasDetail: Boolean get() = editor != null

    /** "In Kontakte übernehmen" exists only for a saved speaker. */
    val showSaveToContacts: Boolean
        get() = canSaveToContacts && (editor as? ExternalDirectoryEditor.Speaker)?.original != null

    /** The directory as the list shows it: narrowed to circuit, congregation and the speaker search. */
    val visibleDirectory: ExternalDirectory get() = directory.filtered(filter).searched(speakerQuery)

    val isFiltered: Boolean get() = filter.isActive || speakerQuery.isNotBlank()

    /**
     * Sorting by last visit only works with loaded visits; without them (or without read permission) there is no
     * switch.
     */
    val canSortByLastVisit: Boolean get() = visits != null

    /** The flat list needs the visits; without them the tree stays. */
    val showsVisitList: Boolean get() = sortByLastVisit && canSortByLastVisit
}

internal fun <T> List<T>.upsert(item: T, id: (T) -> String): List<T> =
    if (any { id(it) == id(item) }) map { if (id(it) == id(item)) item else it } else this + item

/** Follows changes from outside as long as nothing is changed in the editor and nothing is being saved (CP-218). */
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
