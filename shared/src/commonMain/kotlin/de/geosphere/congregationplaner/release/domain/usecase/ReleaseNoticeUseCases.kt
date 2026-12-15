package de.geosphere.congregationplaner.release.domain.usecase

import de.geosphere.congregationplaner.release.domain.model.AppRelease
import de.geosphere.congregationplaner.release.domain.model.AppVersion
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.repository.LastSeenVersionRepository
import dev.zacsweers.metro.Inject

/**
 * Releases to show once after an update: those after the last confirmed one up to this build, newest first; null when
 * there is nothing to show. Releases without notes are skipped; if only those remain, they count as seen.
 */
@Inject
class GetReleaseNoticeUseCase(private val build: BuildInfo, private val lastSeen: LastSeenVersionRepository) {
    operator fun invoke(): List<AppRelease>? {
        val current = build.releaseNumber ?: return null
        val seen = AppVersion.parse(lastSeen.get())
        if (seen != null && seen >= current) return null
        val pending = build.releases.filter { release ->
            val version = AppVersion.parse(release.version) ?: return@filter false
            version <= current && (seen == null || version > seen)
        }.filter { it.notes.isNotEmpty() }
        if (pending.isEmpty()) lastSeen.save(build.version)
        return pending.ifEmpty { null }
    }
}

/** "Verstanden": the notes of this build were seen. */
@Inject
class MarkReleaseSeenUseCase(private val build: BuildInfo, private val lastSeen: LastSeenVersionRepository) {
    operator fun invoke() {
        if (build.releaseNumber != null) lastSeen.save(build.version)
    }
}

/** All releases for "Was ist neu", newest first. */
@Inject
class GetReleaseHistoryUseCase(private val build: BuildInfo) {
    operator fun invoke(): List<AppRelease> = build.releases
}
