package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.repository.AbsenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.datetime.LocalDate

expect fun createAbsenceRepository(): AbsenceRepository

internal const val ABSENCES_SUBCOLLECTION = "absences"
internal const val ABSENCE_MEMBER_FIELD = "memberId"
internal const val ABSENCE_FROM_FIELD = "from"
internal const val ABSENCE_TO_FIELD = "to"

internal val CongregationRef.absencesPath: String get() = "$documentPath/$ABSENCES_SUBCOLLECTION"

/** `null` for a broken document so that it does not block the others. */
internal fun absenceOf(id: String, memberId: String?, from: String?, to: String?): Absence? = runCatching {
    Absence(id, memberId!!, LocalDate.parse(from!!), LocalDate.parse(to!!))
}.getOrNull()

fun unavailableAbsenceRepository(platform: String): AbsenceRepository = object : AbsenceRepository {
    private fun error() = UnsupportedOperationException("Firestore is not configured for $platform.")

    override fun observeAll(congregation: CongregationRef): Flow<List<Absence>> = flow { throw error() }

    override fun observeOf(congregation: CongregationRef, memberId: String): Flow<List<Absence>> =
        observeAll(congregation)

    override suspend fun loadOf(congregation: CongregationRef, memberId: String): List<Absence> = throw error()

    override suspend fun add(congregation: CongregationRef, absence: Absence): Result<Absence> = Result.failure(error())

    override suspend fun delete(congregation: CongregationRef, id: String): Result<Unit> = Result.failure(error())
}
