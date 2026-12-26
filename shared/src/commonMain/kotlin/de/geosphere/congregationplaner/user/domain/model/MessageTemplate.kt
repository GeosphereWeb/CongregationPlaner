package de.geosphere.congregationplaner.user.domain.model

/**
 * A user's own WhatsApp template from `…/members/{uid}/settings/messageTemplates`. Placeholders such as `{Vorname}` are
 * filled by the talk planning when opening WhatsApp; in a list the first template is the default. With [attachCalendar]
 * a calendar entry of the talk goes along as a file.
 */
data class MessageTemplate(val name: String, val text: String, val attachCalendar: Boolean = false) {
    companion object {
        const val MAX_TEMPLATES = 10
        const val MAX_NAME_LENGTH = 40
        const val MAX_TEXT_LENGTH = 1000
    }
}

/** The placeholders replaced when opening WhatsApp; the values come from slot, speaker and user. */
enum class MessagePlaceholder(val key: String) {
    FIRST_NAME("{Vorname}"),
    LAST_NAME("{Nachname}"),
    WEEKDAY("{Wochentag}"),
    DATE("{Datum}"),
    YEAR("{Jahr}"),
    TIME("{Uhrzeit}"),
    TALK("{Vortrag}"),
    TALK_NUMBER("{Vortragsnummer}"),
    TALK_TITLE("{Vortragstitel}"),
    MY_FIRST_NAME("{MeinVorname}"),
    MY_LAST_NAME("{MeinNachname}"),
}

/** Applies while the user has not saved own templates. */
val DEFAULT_MESSAGE_TEMPLATES = listOf(
    MessageTemplate(
        "Anfrage",
        "Hallo {Vorname}, ich bin für die Vortragsplanung zuständig. Könntest du am {Wochentag}, {Datum} um " +
            "{Uhrzeit} Uhr bei uns den Vortrag „{Vortrag}“ halten? Viele Grüße, {MeinVorname} {MeinNachname}",
    ),
    MessageTemplate(
        "Erinnerung",
        "Hallo {Vorname}, ich möchte dich an deinen Vortrag „{Vortrag}“ am {Wochentag}, {Datum} um {Uhrzeit} Uhr " +
            "erinnern. Wir freuen uns auf dich! Viele Grüße, {MeinVorname}",
        attachCalendar = true,
    ),
    MessageTemplate(
        "Dank",
        "Hallo {Vorname}, vielen Dank für deinen Vortrag „{Vortrag}“ am {Datum}. Liebe Grüße, {MeinVorname}",
    ),
)

/** One to [MessageTemplate.MAX_TEMPLATES] templates with name and text within the allowed lengths. */
fun List<MessageTemplate>.isValidTemplateList(): Boolean = size in 1..MessageTemplate.MAX_TEMPLATES &&
    all { template ->
        template.name.trim().length in 1..MessageTemplate.MAX_NAME_LENGTH &&
            template.text.trim().length in 1..MessageTemplate.MAX_TEXT_LENGTH
    }

sealed class MessageTemplateException(message: String) : Exception(message) {
    class NotAllowed : MessageTemplateException("Vorlagen gibt es nur für Mitglieder mit eigenem Konto.")

    class Invalid :
        MessageTemplateException(
            "Bitte 1 bis ${MessageTemplate.MAX_TEMPLATES} Vorlagen mit Namen (bis ${MessageTemplate.MAX_NAME_LENGTH} " +
                "Zeichen) und Text (bis ${MessageTemplate.MAX_TEXT_LENGTH} Zeichen) angeben.",
        )
}
