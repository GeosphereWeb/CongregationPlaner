package de.geosphere.congregationplaner.talk.domain.model

/** Warum die Varianten eines Vortrags nicht gespeichert werden können. */
enum class TalkVersionProblem { NO_VERSIONS, TOO_MANY, INVALID_TITLE, END_BEFORE_START, OVERLAP }

/** Die Varianten nach Beginn; eine ohne „Gültig ab“ steht vorn. */
fun List<TalkVersion>.sortedByStart(): List<TalkVersion> = sortedWith(compareBy(nullsFirst()) { it.validFrom })

/**
 * Prüft die Varianten eines Vortrags für Editor und Import: 1 bis [Talk.MAX_VERSIONS], Titel (getrimmt) 1 bis
 * [TalkSlot.MAX_TALK_TITLE_LENGTH] Zeichen, Ende nicht vor Beginn, keine Überschneidung. `null` heißt gültig.
 */
fun validateTalkVersions(versions: List<TalkVersion>): TalkVersionProblem? {
    val sorted = versions.sortedByStart()
    return when {
        versions.isEmpty() -> TalkVersionProblem.NO_VERSIONS
        versions.size > Talk.MAX_VERSIONS -> TalkVersionProblem.TOO_MANY
        versions.any {
            it.title.trim().let { title -> title.isEmpty() || title.length > TalkSlot.MAX_TALK_TITLE_LENGTH }
        } ->
            TalkVersionProblem.INVALID_TITLE
        versions.any { it.validFrom != null && it.validTo != null && it.validTo < it.validFrom } ->
            TalkVersionProblem.END_BEFORE_START
        sorted.zipWithNext().any { (earlier, later) ->
            earlier.validTo == null || later.validFrom == null || later.validFrom <= earlier.validTo
        } -> TalkVersionProblem.OVERLAP
        else -> null
    }
}
