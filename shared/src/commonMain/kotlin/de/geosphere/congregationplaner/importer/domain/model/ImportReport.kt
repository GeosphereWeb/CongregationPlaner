package de.geosphere.congregationplaner.importer.domain.model

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.import_report
import de.geosphere.congregationplaner.presentation.text.UiText

/** The result of writing a plan: what was written, what was left alone and what failed (with the reason). */
data class ImportReport(
    val created: Int = 0,
    val updated: Int = 0,
    val skipped: Int = 0,
    val failures: List<UiText> = emptyList(),
) {
    val description: UiText
        get() = UiText(Res.string.import_report, listOf(created, updated, skipped, failures.size))

    operator fun plus(other: ImportReport) = ImportReport(
        created + other.created,
        updated + other.updated,
        skipped + other.skipped,
        failures + other.failures,
    )
}
