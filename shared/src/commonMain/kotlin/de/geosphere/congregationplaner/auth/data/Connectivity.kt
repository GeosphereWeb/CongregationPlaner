package de.geosphere.congregationplaner.auth.data

import de.geosphere.congregationplaner.auth.domain.repository.ConnectivityRepository

/** The connectivity check of the platform. */
expect fun createConnectivityRepository(): ConnectivityRepository
