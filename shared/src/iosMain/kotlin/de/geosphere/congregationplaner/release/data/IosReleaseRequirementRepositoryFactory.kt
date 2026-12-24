package de.geosphere.congregationplaner.release.data

import de.geosphere.congregationplaner.release.domain.repository.ReleaseRequirementRepository

actual fun createReleaseRequirementRepository(): ReleaseRequirementRepository =
    unavailableReleaseRequirementRepository("iOS")
