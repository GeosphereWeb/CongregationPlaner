package de.geosphere.congregationplaner.importer.domain.export

import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.talk.domain.model.TalkReferenceException
import de.geosphere.congregationplaner.talk.domain.permission.TalkReferenceDataPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * Exports the talk list of [CountryRef] with all title versions, in the columns its import reads (ADR-0046). Only
 * global admins may, like the import of the list.
 */
@Inject
class ExportTalkCatalogUseCase(
    private val policy: TalkReferenceDataPolicy,
    private val catalog: TalkCatalogRepository,
) {
    suspend operator fun invoke(user: AppUser, country: CountryRef): Result<ExportFile> = try {
        if (!policy.canManage(user)) throw TalkReferenceException.NotAllowed()
        Result.success(
            ExportFile(
                "Export_tblVortaege.xlsx",
                exportTalkCatalog(catalog.observeTalks(country).first()),
                setOf(CATALOG_VALID_FROM, CATALOG_VALID_TO),
            ),
        )
    } catch (exception: CancellationException) {
        throw exception
    } catch (@Suppress("TooGenericExceptionCaught") exception: Exception) {
        Result.failure(exception)
    }
}
