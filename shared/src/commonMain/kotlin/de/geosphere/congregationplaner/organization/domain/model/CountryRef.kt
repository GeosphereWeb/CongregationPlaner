package de.geosphere.congregationplaner.organization.domain.model

/** Path of a country in the organization structure; below it lie talk list and week events (ADR-0034). */
data class CountryRef(val regionId: String, val subregionId: String, val branchId: String, val countryId: String) {
    val ids: List<String> get() = listOf(regionId, subregionId, branchId, countryId)

    val documentPath: String get() = "${OrgLevel.COUNTRY.collectionPath(ids.dropLast(1))}/$countryId"

    companion object {
        fun fromIds(ids: List<String>): CountryRef? {
            if (ids.size != OrgLevel.COUNTRY.ordinal + 1) return null
            val id = ids.iterator()
            return CountryRef(id.next(), id.next(), id.next(), id.next())
        }
    }
}

/** A country to choose, e.g. when the global admin maintains the talk list. */
data class CountryOption(val ref: CountryRef, val name: String) {
    val displayName: String get() = name.ifBlank { ref.countryId }
}

/**
 * The country selected first: that of the own congregation, otherwise the only existing one; with several and no own
 * congregation the user must choose.
 */
fun List<CountryOption>.preferredFor(congregation: CongregationRef?): CountryRef? =
    firstOrNull { it.ref == congregation?.country }?.ref ?: singleOrNull()?.ref
