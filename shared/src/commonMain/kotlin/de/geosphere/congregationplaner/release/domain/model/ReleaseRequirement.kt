package de.geosphere.congregationplaner.release.domain.model

/** The oldest version that still fits the database, and where to get the current one. */
data class ReleaseRequirement(val minVersion: String, val downloadUrl: String)

/** This app is too old: it must be updated to at least [minVersion] before it can be used again. */
data class RequiredUpdate(val currentVersion: String, val minVersion: String, val downloadUrl: String)

/** The number of this build; unlike [BuildInfo.releaseNumber] dev and debug builds count with theirs. */
val BuildInfo.comparableVersion: AppVersion? get() = AppVersion.parse(version.removeSuffix("-dev"))

/** Null when [build] may be used; versions that cannot be read never block. */
fun ReleaseRequirement.requiredUpdateFor(build: BuildInfo): RequiredUpdate? {
    val current = build.comparableVersion ?: return null
    val minimum = AppVersion.parse(minVersion) ?: return null
    return if (current < minimum) RequiredUpdate(build.version, minVersion, downloadUrl) else null
}

/** True when this requirement can lock out apps that [stored] still allows. */
fun ReleaseRequirement.raises(stored: ReleaseRequirement?): Boolean {
    val before = AppVersion.parse(stored?.minVersion) ?: return true
    val after = AppVersion.parse(minVersion) ?: return false
    return after > before
}
