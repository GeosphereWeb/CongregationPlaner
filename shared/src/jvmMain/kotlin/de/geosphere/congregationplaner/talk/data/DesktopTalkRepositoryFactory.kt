package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.firestore.desktopLiveSource
import de.geosphere.congregationplaner.talk.domain.repository.ExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.domain.repository.PhoneContactsRepository
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.talk.domain.repository.WeekEventRepository

actual fun createTalkScheduleRepository(): TalkScheduleRepository =
    FirestoreRestTalkScheduleRepository(live = desktopLiveSource())

actual fun createWeekEventRepository(): WeekEventRepository =
    FirestoreRestWeekEventRepository(live = desktopLiveSource())

actual fun createTalkCatalogRepository(): TalkCatalogRepository =
    FirestoreRestTalkCatalogRepository(live = desktopLiveSource())

actual fun createExternalSpeakerDirectoryRepository(): ExternalSpeakerDirectoryRepository =
    FirestoreRestExternalSpeakerDirectoryRepository(live = desktopLiveSource())

actual fun createTalkPlanningSettingsRepository(): TalkPlanningSettingsRepository =
    FirestoreRestTalkPlanningSettingsRepository(live = desktopLiveSource())

actual fun createSpeakerRequestRepository(): SpeakerRequestRepository =
    FirestoreRestSpeakerRequestRepository(live = desktopLiveSource())

actual fun createPhoneContactsRepository(): PhoneContactsRepository = UnavailablePhoneContactsRepository
