package de.geosphere.congregationplaner.talk.domain.model

import de.geosphere.congregationplaner.user.domain.model.internationalNumber

/**
 * How a speaker can be reached: mobile and landline can each be called individually, WhatsApp exists only with a
 * mobile number, plus the e-mail. A number that cannot be dialled (no area code, too short) counts as not present.
 */
data class SpeakerContact(val mobilePhone: String = "", val landlinePhone: String = "", val email: String = "") {
    /** `tel:` link of the mobile number; `null` without a diallable mobile number. */
    val mobileCallUri: String? get() = callUri(mobilePhone)

    /** `tel:` link of the landline number; `null` without a diallable landline number. */
    val landlineCallUri: String? get() = callUri(landlinePhone)

    /**
     * The mobile number international without `+`, as WhatsApp expects it; `null` without a diallable mobile number.
     */
    val whatsAppNumber: String? get() = internationalNumber(mobilePhone)?.removePrefix("+")

    /** `wa.me` link of the mobile number; `null` without a diallable mobile number. */
    val whatsAppUri: String? get() = whatsAppNumber?.let { "https://wa.me/$it" }

    /** `mailto:` link; `null` without an address with `@`. */
    val mailUri: String? get() = email.trim().takeIf { '@' in it }?.let { "mailto:$it" }

    /** `true` if the speaker can be called or reached via WhatsApp. */
    val isReachable: Boolean get() = mobileCallUri != null || landlineCallUri != null

    /** `true` if there is any way to reach the speaker (phone, WhatsApp or e-mail). */
    val hasAnyChannel: Boolean get() = isReachable || mailUri != null

    /** `wa.me` link with prefilled [text]; `null` without a diallable mobile number. */
    fun whatsAppUri(text: String): String? = whatsAppUri?.let { "$it?text=${percentEncode(text)}" }

    private fun callUri(raw: String): String? = internationalNumber(raw)?.let { "tel:$it" }
}

private const val BYTE_MASK = 0xFF
private const val ASCII_LIMIT = 0x80
private const val HEX_RADIX = 16

// RFC 3986: unreserved characters stay, everything else is encoded as UTF-8 (blanks as %20).
private fun percentEncode(text: String): String = buildString {
    text.encodeToByteArray().forEach { byte ->
        val code = byte.toInt() and BYTE_MASK
        val char = code.toChar()
        if (code < ASCII_LIMIT && (char.isLetterOrDigit() || char in "-._~")) {
            append(char)
        } else {
            append('%').append(code.toString(HEX_RADIX).uppercase().padStart(2, '0'))
        }
    }
}
