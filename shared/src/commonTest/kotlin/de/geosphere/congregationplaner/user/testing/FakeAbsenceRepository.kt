package de.geosphere.congregationplaner.user.testing

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.repository.AbsenceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/** In-memory [AbsenceRepository]; new absences get the ids `absence-1`, `absence-2` … */
internal class FakeAbsenceRepository(absences: List<Absence> = emptyList()) : AbsenceRepository {
    val absences = MutableStateFlow(absences)

    var addResult: Result<Unit> = Result.success(Unit)
    var deleteResult: Result<Unit> = Result.success(Unit)

    /** Lets [loadOf] fail with this error. */
    var loadError: Throwable? = null

    /** Lets [observeOf] fail with this error. */
    var observeError: Throwable? = null

    private var added = 0

    override fun observeAll(congregation: CongregationRef): Flow<List<Absence>> = absences

    override fun observeOf(congregation: CongregationRef, memberId: String): Flow<List<Absence>> =
        observeError?.let { error -> flow { throw error } }
            ?: absences.map { all -> all.filter { it.memberId == memberId } }

    override suspend fun loadOf(congregation: CongregationRef, memberId: String): List<Absence> {
        loadError?.let { throw it }
        return absences.value.filter { it.memberId == memberId }
    }

    override suspend fun add(congregation: CongregationRef, absence: Absence): Result<Absence> = addResult.map {
        val saved = absence.copy(id = "absence-${++added}")
        absences.value += saved
        saved
    }

    override suspend fun delete(congregation: CongregationRef, id: String): Result<Unit> = deleteResult.onSuccess {
        absences.value = absences.value.filterNot { it.id == id }
    }
}
