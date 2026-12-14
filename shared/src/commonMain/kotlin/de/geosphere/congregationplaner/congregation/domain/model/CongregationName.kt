package de.geosphere.congregationplaner.congregation.domain.model

/**
 * Der Name einer Versammlung ist pro Kreis eindeutig. Die Eindeutigkeit erzwingt das Namensdokument
 * `uniqueCongregationNames/{key}` unter dem Kreis (Firestore-Regeln); [key] bildet die Regel nach.
 */
object CongregationName {
    const val MAX_LENGTH = 100

    private val blanks = Regex("\\s+")

    // Visible characters only, starting with a letter or digit, single ASCII blanks between words; the same
    // pattern as isValidCongregationName in the rules. Keeps invisible look-alikes (zero width, non-breaking space)
    // out of names (CP-243).
    private val allowed = Regex("^[\\p{L}\\p{N}][\\p{L}\\p{N}.,()'&-]*( [\\p{L}\\p{N}.,()'&-]+)*$")

    /** Schlüssel des Namens: getrimmt, klein geschrieben, Leerzeichen zusammengezogen. */
    fun key(name: String): String = name.trim().lowercase().replace(blanks, " ")

    /** Der Fehler eines ungültigen Namens oder `null`, wenn er passt. */
    fun validate(name: String): CongregationException? = when {
        name.isBlank() -> CongregationException.MissingName()
        name.trim().length > MAX_LENGTH -> CongregationException.NameTooLong()
        !allowed.matches(name.trim()) -> CongregationException.InvalidName()
        else -> null
    }
}

/** Fachliche Fehler beim Anlegen und Umbenennen; die Nachrichten werden direkt in der UI angezeigt. */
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

/** Der Nutzer, der mit einer neuen Versammlung zu deren erstem, freigegebenen Admin wird. */
data class NewCongregationAdmin(
    val uid: String,
    val email: String?,
    val displayName: String?,
    val firstName: String,
    val lastName: String,
    val emailVerified: Boolean,
)
