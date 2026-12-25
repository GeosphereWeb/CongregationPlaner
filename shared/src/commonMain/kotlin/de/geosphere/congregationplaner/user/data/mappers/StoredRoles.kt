package de.geosphere.congregationplaner.user.data.mappers

import de.geosphere.congregationplaner.user.domain.model.CongregationRole

/** The roles for the field `roles`: stably sorted by name. */
internal fun Set<CongregationRole>.toStoredRoles(): List<String> = map { it.name }.sorted()
