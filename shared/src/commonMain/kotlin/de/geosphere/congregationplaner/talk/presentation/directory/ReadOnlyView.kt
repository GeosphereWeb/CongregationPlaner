package de.geosphere.congregationplaner.talk.presentation.directory

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_circuit
import congregationplaner.shared.generated.resources.directory_circuit_line
import congregationplaner.shared.generated.resources.directory_congregation
import congregationplaner.shared.generated.resources.directory_congregation_line
import congregationplaner.shared.generated.resources.directory_email_line
import congregationplaner.shared.generated.resources.directory_excluded
import congregationplaner.shared.generated.resources.directory_landline_line
import congregationplaner.shared.generated.resources.directory_mobile_line
import congregationplaner.shared.generated.resources.directory_speaker
import congregationplaner.shared.generated.resources.directory_talks_line
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import org.jetbrains.compose.resources.StringResource

/**
 * The information of an entry of the speaker list for the read-only view; for a saved speaker with [contact] for the
 * contact menu on the name (the first line).
 */
internal data class ReadOnlyView(val title: UiText, val lines: List<UiText>, val contact: SpeakerContact? = null)

/** How a speaker of the speaker list can be reached. */
internal fun VisitingSpeaker.contact(): SpeakerContact = SpeakerContact(mobilePhone, landlinePhone, email)

internal fun readOnlyView(editor: ExternalDirectoryEditor, directory: ExternalDirectory): ReadOnlyView = when (editor) {
    is ExternalDirectoryEditor.Circuit -> ReadOnlyView(
        UiText(Res.string.directory_circuit),
        listOf(rawText(editor.circuit.name)),
    )

    is ExternalDirectoryEditor.Congregation -> ReadOnlyView(
        UiText(Res.string.directory_congregation),
        listOf(
            rawText(editor.congregation.name),
            line(Res.string.directory_circuit_line, directory.circuitName(editor.congregation.circuitId)),
        ),
    )

    is ExternalDirectoryEditor.Speaker -> {
        val speaker = editor.speaker
        val congregation = directory.congregations.firstOrNull { it.id == speaker.congregationId }
        ReadOnlyView(
            UiText(Res.string.directory_speaker),
            listOfNotNull(
                rawText(speaker.displayName()),
                congregation?.let { line(Res.string.directory_congregation_line, it.name) },
                speaker.mobilePhone.takeIf(String::isNotBlank)?.let { line(Res.string.directory_mobile_line, it) },
                speaker.landlinePhone.takeIf(String::isNotBlank)?.let { line(Res.string.directory_landline_line, it) },
                speaker.email.takeIf(String::isNotBlank)?.let { line(Res.string.directory_email_line, it) },
                speaker.talkNumbers.takeIf {
                    it.isNotEmpty()
                }?.let { line(Res.string.directory_talks_line, it.toText()) },
                UiText(Res.string.directory_excluded).takeIf { speaker.excludedFromPlanning },
            ),
            // The saved state, not the current inputs.
            contact = editor.original?.contact(),
        )
    }
}

private fun rawText(text: String) = UiText(Res.string.raw_text, listOf(text))

private fun line(res: StringResource, value: String) = UiText(res, listOf(value))
