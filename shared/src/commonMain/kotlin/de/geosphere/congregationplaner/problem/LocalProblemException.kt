package de.geosphere.congregationplaner.problem

/** A failure of this device or of a file; the UI translates [problem], the message is for logs. */
class LocalProblemException(val problem: LocalProblem, val detail: String = "") :
    IllegalStateException("$problem $detail".trim())

/** Raises [LocalProblemException]; usable wherever a value is expected. */
fun localProblem(problem: LocalProblem, detail: String = ""): Nothing = throw LocalProblemException(problem, detail)

enum class LocalProblem {
    SHEET_MISSING,
    NOT_XLSX,
    NO_SHEET,
    INVALID_XML,
    OPEN_FAILED,
    SAVE_FAILED,
    NEEDS_APP,
    GROUP_FAILED,
}
