package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkPlanningSettings
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkPlanningSettingsRepository
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Setzt oder entfernt (`null`) die Pause eines Vortrags für die Versammlung des Nutzers; nur Planer dürfen das. Liest
 * die gespeicherten Einstellungen frisch, damit gleichzeitig geänderte Stichtage erhalten bleiben, und schreibt
 * nacheinander, damit zwei schnelle Änderungen sich nicht gegenseitig überschreiben.
 */
@Inject
class SetTalkPauseUseCase(
    private val repository: TalkPlanningSettingsRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    private val mutex = Mutex()

    suspend operator fun invoke(user: AppUser, number: Int, pause: TalkPause?): Result<TalkPlanningSettings> {
        val congregation = user.congregation
        return when {
            congregation == null || !policy.canPlanTalks(user) -> Result.failure(TalkScheduleException.NotAllowed())
            number !in 1..Talk.MAX_NUMBER ->
                Result.failure(IllegalArgumentException("Talk number $number is out of range"))
            pause != null && !pause.isValid -> Result.failure(
                IllegalArgumentException("The pause ends before it starts"),
            )
            else -> update(congregation, number, pause)
        }
    }

    private suspend fun update(congregation: CongregationRef, number: Int, pause: TalkPause?) = mutex.withLock {
        runCatching { repository.observe(congregation).first() }.mapCatching { stored ->
            val pauses = if (pause == null) stored.talkPauses - number else stored.talkPauses + (number to pause)
            repository.save(congregation, stored.copy(talkPauses = pauses)).getOrThrow()
        }
    }
}
