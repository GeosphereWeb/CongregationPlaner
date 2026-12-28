package de.geosphere.congregationplaner.notification

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import de.geosphere.congregationplaner.MainActivity
import de.geosphere.congregationplaner.R
import de.geosphere.congregationplaner.notification.domain.model.NotificationCategory
import de.geosphere.congregationplaner.notification.domain.model.ReceivedNotification
import de.geosphere.congregationplaner.notification.presentation.channelName

/**
 * Shows a notification: the monochrome `ic_stat_congregation` in the status bar, plus the app icon in the list.
 * There is one channel per category, which the user can mute in the Android settings.
 */
internal object NotificationPresenter {
    // A single "inform speakers" reminder that replaces itself daily and disappears once everything is done.
    private const val SPEAKER_REMINDER_TAG = "speaker-reminder"

    // Likewise a single "follow up on requests" reminder (CP-263).
    private const val REQUEST_REMINDER_TAG = "request-reminder"

    suspend fun show(context: Context, notification: ReceivedNotification) {
        // The document ID as tag: if the same notification is polled twice, it replaces itself.
        post(
            context,
            notification.id,
            notification.category,
            notification.title,
            notification.body,
            notification.createdAt.toEpochMilliseconds(),
        )
    }

    suspend fun showSpeakerReminder(context: Context, title: String, body: String) {
        post(context, SPEAKER_REMINDER_TAG, NotificationCategory.TALK_PLANNING, title, body, System.currentTimeMillis())
    }

    fun cancelSpeakerReminder(context: Context) {
        NotificationManagerCompat.from(context).cancel(SPEAKER_REMINDER_TAG, 0)
    }

    suspend fun showRequestReminder(context: Context, title: String, body: String) {
        post(context, REQUEST_REMINDER_TAG, NotificationCategory.TALK_PLANNING, title, body, System.currentTimeMillis())
    }

    fun cancelRequestReminder(context: Context) {
        NotificationManagerCompat.from(context).cancel(REQUEST_REMINDER_TAG, 0)
    }

    @Suppress("LongParameterList") // everything is part of exactly one notification
    private suspend fun post(
        context: Context,
        tag: String,
        category: NotificationCategory,
        title: String,
        body: String,
        whenMillis: Long,
    ) {
        val allowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        if (!allowed) return
        val manager = NotificationManagerCompat.from(context)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(category.name, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(category.channelName())
                .build(),
        )
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val built = NotificationCompat.Builder(context, category.name)
            .setSmallIcon(R.drawable.ic_stat_congregation)
            // The app icon is an adaptive icon; BitmapFactory could not read it.
            .setLargeIcon(ContextCompat.getDrawable(context, R.mipmap.ic_launcher)?.toBitmap())
            .setColor(ContextCompat.getColor(context, R.color.cp_primary))
            .setContentTitle(title)
            .setContentText(body)
            // Several open dates get one line each; the collapsed view shows only the first.
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setWhen(whenMillis)
            .setShowWhen(true)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(tag, 0, built)
    }
}
