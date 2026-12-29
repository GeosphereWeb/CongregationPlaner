package de.geosphere.congregationplaner.talk.di

import de.geosphere.congregationplaner.congregation.data.createCongregationMetadataRepository
import de.geosphere.congregationplaner.congregation.domain.repository.CongregationMetadataRepository
import de.geosphere.congregationplaner.event.data.createEventTypeRepository
import de.geosphere.congregationplaner.event.domain.repository.EventTypeRepository
import de.geosphere.congregationplaner.notification.data.createNotificationRepository
import de.geosphere.congregationplaner.notification.domain.repository.NotificationRepository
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
import de.geosphere.congregationplaner.talk.presentation.schedule.TalkScheduleViewModel
import de.geosphere.congregationplaner.user.data.createAbsenceRepository
import de.geosphere.congregationplaner.user.data.createMessageTemplateRepository
import de.geosphere.congregationplaner.user.data.createUserRepository
import de.geosphere.congregationplaner.user.domain.repository.AbsenceRepository
import de.geosphere.congregationplaner.user.domain.repository.MessageTemplateRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides

@Suppress("TooManyFunctions") // one @Provides per repository
@DependencyGraph
interface TalkScheduleGraph {
    val talkScheduleViewModel: TalkScheduleViewModel

    @Provides
    fun provideTalkScheduleRepository(): TalkScheduleRepository = createTalkScheduleRepository()

    // Open speaker requests (ADR-0039); slot and request are written together.
    @Provides
    fun provideSpeakerRequestRepository(): SpeakerRequestRepository = createSpeakerRequestRepository()

    @Provides
    fun provideEventTypeRepository(): EventTypeRepository = createEventTypeRepository()

    @Provides
    fun provideTalkCatalogRepository(): TalkCatalogRepository = createTalkCatalogRepository()

    // Cut-off dates of the planning assistant.
    @Provides
    fun provideTalkPlanningSettingsRepository(): TalkPlanningSettingsRepository = createTalkPlanningSettingsRepository()

    @Provides
    fun provideExternalSpeakerDirectoryRepository(): ExternalSpeakerDirectoryRepository =
        createExternalSpeakerDirectoryRepository()

    // Weekday and time of the weekend meeting for "create year".
    @Provides
    fun provideCongregationMetadataRepository(): CongregationMetadataRepository = createCongregationMetadataRepository()

    // The speakers come from the members of the congregation.
    @Provides
    fun provideUserRepository(): UserRepository = createUserRepository()

    // The own WhatsApp templates for swiping left.
    @Provides
    fun provideMessageTemplateRepository(): MessageTemplateRepository = createMessageTemplateRepository()

    // Report to planners and helpers when "informed" changes (ADR-0035).
    @Provides
    fun provideNotificationRepository(): NotificationRepository = createNotificationRepository()

    @Provides
    fun provideAbsenceRepository(): AbsenceRepository = createAbsenceRepository()
}
