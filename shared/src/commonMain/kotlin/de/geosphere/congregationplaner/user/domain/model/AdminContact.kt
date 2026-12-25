package de.geosphere.congregationplaner.user.domain.model

/**
 * Name of an approved congregation admin. Users without approval see no more than the name; the members themselves stay
 * unreadable for them (see `adminContacts` in `firebase/firestore.rules`).
 */
data class AdminContact(val uid: String, val firstName: String, val lastName: String) {
    val fullName: String get() = listOf(firstName, lastName).filter(String::isNotBlank).joinToString(" ")
}

/** The contact this member should have; only approved congregation admins have one. */
fun AppUser.adminContact(): AdminContact? = if (approved && CongregationRole.CONGREGATION_ADMIN in roles) {
    AdminContact(uid, profile.firstName, profile.lastName)
} else {
    null
}
