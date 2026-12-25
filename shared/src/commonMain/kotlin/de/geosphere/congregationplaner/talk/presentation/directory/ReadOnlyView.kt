package de.geosphere.congregationplaner.talk.presentation.directory

import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker

/** Hint on a speaker the planner no longer offers for selection. */
internal const val EXCLUDED_FROM_PLANNING_LABEL = "Von der Planung ausgeschlossen"

/**
 * The information of an entry of the speaker list for the read-only view; for a saved speaker with [contact] for the
 * contact menu on the name (the first line).
 */
internal data class ReadOnlyView(val title: String, val lines: List<String>, val contact: SpeakerContact? = null)

/** How a speaker of the speaker list can be reached. */
internal fun VisitingSpeaker.contact(): SpeakerContact = SpeakerContact(mobilePhone, landlinePhone, email)

internal fun readOnlyView(editor: ExternalDirectoryEditor, directory: ExternalDirectory): ReadOnlyView = when (editor) {
    is ExternalDirectoryEditor.Circuit -> ReadOnlyView("Kreis", listOf(editor.circuit.name))

    is ExternalDirectoryEditor.Congregation -> ReadOnlyView(
        "Versammlung",
        listOf(editor.congregation.name, "Kreis: ${directory.circuitNameOf(editor.congregation.circuitId)}"),
    )

    is ExternalDirectoryEditor.Speaker -> {
        val speaker = editor.speaker
        val congregation = directory.congregations.firstOrNull { it.id == speaker.congregationId }
        ReadOnlyView(
            "Redner",
            listOfNotNull(
                listOf(speaker.lastName, speaker.firstName).filter(String::isNotBlank).joinToString(", "),
                congregation?.let { "Versammlung: ${it.name}" },
                speaker.mobilePhone.takeIf(String::isNotBlank)?.let { "Handy: $it" },
                speaker.landlinePhone.takeIf(String::isNotBlank)?.let { "Festnetz: $it" },
                speaker.email.takeIf(String::isNotBlank)?.let { "E-Mail: $it" },
                speaker.talkNumbers.takeIf { it.isNotEmpty() }?.let { "Vorträge: ${it.toText()}" },
                EXCLUDED_FROM_PLANNING_LABEL.takeIf { speaker.excludedFromPlanning },
            ),
            // The saved state, not the current inputs.
            contact = editor.original?.contact(),
        )
    }
}

private fun ExternalDirectory.circuitNameOf(circuitId: String): String =
    circuits.firstOrNull { it.id == circuitId }?.name.orEmpty()
