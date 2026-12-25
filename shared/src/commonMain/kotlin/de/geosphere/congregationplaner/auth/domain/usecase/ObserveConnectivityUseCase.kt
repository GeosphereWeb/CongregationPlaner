package de.geosphere.congregationplaner.auth.domain.usecase

import de.geosphere.congregationplaner.auth.domain.repository.ConnectivityRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

/** Observes whether there is an internet connection; equal consecutive values are reported only once. */
@Inject
class ObserveConnectivityUseCase(private val repository: ConnectivityRepository) {
    operator fun invoke(): Flow<Boolean> = repository.observeOnline().distinctUntilChanged()
}
