package de.geosphere.congregationplaner.talk.domain.model

/**
 * A circuit from the directory of external speakers (`…/congregation/{id}/externalCircuits/{id}`). The planner
 * maintains the directory themselves; it has nothing to do with the organization structure of the app. [id] is empty
 * while the circuit is not saved yet.
 */
data class ExternalCircuit(val id: String = "", val name: String)

/** A congregation of an [ExternalCircuit] (`…/externalCongregations/{id}`). */
data class ExternalCongregation(val id: String = "", val circuitId: String, val name: String)

/**
 * A speaker of an [ExternalCongregation] (`…/visitingSpeakers/{id}`) who is available for talk planning.
 *
 * @param talkNumbers Numbers of the talks from the talk list that the speaker gives.
 * @param ranking Rating of the speaker in half stars, 0 (not rated) to [MAX_RANKING] (= [STARS] stars);
 *   7 means 3.5 stars.
 * @param excludedFromPlanning The planner no longer offers the speaker for selection; existing slots remain.
 */
data class VisitingSpeaker(
    val id: String = "",
    val congregationId: String,
    val lastName: String,
    val firstName: String = "",
    val mobilePhone: String = "",
    val landlinePhone: String = "",
    val email: String = "",
    val talkNumbers: List<Int> = emptyList(),
    val ranking: Int = 0,
    val excludedFromPlanning: Boolean = false,
) {
    companion object {
        const val MAX_NAME_LENGTH = 100
        const val MAX_PHONE_LENGTH = 30
        const val MAX_EMAIL_LENGTH = 200
        const val MAX_TALKS = 200
        const val STARS = 5
        const val MAX_RANKING = STARS * 2
    }
}

/** The whole directory as shown by the maintenance and the speaker picker. */
data class ExternalDirectory(
    val circuits: List<ExternalCircuit> = emptyList(),
    val congregations: List<ExternalCongregation> = emptyList(),
    val speakers: List<VisitingSpeaker> = emptyList(),
)

sealed class ExternalDirectoryException(message: String) : Exception(message) {
    class NotAllowed : ExternalDirectoryException("Du darfst die externen Redner nicht bearbeiten.")

    class InvalidCircuit :
        ExternalDirectoryException(
            "Der Kreis ist ungültig: Name erforderlich, höchstens ${VisitingSpeaker.MAX_NAME_LENGTH} Zeichen.",
        )

    class InvalidCongregation :
        ExternalDirectoryException(
            "Die Versammlung ist ungültig: Name und Kreis erforderlich, Name mit höchstens " +
                "${VisitingSpeaker.MAX_NAME_LENGTH} Zeichen.",
        )

    class InvalidSpeaker :
        ExternalDirectoryException(
            "Der Redner ist ungültig: Familienname und Versammlung erforderlich, Namen mit höchstens " +
                "${VisitingSpeaker.MAX_NAME_LENGTH} Zeichen, Telefonnummern bis " +
                "${VisitingSpeaker.MAX_PHONE_LENGTH} und E-Mail bis ${VisitingSpeaker.MAX_EMAIL_LENGTH} Zeichen, " +
                "Bewertung 0 bis ${VisitingSpeaker.STARS} Sterne in halben Schritten.",
        )

    class CircuitNotEmpty : ExternalDirectoryException("Der Kreis hat noch Versammlungen. Entferne sie zuerst.")

    class CongregationNotEmpty : ExternalDirectoryException("Die Versammlung hat noch Redner. Entferne sie zuerst.")
}
