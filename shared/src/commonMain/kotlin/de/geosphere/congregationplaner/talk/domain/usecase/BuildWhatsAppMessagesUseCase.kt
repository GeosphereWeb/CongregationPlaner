package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.talk.domain.model.MessageSender
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import de.geosphere.congregationplaner.talk.domain.model.talkLabel
import de.geosphere.congregationplaner.user.domain.model.MessagePlaceholder
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.number

private val WEEKDAYS = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag")

/**
 * Je Vorlage der WhatsApp-Link mit ausgefülltem Text, die Standardvorlage zuerst; leer, wenn sich der Redner nicht per
 * WhatsApp erreichen lässt. Unbekannte Platzhalter bleiben stehen, fehlende Werte (z. B. der Vorname eines frei
 * eingetragenen Redners) sind leer. Vorlagen mit Kalender-Schalter bekommen den Termin als Datei dazu.
 */
@Inject
class BuildWhatsAppMessagesUseCase(private val buildCalendarFile: BuildTalkCalendarFileUseCase) {
    @Suppress("LongParameterList") // the slot, its people and the congregation all feed the message
    operator fun invoke(
        slot: TalkSlot,
        contact: SpeakerContact?,
        templates: List<MessageTemplate>,
        sender: MessageSender,
        congregation: CongregationMetadata?,
        stamp: LocalDate,
    ): List<WhatsAppMessage> {
        val phone = contact?.whatsAppNumber ?: return emptyList()
        val values = values(slot, sender)
        val calendar by lazy { buildCalendarFile(slot, congregation, stamp) }
        return templates.mapNotNull { template ->
            val text = fill(template.text, values)
            contact.whatsAppUri(text)?.let { uri ->
                WhatsAppMessage(template.name, uri, text, phone, calendar.takeIf { template.attachCalendar })
            }
        }
    }

    internal fun fill(text: String, values: Map<MessagePlaceholder, String>): String =
        values.entries.fold(text) { filled, (placeholder, value) -> filled.replace(placeholder.key, value) }

    internal fun values(slot: TalkSlot, sender: MessageSender): Map<MessagePlaceholder, String> = mapOf(
        MessagePlaceholder.FIRST_NAME to slot.speakerFirstName.orEmpty(),
        MessagePlaceholder.LAST_NAME to slot.speakerLastName.orEmpty(),
        MessagePlaceholder.WEEKDAY to WEEKDAYS[slot.date.dayOfWeek.isoDayNumber - 1],
        MessagePlaceholder.DATE to
            "${slot.date.day.twoDigits()}.${slot.date.month.number.twoDigits()}.${slot.date.year}",
        MessagePlaceholder.YEAR to slot.date.year.toString(),
        MessagePlaceholder.TIME to "${slot.time.hour.twoDigits()}:${slot.time.minute.twoDigits()}",
        MessagePlaceholder.TALK to slot.talkLabel().orEmpty(),
        MessagePlaceholder.TALK_NUMBER to slot.talkNumber?.toString().orEmpty(),
        MessagePlaceholder.TALK_TITLE to slot.talkTitle.orEmpty(),
        MessagePlaceholder.MY_FIRST_NAME to sender.firstName,
        MessagePlaceholder.MY_LAST_NAME to sender.lastName,
    )
}

private fun Int.twoDigits(): String = toString().padStart(2, '0')
