package de.geosphere.congregationplaner.release.domain.model

/** A release number `X.Y.Z`; dev versions (`-dev`) and other text are not release numbers. */
data class AppVersion(val major: Int, val minor: Int, val patch: Int) : Comparable<AppVersion> {
    override fun compareTo(other: AppVersion): Int =
        compareValuesBy(this, other, AppVersion::major, AppVersion::minor, AppVersion::patch)

    companion object {
        // At most three digits, as in the Firestore rules; longer numbers would overflow toInt().
        private val RELEASE = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""")

        fun parse(value: String?): AppVersion? = value?.let(RELEASE::matchEntire)?.destructured
            ?.let { (major, minor, patch) -> AppVersion(major.toInt(), minor.toInt(), patch.toInt()) }
    }
}

/** What this build is: its version, whether it is a dev or debug build, and all releases (newest first). */
data class BuildInfo(val version: String, val isDev: Boolean, val isDebug: Boolean, val releases: List<AppRelease>) {
    /** The release number, or null when this build must never show or store a release notice. */
    val releaseNumber: AppVersion? get() = if (isDev || isDebug) null else AppVersion.parse(version)
}
