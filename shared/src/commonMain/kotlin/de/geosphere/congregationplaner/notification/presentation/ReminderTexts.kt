package de.geosphere.congregationplaner.notification.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.channel_announcements
import congregationplaner.shared.generated.resources.channel_talk_planning
import congregationplaner.shared.generated.resources.reminder_last_attempt
import congregationplaner.shared.generated.resources.reminder_no_contact
import congregationplaner.shared.generated.resources.reminder_no_speaker
import congregationplaner.shared.generated.resources.reminder_not_informed
import congregationplaner.shared.generated.resources.reminder_request_open
import congregationplaner.shared.generated.resources.reminder_requests_title
import congregationplaner.shared.generated.resources.reminder_speaker_title
import congregationplaner.shared.generated.resources.reminder_the_speaker
import de.geosphere.congregationplaner.notification.domain.model.NotificationCategory
import de.geosphere.congregationplaner.notification.domain.usecase.RequestReminderCheck
import de.geosphere.congregationplaner.notification.domain.usecase.SpeakerReminderCheck
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.load
import de.geosphere.congregationplaner.talk.presentation.common.inlineTextRes
import de.geosphere.congregationplaner.talk.presentation.common.textRes
import kotlinx.datetime.LocalDate
import kotlinx.datetime.number
import org.jetbrains.compose.resources.getString

/** One line per request, e.g. "Burger, Marc: call 15.12. – not reached". */
internal fun RequestReminderCheck.lines(): List<UiText> = due.map { open ->
    val name: Any = open.speakerDisplayName ?: UiText(Res.string.reminder_no_speaker)
    val last = open.request.contactAttempts.maxByOrNull { it.date }
    if (last == null) {
        UiText(Res.string.reminder_no_contact, listOf(name))
    } else {
        val arguments =
            listOf(name, UiText(last.kind.textRes), last.date.shortText(), UiText(last.result.inlineTextRes))
        UiText(Res.string.reminder_last_attempt, arguments)
    }
}

/** One line per open slot, e.g. "22.11.2026: Muster, Max has not been informed yet.". */
internal fun SpeakerReminderCheck.lines(): List<UiText> = open.map { slot ->
    val speaker: Any = slot.speakerDisplayName ?: UiText(Res.string.reminder_the_speaker)
    val text = if (slot.isRequested) Res.string.reminder_request_open else Res.string.reminder_not_informed
    UiText(text, listOf("${slot.date.shortText()}${slot.date.year}", speaker))
}

suspend fun RequestReminderCheck.title(): String = getString(Res.string.reminder_requests_title)

suspend fun RequestReminderCheck.body(): String = lines().map { it.load() }.joinToString("\n")

suspend fun SpeakerReminderCheck.title(): String = getString(Res.string.reminder_speaker_title)

suspend fun SpeakerReminderCheck.body(): String = lines().map { it.load() }.joinToString("\n")

/** Name of the Android notification channel. */
suspend fun NotificationCategory.channelName(): String = getString(
    when (this) {
        NotificationCategory.TALK_PLANNING -> Res.string.channel_talk_planning
        NotificationCategory.ANNOUNCEMENT -> Res.string.channel_announcements
    },
)

/** "15.12." */
private fun LocalDate.shortText(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}."
