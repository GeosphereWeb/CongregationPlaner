package de.geosphere.congregationplaner.release

import de.geosphere.congregationplaner.organization.domain.permission.OrganizationPermissionPolicy
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.usecase.CheckReleaseRequirementUseCase
import de.geosphere.congregationplaner.release.domain.usecase.SaveReleaseRequirementUseCase
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SaveReleaseRequirementUseCaseTest {
    private val admin = AppUser(uid = "admin", isGlobalAdmin = true)
    private val repository = FakeReleaseRequirementRepository()

    private fun useCase(version: String = "0.7.0") = SaveReleaseRequirementUseCase(
        repository,
        CheckReleaseRequirementUseCase(BuildInfo(version, isDev = false, isDebug = false, releases = emptyList())),
        OrganizationPermissionPolicy(),
    )

    private suspend fun errorFor(minVersion: String, downloadUrl: String = LINK, version: String = "0.7.0"): String? =
        useCase(version)(admin, minVersion, downloadUrl).exceptionOrNull()?.message
            .also { assertNull(repository.stored.value) }

    @Test
    fun `only complete version numbers are accepted`() = runTest {
        for (text in listOf("", "0.7", "0.7.0-dev", "1000.0.0", "neu")) {
            assertEquals("Bitte die Version als X.Y.Z angeben, zum Beispiel 0.7.0.", errorFor(text), text)
        }
    }

    @Test
    fun `the minimum must not lock out the admins own app`() = runTest {
        assertEquals("Die Mindestversion darf nicht höher sein als diese App (0.7.0).", errorFor("0.7.1"))
        assertEquals(
            "Die Mindestversion darf nicht höher sein als diese App (unreleased).",
            errorFor("0.0.1", version = "unreleased"),
        )
    }

    @Test
    fun `a dev build may require its own number`() = runTest {
        assertTrue(useCase("0.7.0-dev")(admin, "0.7.0", LINK).isSuccess)
    }

    @Test
    fun `the link must be a short https address`() = runTest {
        for (link in listOf("", "http://x", "https://")) {
            assertEquals("Der Download-Link muss mit https:// beginnen.", errorFor("0.7.0", link), link)
        }
        assertEquals("Der Download-Link ist zu lang.", errorFor("0.7.0", "https://" + "x".repeat(493)))
    }

    @Test
    fun `only global admins may set the minimum`() = runTest {
        val congregationAdmin =
            AppUser(uid = "ca", approved = true, roles = setOf(CongregationRole.CONGREGATION_ADMIN))

        assertTrue(useCase()(congregationAdmin, "0.7.0", LINK).isFailure)
        assertNull(repository.stored.value)
    }

    @Test
    fun `pasted spaces are removed`() = runTest {
        assertTrue(useCase()(admin, " 0.7.0 ", " $LINK\n").isSuccess)
        assertEquals(ReleaseRequirement("0.7.0", LINK), repository.stored.value)
    }

    private companion object {
        const val LINK = "https://1drv.ms/f/x"
    }
}
