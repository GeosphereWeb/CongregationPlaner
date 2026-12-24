package de.geosphere.congregationplaner.user.presentation.management

/** How the user management lists the members. */
enum class MemberListView(val label: String) {
    PERSONS("Personen"),
    FAMILIES("Familien"),
    SERVICE_GROUPS("Dienstgruppen"),
}
