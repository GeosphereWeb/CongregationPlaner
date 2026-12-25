package de.geosphere.congregationplaner.talk.domain.model

/** Why the versions of a talk cannot be saved. */
enum class TalkVersionProblem { NO_VERSIONS, TOO_MANY, INVALID_TITLE, END_BEFORE_START, OVERLAP }

/** The versions by start; one without "valid from" comes first. */
fun List<TalkVersion>.sortedByStart(): List<TalkVersion> = sortedWith(compareBy(nullsFirst()) { it.validFrom })

/**
 * Checks the versions of a talk for editor and import: 1 to [Talk.MAX_VERSIONS], title (trimmed) 1 to
 * [TalkSlot.MAX_TALK_TITLE_LENGTH] characters, end not before start, no overlap. `null` means valid.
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
