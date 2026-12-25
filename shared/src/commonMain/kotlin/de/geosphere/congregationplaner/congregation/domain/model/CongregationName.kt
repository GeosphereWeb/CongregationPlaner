package de.geosphere.congregationplaner.congregation.domain.model

/**
 * The name of a congregation is unique per circuit. Uniqueness is enforced by the name document
 * `uniqueCongregationNames/{key}` below the circuit (Firestore rules); [key] mirrors the rule.
 */
object CongregationName {
    const val MAX_LENGTH = 100

    private val blanks = Regex("\\s+")

    // Visible characters only, starting with a letter or digit, single ASCII blanks between words; the same
    // pattern as isValidCongregationName in the rules. Keeps invisible look-alikes (zero width, non-breaking space)
    // out of names (CP-243).
    private val allowed = Regex("^[\\p{L}\\p{N}][\\p{L}\\p{N}.,()'&-]*( [\\p{L}\\p{N}.,()'&-]+)*$")

    /** Key of the name: trimmed, lower case, blanks collapsed. */
    fun key(name: String): String = name.trim().lowercase().replace(blanks, " ")

    /** The error of an invalid name, or `null` if it fits. */
    fun validate(name: String): CongregationException? = when {
        name.isBlank() -> CongregationException.MissingName()
        name.trim().length > MAX_LENGTH -> CongregationException.NameTooLong()
        !allowed.matches(name.trim()) -> CongregationException.InvalidName()
        else -> null
    }
}

/** Domain errors when creating and renaming; the messages are shown directly in the UI. */
sealed class CongregationException(message: String) : Exception(message) {
    class NotAllowed : CongregationException("Dafür fehlt dir die Berechtigung.")

    class MissingName : CongregationException("Bitte gib einen Versammlungsnamen ein.")

    class NameTooLong :
        CongregationException("Der Versammlungsname darf höchstens ${CongregationName.MAX_LENGTH} Zeichen lang sein.")

    class InvalidName :
        CongregationException(
            "Der Versammlungsname darf nur Buchstaben, Ziffern, Leerzeichen und . , ( ) ' & - enthalten.",
        )

    class NameTaken : CongregationException("In diesem Kreis gibt es schon eine Versammlung mit diesem Namen.")

    class InvalidEventHorizon :
        CongregationException(
            "Der Zeitraum für besondere Ereignisse muss 1 bis ${EventHorizon.Unit.DAYS.max} Tage oder " +
                "1 bis ${EventHorizon.Unit.MONTHS.max} Monate betragen.",
        )

    class EmailNotVerified :
        CongregationException("Bitte bestätige zuerst deine E-Mail-Adresse, bevor du eine Versammlung anlegst.")
}

/** The user who becomes the first, approved admin of a new congregation. */
data class NewCongregationAdmin(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val firstName: String,
    val lastName: String,
    val emailVerified: Boolean,
)
