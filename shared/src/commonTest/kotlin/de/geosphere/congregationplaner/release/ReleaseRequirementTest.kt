package de.geosphere.congregationplaner.release

import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.model.RequiredUpdate
import de.geosphere.congregationplaner.release.domain.model.requiredUpdateFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class ReleaseRequirementTest {
    private fun build(version: String, isDebug: Boolean = false) =
        BuildInfo(version, isDev = version.endsWith("-dev"), isDebug = isDebug, releases = emptyList())

    @Test
    fun `an app below the minimum needs the update`() = assertEquals(
        RequiredUpdate("0.6.0", "0.7.0", LINK),
        ReleaseRequirement("0.7.0", LINK).requiredUpdateFor(build("0.6.0")),
    )

    @Test
    fun `an app at or above the minimum is allowed`() {
        for (version in listOf("0.7.0", "0.7.1", "0.10.0", "1.0.0")) {
            assertNull(ReleaseRequirement("0.7.0", LINK).requiredUpdateFor(build(version)), version)
        }
    }

    @Test
    fun `a dev or debug build counts with its number`() {
        assertNull(ReleaseRequirement("0.5.2", LINK).requiredUpdateFor(build("0.5.2-dev")))
        assertNotNull(ReleaseRequirement("0.5.3", LINK).requiredUpdateFor(build("0.5.2-dev")))
        assertNotNull(ReleaseRequirement("0.5.3", LINK).requiredUpdateFor(build("0.5.2", isDebug = true)))
    }

    @Test
    fun `unreadable versions never block`() {
        assertNull(ReleaseRequirement("0.7", LINK).requiredUpdateFor(build("0.6.0")))
        assertNull(ReleaseRequirement("99999999999.0.0", LINK).requiredUpdateFor(build("0.6.0")))
        assertNull(ReleaseRequirement("0.7.0", LINK).requiredUpdateFor(build("unreleased")))
    }

    private companion object {
        const val LINK = "https://1drv.ms/f/x"
    }
}
