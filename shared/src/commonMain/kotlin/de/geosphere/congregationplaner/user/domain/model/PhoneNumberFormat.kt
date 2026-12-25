package de.geosphere.congregationplaner.user.domain.model

/**
 * Formats a German phone number in national grouping: area code and subscriber number separated by a blank, e.g.
 * "0170 1234567", "030 123456", "0201 123456" or "+49 170 1234567".
 *
 * Mobile numbers (015/016/017) are separated after four digits, landline numbers after the local network code from the
 * Bundesnetzagentur area code directory ([GERMAN_AREA_CODES]); if several match, the longest applies (e.g. 02129 Haan
 * before 0212 Solingen). Other numbers (special numbers, abroad except +49) stay unchanged.
 *
 * Only inputs of digits (optionally with a leading "+") are reformatted; if the input already contains separators, the
 * user set them and it stays as it is. If the number would become longer than allowed, it also stays unchanged.
 */
fun formatPhoneNumber(raw: String): String {
    val input = raw.trim()
    if (!PLAIN_NUMBER.matches(input)) return input
    val formatted = when {
        input.startsWith(INTERNATIONAL_PREFIX) -> formatNational("0" + input.drop(INTERNATIONAL_PREFIX.length))
            ?.let { "$INTERNATIONAL_PREFIX ${it.drop(1)}" }
        input.startsWith("0") -> formatNational(input)
        else -> null
    }
    return formatted?.takeIf { it.length <= MemberProfile.MAX_PHONE_LENGTH } ?: input
}

private const val INTERNATIONAL_PREFIX = "+49"
private val PLAIN_NUMBER = Regex("^\\+?[0-9]+$")
private val MOBILE_PREFIXES = listOf("015", "016", "017")
private const val MOBILE_PREFIX_LENGTH = 4
private const val MIN_AREA_CODE_LENGTH = 2
private const val MAX_AREA_CODE_LENGTH = 5

/** "01701234567" → "0170 1234567", "0201123456" → "0201 123456"; `null` without a recognisable area code. */
private fun formatNational(number: String): String? {
    val prefixLength = if (MOBILE_PREFIXES.any(number::startsWith)) MOBILE_PREFIX_LENGTH else areaCodeLength(number)
    if (prefixLength == null || number.length <= prefixLength) return null
    return "${number.take(prefixLength)} ${number.drop(prefixLength)}"
}

/** Length of the longest matching local network code including the leading 0, otherwise `null`. */
private fun areaCodeLength(number: String): Int? {
    val digits = number.drop(1)
    return (MAX_AREA_CODE_LENGTH downTo MIN_AREA_CODE_LENGTH)
        .firstOrNull { length -> digits.length > length && digits.take(length) in GERMAN_AREA_CODES }
        ?.plus(1)
}

/**
 * The number international with "+" without separators ("0170 1234567" → "+491701234567", "0043 660 1" → "+436601");
 * `null` if it has no area code or is too short.
 */
fun internationalNumber(raw: String): String? {
    val compact = raw.filter { it.isDigit() || it == '+' }
    val digits = compact.filter(Char::isDigit)
    val number = when {
        compact.startsWith("00") -> digits.drop(2)
        compact.startsWith(INTERNATIONAL_PREFIX) || compact.startsWith("+") -> digits
        compact.startsWith("0") -> "49" + digits.drop(1)
        else -> return null
    }
    return number.takeIf { it.length >= MIN_INTERNATIONAL_DIGITS }?.let { "+$it" }
}

private const val MIN_INTERNATIONAL_DIGITS = 8

/** Kind of a phone number, recognised by the area code. */
enum class PhoneKind {
    MOBILE,
    LANDLINE,
    UNKNOWN,
}

/** Mobile (015/016/017), landline (known local network code) or unknown; separators and +49 are allowed. */
fun phoneKind(raw: String): PhoneKind {
    val national = nationalDigits(raw) ?: return PhoneKind.UNKNOWN
    return when {
        MOBILE_PREFIXES.any(national::startsWith) -> PhoneKind.MOBILE
        areaCodeLength(national) != null -> PhoneKind.LANDLINE
        else -> PhoneKind.UNKNOWN
    }
}

/** The local network name for the area code of a landline number, e.g. "Essen" for "0201 123456"; otherwise `null`. */
fun areaName(raw: String): String? {
    if (phoneKind(raw) != PhoneKind.LANDLINE) return null
    val national = nationalDigits(raw) ?: return null
    val length = areaCodeLength(national) ?: return null
    return GERMAN_AREA_NAMES[national.substring(1, length)]
}

/** The number national without separators ("+49 201 1" → "02011"); `null` if it does not start German. */
private fun nationalDigits(raw: String): String? {
    val compact = raw.filter { it.isDigit() || it == '+' }
    val digits = compact.filter(Char::isDigit)
    return when {
        compact.startsWith(INTERNATIONAL_PREFIX) -> "0" + digits.drop(INTERNATIONAL_PREFIX.length - 1)
        compact.startsWith("0") -> digits
        else -> null
    }
}
