package de.geosphere.congregationplaner.talk.di

import de.geosphere.congregationplaner.talk.data.createExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.data.createSpeakerRequestRepository
import de.geosphere.congregationplaner.talk.data.createTalkCatalogRepository
import de.geosphere.congregationplaner.talk.data.createTalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.data.createTalkScheduleRepository
import de.geosphere.congregationplaner.talk.domain.repository.ExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkCatalogRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.talk.presentation.requests.SpeakerRequestsViewModel
import de.geosphere.congregationplaner.user.data.createAbsenceRepository
import de.geosphere.congregationplaner.user.data.createUserRepository
import de.geosphere.congregationplaner.user.domain.repository.AbsenceRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@DependencyGraph
interface SpeakerRequestsGraph {
    val speakerRequestsViewModel: SpeakerRequestsViewModel

    @Provides
    fun provideSpeakerRequestRepository(): SpeakerRequestRepository = createSpeakerRequestRepository()

    // Slots with an open request and free days to assign.
    @Provides
    fun provideTalkScheduleRepository(): TalkScheduleRepository = createTalkScheduleRepository()

    // Speakers and talks for a request without day.
    @Provides
    fun provideUserRepository(): UserRepository = createUserRepository()

    @Provides
    fun provideExternalSpeakerDirectoryRepository(): ExternalSpeakerDirectoryRepository =
        createExternalSpeakerDirectoryRepository()

    @Provides
    fun provideTalkCatalogRepository(): TalkCatalogRepository = createTalkCatalogRepository()

    // Talks the congregation has disabled.
    @Provides
    fun provideTalkPlanningSettingsRepository(): TalkPlanningSettingsRepository = createTalkPlanningSettingsRepository()

    @Provides
    fun provideAbsenceRepository(): AbsenceRepository = createAbsenceRepository()
}
