package de.geosphere.congregationplaner.release

import de.geosphere.congregationplaner.release.presentation.loadLibraries
import de.geosphere.congregationplaner.release.presentation.mergedByFamily
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class LibraryDefinitionsTest {
    @Test
    fun `the generated library list names a known library with its license`() = runTest {
        val libraries = assertNotNull(loadLibraries()).libraries

        assertTrue(libraries.size > 50, "only ${libraries.size} libraries")
        val coroutines = libraries.single { it.uniqueId == "org.jetbrains.kotlinx:kotlinx-coroutines-core" }
        assertEquals(listOf("Apache-2.0"), coroutines.licenses.map { it.spdxId })
        assertTrue(coroutines.licenses.single().licenseContent.orEmpty().isNotBlank())
    }

    @Test
    fun `the list covers what only the Android and desktop apps add`() = runTest {
        val ids = assertNotNull(loadLibraries()).libraries.map { it.uniqueId }

        assertTrue("androidx.work:work-runtime" in ids, "WorkManager of the Android app is missing")
        assertTrue("org.jetbrains.kotlinx:kotlinx-coroutines-swing" in ids, "Swing dispatcher of desktopApp is missing")
    }

    @Test
    fun `every open source license comes with its text`() = runTest {
        val withoutText = assertNotNull(loadLibraries()).licenses.filter { it.licenseContent.isNullOrBlank() }

        // Google's own SDK terms are only published as a web page; the entry links to it.
        assertEquals(emptyList(), withoutText.map { it.name }.filterNot { it in GOOGLE_TERMS })
    }

    @Test
    fun `merged entries have distinct ids, as the list uses them as keys`() = runTest {
        val ids = mergedByFamily(assertNotNull(loadLibraries())).libraries.map { it.uniqueId }

        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `every library in the list has a license`() = runTest {
        val withoutLicense = assertNotNull(loadLibraries()).libraries.filter { it.licenses.isEmpty() }

        assertEquals(emptyList(), withoutLicense.map { it.uniqueId })
    }

    private companion object {
        val GOOGLE_TERMS = setOf(
            "Android Software Development Kit License",
            "Play Core Software Development Kit Terms of Service",
            "Play Integrity API Terms of Service",
        )
    }
}
