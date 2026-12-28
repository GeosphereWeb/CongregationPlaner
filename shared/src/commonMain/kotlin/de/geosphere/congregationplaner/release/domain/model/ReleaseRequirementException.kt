package de.geosphere.congregationplaner.release.domain.model

/** Why a minimum version cannot be saved. */
sealed class ReleaseRequirementException(message: String) : IllegalArgumentException(message) {
    class InvalidVersion : ReleaseRequirementException("Invalid version number")

    class NewerThanApp(val appVersion: String) : ReleaseRequirementException("Minimum is newer than $appVersion")

    class NotHttps : ReleaseRequirementException("The download link is not https")

    class UrlTooLong : ReleaseRequirementException("The download link is too long")

    class NotAllowed : ReleaseRequirementException("Only global admins may change the minimum version")
}
