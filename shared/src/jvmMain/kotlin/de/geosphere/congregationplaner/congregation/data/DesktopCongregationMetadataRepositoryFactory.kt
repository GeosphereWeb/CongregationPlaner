package de.geosphere.congregationplaner.congregation.data

import de.geosphere.congregationplaner.congregation.domain.repository.CongregationMetadataRepository
import de.geosphere.congregationplaner.firestore.desktopLiveSource

actual fun createCongregationMetadataRepository(): CongregationMetadataRepository =
    FirestoreRestCongregationMetadataRepository(live = desktopLiveSource())
