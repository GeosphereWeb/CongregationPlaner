package de.geosphere.congregationplaner.talk.domain.model

/** The name of the signed-in user for `{MeinVorname}` and `{MeinNachname}`. */
data class MessageSender(val firstName: String = "", val lastName: String = "")

/**
 * A filled-in template behind the WhatsApp swipe: [name] of the template, [uri] the finished `wa.me` link, [text] the
 * filled text, [phone] the number international without `+` and [calendar] the calendar entry if the template attaches
 * one.
 */
data class WhatsAppMessage(
    val name: String,
    val uri: String,
    val text: String = "",
    val phone: String = "",
    val calendar: CalendarFile? = null,
)
