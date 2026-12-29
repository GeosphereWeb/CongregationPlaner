package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.user.domain.repository.AbsenceRepository

actual fun createAbsenceRepository(): AbsenceRepository = unavailableAbsenceRepository("iOS")
