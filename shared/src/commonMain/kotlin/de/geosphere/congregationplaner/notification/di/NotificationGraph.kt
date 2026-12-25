package de.geosphere.congregationplaner.notification.di

import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import de.geosphere.congregationplaner.notification.data.createNotificationRepository
import de.geosphere.congregationplaner.notification.domain.repository.NotificationRepository
import de.geosphere.congregationplaner.notification.domain.usecase.CheckNewNotificationsUseCase
import de.geosphere.congregationplaner.notification.domain.usecase.CheckRequestRemindersUseCase
import de.geosphere.congregationplaner.notification.domain.usecase.CheckSpeakerRemindersUseCase
import de.geosphere.congregationplaner.notification.presentation.AnnouncementViewModel
import de.geosphere.congregationplaner.organization.data.createCongregationSelectionStore
import de.geosphere.congregationplaner.organization.domain.repository.CongregationSelectionStore
import de.geosphere.congregationplaner.talk.data.createSpeakerRequestRepository
import de.geosphere.congregationplaner.talk.data.createTalkScheduleRepository
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.data.createUserRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.createGraph

/** Poll in the background (without an open UI) and writing of announcements (ADR-0035). */
@DependencyGraph
interface NotificationGraph {
    val checkNewNotifications: CheckNewNotificationsUseCase
    val checkSpeakerReminders: CheckSpeakerRemindersUseCase
    val checkRequestReminders: CheckRequestRemindersUseCase
    val announcementViewModel: AnnouncementViewModel

    @Provides
    fun provideAuthRepository(): FirebaseAuthRepository = FirebaseAuthManager

    @Provides
    fun provideCongregationSelectionStore(): CongregationSelectionStore = createCongregationSelectionStore()

    @Provides
    fun provideUserRepository(): UserRepository = createUserRepository()

    @Provides
    fun provideNotificationRepository(): NotificationRepository = createNotificationRepository()

    // Slots of the week for the "inform speakers" reminder (CP-167).
    @Provides
    fun provideTalkScheduleRepository(): TalkScheduleRepository = createTalkScheduleRepository()

    // Open requests for the "follow up on requests" reminder (CP-263).
    @Provides
    fun provideSpeakerRequestRepository(): SpeakerRequestRepository = createSpeakerRequestRepository()
}

/** For platform modules without the Metro compiler plugin (Android worker). */
fun createNotificationGraph(): NotificationGraph = createGraph<NotificationGraph>()
