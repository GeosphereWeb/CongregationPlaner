package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.firestore.DesktopLiveFirestore
import de.geosphere.congregationplaner.talk.domain.repository.ExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.domain.repository.PhoneContactsRepository
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.talk.domain.repository.WeekEventRepository

actual fun createTalkScheduleRepository(): TalkScheduleRepository = FirestoreRestTalkScheduleRepository(
    liveCollection = DesktopLiveFirestore::collection.takeIf { DesktopLiveFirestore.enabled },
)

actual fun createWeekEventRepository(): WeekEventRepository = FirestoreRestWeekEventRepository()

actual fun createTalkCatalogRepository(): TalkCatalogRepository = FirestoreRestTalkCatalogRepository()

actual fun createExternalSpeakerDirectoryRepository(): ExternalSpeakerDirectoryRepository =
    FirestoreRestExternalSpeakerDirectoryRepository()

actual fun createTalkPlanningSettingsRepository(): TalkPlanningSettingsRepository =
    FirestoreRestTalkPlanningSettingsRepository()

actual fun createSpeakerRequestRepository(): SpeakerRequestRepository = FirestoreRestSpeakerRequestRepository()

actual fun createPhoneContactsRepository(): PhoneContactsRepository = UnavailablePhoneContactsRepository
