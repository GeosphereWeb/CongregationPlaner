package de.geosphere.congregationplaner.notification

import android.content.Context
import android.content.SharedPreferences
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import de.geosphere.congregationplaner.notification.di.NotificationGraph
import de.geosphere.congregationplaner.notification.di.createNotificationGraph
import de.geosphere.congregationplaner.notification.presentation.body
import de.geosphere.congregationplaner.notification.presentation.title
import de.geosphere.congregationplaner.release.di.createReleaseGraph
import de.geosphere.congregationplaner.user.presentation.language.applyStoredAppLocale
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.util.concurrent.TimeUnit
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * Polls for new notifications in the background (ADR-0035) and checks the reminders „Redner informieren“ (CP-167)
 * and „Anfragen nachfassen“ (CP-263). The state of these checks lives on this device only.
 */
class NotificationCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        applyStoredAppLocale()
        // An app that is too old must not read data it may no longer understand (ADR-0056).
        if (createReleaseGraph().getCachedRequiredUpdate() != null) return Result.success()
        val preferences = applicationContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)
        val graph = createNotificationGraph()
        // The checks run independently; the next periodic run retries whatever failed.
        val notified = checkNotifications(graph, preferences)
        val reminded = checkSpeakerReminder(graph, preferences)
        val followedUp = checkRequestReminder(graph, preferences)
        return if (notified && reminded && followedUp) Result.success() else Result.failure()
    }

    private suspend fun checkNotifications(graph: NotificationGraph, preferences: SharedPreferences): Boolean {
        val seenUntil = preferences.getString(KEY_SEEN_UNTIL, null)?.let { runCatching { Instant.parse(it) }.getOrNull() }
        val check = graph.checkNewNotifications(seenUntil, Clock.System.now()).getOrNull() ?: return false
        check.notifications.forEach { NotificationPresenter.show(applicationContext, it) }
        preferences.edit().putString(KEY_SEEN_UNTIL, check.seenUntil.toString()).apply()
        return true
    }

    private suspend fun checkSpeakerReminder(graph: NotificationGraph, preferences: SharedPreferences): Boolean {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val remindedOn = preferences.getString(KEY_REMINDED_ON, null)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val check = graph.checkSpeakerReminders(now, remindedOn).getOrNull() ?: return false
        when {
            check.open.isEmpty() -> NotificationPresenter.cancelSpeakerReminder(applicationContext)
            check.remindNow -> {
                NotificationPresenter.showSpeakerReminder(applicationContext, check.title(), check.body())
                preferences.edit().putString(KEY_REMINDED_ON, now.date.toString()).apply()
            }
        }
        return true
    }

    private suspend fun checkRequestReminder(graph: NotificationGraph, preferences: SharedPreferences): Boolean {
        val now = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
        val remindedOn = preferences.getString(KEY_REQUESTS_REMINDED_ON, null)
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        val check = graph.checkRequestReminders(now, remindedOn).getOrNull() ?: return false
        when {
            check.due.isEmpty() -> NotificationPresenter.cancelRequestReminder(applicationContext)
            check.remindNow -> {
                NotificationPresenter.showRequestReminder(applicationContext, check.title(), check.body())
                preferences.edit().putString(KEY_REQUESTS_REMINDED_ON, now.date.toString()).apply()
            }
        }
        return true
    }

    companion object {
        private const val PREFERENCES_NAME = "notifications"
        private const val KEY_SEEN_UNTIL = "seen_until"
        private const val KEY_REMINDED_ON = "speaker_reminded_on"
        private const val KEY_REQUESTS_REMINDED_ON = "request_reminded_on"
        private const val PERIODIC_WORK = "notification-check"
        private const val IMMEDIATE_WORK = "notification-check-now"
        private const val INTERVAL_MINUTES = 15L // the WorkManager minimum

        private val onlineOnly = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

        /** Every 15 minutes while the app is installed; an existing job is kept. */
        fun schedulePeriodic(context: Context) {
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                PERIODIC_WORK,
                ExistingPeriodicWorkPolicy.KEEP,
                PeriodicWorkRequestBuilder<NotificationCheckWorker>(INTERVAL_MINUTES, TimeUnit.MINUTES)
                    .setConstraints(onlineOnly)
                    .build(),
            )
        }

        /** Immediately, e.g. when the app is opened. */
        fun checkNow(context: Context) {
            WorkManager.getInstance(context).enqueueUniqueWork(
                IMMEDIATE_WORK,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<NotificationCheckWorker>().setConstraints(onlineOnly).build(),
            )
        }
    }
}
