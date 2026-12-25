package de.geosphere.congregationplaner.congregation.domain.usecase

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.congregation.domain.model.CongregationException
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.domain.model.CongregationName
import de.geosphere.congregationplaner.congregation.domain.model.NewCongregationAdmin
import de.geosphere.congregationplaner.congregation.domain.repository.CongregationMetadataRepository
import de.geosphere.congregationplaner.user.domain.model.toNameProfile
import dev.zacsweers.metro.Inject

/**
 * A signed-in user creates a congregation in the circuit [circuitIds] during sign-in and becomes its first, approved
 * admin [firstAdmin] (ADR-0018). This requires a confirmed e-mail address; the name must be free in the circuit.
 */
@Inject
class CreateOwnCongregationUseCase(private val repository: CongregationMetadataRepository) {
    suspend operator fun invoke(
        circuitIds: List<String>,
        name: String,
        firstAdmin: NewCongregationAdmin,
    ): Result<CongregationMetadata> {
        if (!firstAdmin.emailVerified) return Result.failure(CongregationException.EmailNotVerified())
        return repository.createWithFreeName(circuitIds, name, createdBy = firstAdmin.uid, firstAdmin = firstAdmin)
    }

    /** As above; the signed-in [user] becomes the first admin, their display name provides first and last name. */
    suspend operator fun invoke(
        circuitIds: List<String>,
        name: String,
        user: FirebaseUser,
    ): Result<CongregationMetadata> = invoke(circuitIds, name, user.toFirstAdmin())

    /** The entered name, cut to the allowed length. */
    fun limitName(name: String): String = name.take(CongregationName.MAX_LENGTH)
}

private fun FirebaseUser.toFirstAdmin(): NewCongregationAdmin {
    val names = displayName.toNameProfile()
    return NewCongregationAdmin(
        uid = uid,
        email = email,
        displayName = displayName,
        firstName = names.firstName,
        lastName = names.lastName,
        emailVerified = emailVerified,
    )
}
