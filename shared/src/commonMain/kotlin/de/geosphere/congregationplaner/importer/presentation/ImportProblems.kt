package de.geosphere.congregationplaner.importer.presentation

private const val MAX_SHOWN_PROBLEMS = 20

/** The first problems of an import; more do not fit on the screen sensibly. */
internal fun <T> List<T>.shownProblems(): List<T> = take(MAX_SHOWN_PROBLEMS)
