package de.geosphere.congregationplaner.buildlogic

private val TAG = Regex("""^v(\d+)\.(\d+)\.(\d+)$""")
private val DESCRIBE = Regex("""^(v\d+\.\d+\.\d+)-(\d+)-g[0-9a-f]+(-dirty)?$""")

private const val MAX_MAJOR = 2099
private const val MAX_PART = 99

/** Returns (major, minor, patch) for a release tag like `v1.4.0`, or null for anything else. */
fun parseTag(tag: String): Triple<Int, Int, Int>? =
    TAG.matchEntire(tag)?.destructured?.let { (major, minor, patch) ->
        Triple(major.toInt(), minor.toInt(), patch.toInt())
    }

/**
 * Marks the describe output dirty when `git status --porcelain` lists anything: `--dirty` alone misses untracked
 * files, which are compiled all the same. Ignored files (e.g. google-services.json) are not listed.
 */
fun withWorkingTree(describe: String?, status: String?): String? = when {
    describe == null || describe.endsWith("-dirty") || status.isNullOrBlank() -> describe
    else -> "$describe-dirty"
}

/** App version derived from the newest release tag; see ADR-0048. */
data class ReleaseVersion(val major: Int, val minor: Int, val patch: Int, val isDev: Boolean) {
    init {
        require(major in 0..MAX_MAJOR && minor in 0..MAX_PART && patch in 0..MAX_PART) {
            "Version $number is out of range: major ≤ $MAX_MAJOR, minor and patch ≤ $MAX_PART"
        }
    }

    /** Version without suffix, e.g. `1.4.1`; also the MSI package version. */
    val number: String get() = "$major.$minor.$patch"

    /** Shown version, e.g. `1.4.0` or `1.4.1-dev`. */
    val name: String get() = if (isDev) "$number-dev" else number

    /** Android versionCode; grows with every higher version. */
    val versionCode: Int get() = major * 10_000 + minor * 100 + patch

    companion object {
        /** Builds the version from `git describe --tags --match "v[0-9]*" --long --dirty`; null or blank = no tag. */
        fun fromDescribe(describe: String?): ReleaseVersion {
            val text = describe?.trim().orEmpty()
            if (text.isEmpty()) return ReleaseVersion(0, 0, 1, isDev = true)
            val match = requireNotNull(DESCRIBE.matchEntire(text)) {
                "Unexpected git describe output $text: the newest tag v* is no release tag vX.Y.Z; delete it (git tag -d)"
            }
            val tag = match.groupValues[1]
            val (major, minor, patch) = requireNotNull(parseTag(tag)) { "Invalid release tag $tag" }
            val isDev = match.groupValues[2].toInt() > 0 || match.groupValues[3].isNotEmpty()
            return try {
                ReleaseVersion(major, minor, if (isDev) patch + 1 else patch, isDev)
            } catch (error: IllegalArgumentException) {
                throw IllegalArgumentException("Release tag $tag: ${error.message}", error)
            }
        }
    }
}
