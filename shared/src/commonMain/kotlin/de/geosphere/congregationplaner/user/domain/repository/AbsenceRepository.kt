package de.geosphere.congregationplaner.user.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.Absence
import kotlinx.coroutines.flow.Flow

/** Access to the absences of a congregation (ADR-0060). */
interface AbsenceRepository {
    /** All absences; the rules allow this to admins, planners and talk helpers. */
    fun observeAll(congregation: CongregationRef): Flow<List<Absence>>

    /** The absences of one member, which the member may read too. */
    fun observeOf(congregation: CongregationRef, memberId: String): Flow<List<Absence>>

    /** One-time read from the server of all absences of one member. */
    suspend fun loadOf(congregation: CongregationRef, memberId: String): List<Absence>

    /** Creates the absence and returns it with its id; absences are never changed. */
    suspend fun add(congregation: CongregationRef, absence: Absence): Result<Absence>

    suspend fun delete(congregation: CongregationRef, id: String): Result<Unit>
}
