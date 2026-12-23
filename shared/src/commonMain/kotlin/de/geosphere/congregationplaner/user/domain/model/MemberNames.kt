package de.geosphere.congregationplaner.user.domain.model

/** The name in member lists, which are sorted by last name: "Muster Max"; without a name like [AppUser.label]. */
val AppUser.listName: String
    get() = listOf(profile.lastName, profile.firstName).filter(String::isNotBlank).joinToString(" ").ifEmpty { label }

/** By last name (without one by [AppUser.label]) and then by first name. */
val memberNameOrder: Comparator<AppUser> = compareBy(
    { it.profile.lastName.ifBlank { it.label }.sortKey() },
    { it.profile.firstName.sortKey() },
    { it.label },
)

/** Ignores case and sorts umlauts like their base letters, as German name lists do. */
private fun String.sortKey(): String =
    trim().lowercase().replace('ä', 'a').replace('ö', 'o').replace('ü', 'u').replace("ß", "ss")
