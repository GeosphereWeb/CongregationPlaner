package de.geosphere.congregationplaner.organization.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation

interface OrganizationRepository {
    /**
     * Reads the units of the level [level] below [parentIds]. The organization structure is readable before sign-in so
     * that a user can select their congregation.
     */
    suspend fun listUnits(level: OrgLevel, parentIds: List<String>): Result<List<OrgUnit>>
}

/** Remembers the selected congregation locally on the device so that it need not be chosen at every start. */
interface CongregationSelectionStore {
    fun load(): SelectedCongregation?

    fun save(selection: SelectedCongregation)

    fun clear()
}
