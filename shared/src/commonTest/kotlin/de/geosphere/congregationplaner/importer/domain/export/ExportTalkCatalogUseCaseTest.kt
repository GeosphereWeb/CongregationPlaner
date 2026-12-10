package de.geosphere.congregationplaner.importer.domain.export

import de.geosphere.congregationplaner.organization.testing.testCountry
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkReferenceException
import de.geosphere.congregationplaner.talk.domain.permission.TalkReferenceDataPolicy
import de.geosphere.congregationplaner.talk.testing.FakeTalkCatalogRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class ExportTalkCatalogUseCaseTest {
    private val admin = AppUser(uid = "a", approved = true, isGlobalAdmin = true)
    private val planner = AppUser(
        uid = "p",
        approved = true,
        roles = setOf(CongregationRole.TALK_PLANNER),
        congregation = testCongregation,
    )
    private val catalog = FakeTalkCatalogRepository(listOf(Talk(12, "Zwölf")))
    private val export = ExportTalkCatalogUseCase(TalkReferenceDataPolicy(), catalog)

    @Test
    fun `the global admin exports the list of the chosen country with its date columns`() = runTest {
        val file = export(admin, testCountry.ref).getOrThrow()

        assertEquals("Export_tblVortaege.xlsx", file.fileName)
        assertEquals(setOf("Gültig ab", "Gültig bis"), file.dateHeaders)
        assertEquals(listOf(testCountry.ref), catalog.countries)
        assertEquals("Zwölf", file.table.rows.single().text("Titel"))
    }

    @Test
    fun `a talk planner may not export the talk list`() = runTest {
        assertIs<TalkReferenceException.NotAllowed>(export(planner, testCountry.ref).exceptionOrNull())
    }
}
