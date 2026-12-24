package de.geosphere.congregationplaner.release.domain.usecase

import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.RequiredUpdate
import de.geosphere.congregationplaner.release.domain.model.requiredUpdateFor
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementCache
import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.retryWhen
import kotlin.time.Duration.Companion.seconds

/** What the remembered requirement says, without network; null when this app may be used. */
@Inject
class GetCachedRequiredUpdateUseCase(private val cache: ReleaseRequirementCache, private val build: BuildInfo) {
    operator fun invoke(): RequiredUpdate? = cache.get()?.requiredUpdateFor(build)
}

/** The update this app needs right now, starting with the remembered state; null while the app may be used. */
@Inject
class ObserveRequiredUpdateUseCase(
    private val repository: ReleaseRequirementRepository,
    private val cache: ReleaseRequirementCache,
    private val build: BuildInfo,
) {
    operator fun invoke(): Flow<RequiredUpdate?> = repository.observe()
        .onEach(cache::save)
        // A listener ends with its first error; without a retry the app would stay unchecked until its next start.
        .retryWhen { _, _ ->
            delay(RETRY_DELAY)
            true
        }
        .onStart { emit(cache.get()) }
        .map { it?.requiredUpdateFor(build) }
        .distinctUntilChanged()

    private companion object {
        val RETRY_DELAY = 60.seconds
    }
}
