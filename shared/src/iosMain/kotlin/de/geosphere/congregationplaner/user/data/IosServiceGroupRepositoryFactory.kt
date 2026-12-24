package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.user.domain.repository.ServiceGroupRepository

actual fun createServiceGroupRepository(): ServiceGroupRepository = unavailableServiceGroupRepository("iOS")
