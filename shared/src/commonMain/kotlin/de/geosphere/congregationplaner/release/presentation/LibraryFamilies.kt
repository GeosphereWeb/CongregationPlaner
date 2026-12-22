package de.geosphere.congregationplaner.release.presentation

import com.mikepenz.aboutlibraries.Libs

/**
 * One entry per library family (Maven group) and license, e.g. „androidx.compose.ui“ for all its parts; the
 * description names the parts. Every license stays in the list, it only gets shorter. Sorted by name.
 */
internal fun mergedByFamily(libs: Libs): Libs {
    val families = libs.libraries.groupBy { it.uniqueId.substringBefore(':') to it.licenses }
    val merged = families.map { (key, parts) ->
        if (parts.size == 1) {
            parts.single()
        } else {
            parts.first().copy(
                // A family can appear once per license; the list uses the id as key, so it names the licenses too.
                uniqueId = key.first + key.second.joinToString(",", prefix = ":") { it.hash },
                artifactVersion = null,
                name = key.first,
                description = parts.joinToString(", ") { it.name },
            )
        }
    }
    return Libs(merged.sortedBy { it.name.lowercase() }, libs.licenses)
}
