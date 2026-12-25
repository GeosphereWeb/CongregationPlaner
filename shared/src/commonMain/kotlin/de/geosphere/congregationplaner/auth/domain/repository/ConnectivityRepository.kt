package de.geosphere.congregationplaner.auth.domain.repository

import kotlinx.coroutines.flow.Flow

/** Whether the device currently has an internet connection. */
interface ConnectivityRepository {
    /** Emits the current state and then every change. */
    fun observeOnline(): Flow<Boolean>
}
