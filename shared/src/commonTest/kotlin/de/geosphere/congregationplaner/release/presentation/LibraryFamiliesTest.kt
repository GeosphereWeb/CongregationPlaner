package de.geosphere.congregationplaner.release.presentation

import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import kotlin.test.Test
import kotlin.test.assertEquals

class LibraryFamiliesTest {
    private val apache = License("Apache License 2.0", null, null, "Apache-2.0", "apache text", "apache")
    private val mit = License("MIT License", null, null, "MIT", "mit text", "mit")

    private fun library(id: String, name: String, license: License, version: String = "1.0") = Library(
        uniqueId = id,
        artifactVersion = version,
        name = name,
        description = null,
        website = null,
        developers = emptyList(),
        organization = null,
        scm = null,
        licenses = setOf(license),
    )

    @Test
    fun `libraries of one family with the same license become one entry naming its parts`() {
        val libs = Libs(
            listOf(
                library("androidx.compose.ui:ui", "Compose UI", apache),
                library("androidx.compose.ui:ui-text", "Compose UI Text", apache, version = "1.1"),
            ),
            setOf(apache),
        )

        val merged = mergedByFamily(libs).libraries

        assertEquals(1, merged.size)
        assertEquals("androidx.compose.ui", merged.single().name)
        assertEquals("Compose UI, Compose UI Text", merged.single().description)
        assertEquals(null, merged.single().artifactVersion)
        assertEquals(setOf(apache), merged.single().licenses)
    }

    @Test
    fun `one family under two licenses gives two entries with distinct ids`() {
        val libs = Libs(
            listOf(
                library("com.google.firebase:a", "A", apache),
                library("com.google.firebase:b", "B", apache),
                library("com.google.firebase:c", "C", mit),
                library("com.google.firebase:d", "D", mit),
            ),
            setOf(apache, mit),
        )

        val ids = mergedByFamily(libs).libraries.map { it.uniqueId }

        assertEquals(2, ids.size)
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `a single library and a family member under another license stay separate`() {
        val libs = Libs(
            listOf(
                library("org.example:alpha", "Alpha", apache),
                library("org.example:beta", "Beta", mit),
                library("com.single:lib", "Single", apache),
            ),
            setOf(apache, mit),
        )

        val merged = mergedByFamily(libs).libraries

        assertEquals(listOf("Alpha", "Beta", "Single"), merged.map { it.name })
        assertEquals("1.0", merged.first { it.name == "Single" }.artifactVersion)
    }
}
