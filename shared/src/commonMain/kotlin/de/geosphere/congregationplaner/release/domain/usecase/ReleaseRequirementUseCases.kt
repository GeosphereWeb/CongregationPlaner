package de.geosphere.congregationplaner.release.domain.usecase

import de.geosphere.congregationplaner.organization.domain.permission.OrganizationPermissionPolicy
import de.geosphere.congregationplaner.release.domain.model.AppVersion
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirement
import de.geosphere.congregationplaner.release.domain.model.comparableVersion
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow

private const val HTTPS = "https://"

/** The same limit as in the Firestore rules. */
private const val MAX_URL_LENGTH = 500

/** The requirement as stored, for the form that maintains it. */
@Inject
class ObserveReleaseRequirementUseCase(private val repository: ReleaseRequirementRepository) {
    operator fun invoke(): Flow<ReleaseRequirement?> = repository.observe()
}

/** Turns the input into a requirement, or fails with a message for the admin. */
@Inject
class CheckReleaseRequirementUseCase(private val build: BuildInfo) {
    operator fun invoke(minVersion: String, downloadUrl: String): Result<ReleaseRequirement> = runCatching {
        val requirement = ReleaseRequirement(minVersion.trim(), downloadUrl.trim())
        val minimum = requireNotNull(AppVersion.parse(requirement.minVersion)) {
            "Bitte die Version als X.Y.Z angeben, zum Beispiel 0.7.0."
        }
        // Otherwise the admin would lock out the very app that can lift the block.
        val own = build.comparableVersion
        require(own != null && minimum <= own) {
            "Die Mindestversion darf nicht höher sein als diese App (${build.version})."
        }
        val url = requirement.downloadUrl
        require(url.startsWith(HTTPS) && url.length > HTTPS.length) {
            "Der Download-Link muss mit https:// beginnen."
        }
        require(url.length <= MAX_URL_LENGTH) { "Der Download-Link ist zu lang." }
        requirement
    }
}

/** Only global admins set the requirement; the Firestore rules enforce that too. */
@Inject
class SaveReleaseRequirementUseCase(
    private val repository: ReleaseRequirementRepository,
    private val check: CheckReleaseRequirementUseCase,
    private val policy: OrganizationPermissionPolicy,
) {
    suspend operator fun invoke(user: AppUser, minVersion: String, downloadUrl: String): Result<Unit> {
        if (!policy.canManage(user)) {
            return Result.failure(IllegalStateException("Nur globale Admins dürfen die Mindestversion ändern."))
        }
        val requirement = check(minVersion, downloadUrl).getOrElse { return Result.failure(it) }
        return repository.save(requirement)
    }
}
