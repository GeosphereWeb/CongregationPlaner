package de.geosphere.congregationplaner.user.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.AdminContact

/** Access to the names of the admins of a congregation (`…/congregation/{id}/adminContacts/{uid}`). */
interface AdminContactRepository {
    /** Reads the admin contacts from the server; users who are not yet approved may do this too. */
    suspend fun getAdminContacts(congregation: CongregationRef): Result<List<AdminContact>>

    suspend fun putAdminContact(congregation: CongregationRef, contact: AdminContact): Result<Unit>

    /** Deletes the contact; a non-existing contact is no error. */
    suspend fun deleteAdminContact(congregation: CongregationRef, uid: String): Result<Unit>
}
