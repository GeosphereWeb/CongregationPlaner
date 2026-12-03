package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.firestore.desktopLiveSource
import de.geosphere.congregationplaner.user.domain.repository.AdminContactRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository

actual fun createUserRepository(): UserRepository =
    FirestoreRestUserRepository(live = desktopLiveSource()).withAdminContacts(FirestoreRestAdminContactRepository())

actual fun createAdminContactRepository(): AdminContactRepository = FirestoreRestAdminContactRepository()
