package com.irinthekkan.birthdayreminder.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.irinthekkan.birthdayreminder.MainActivity
import com.irinthekkan.birthdayreminder.R

object NotificationHelper {
    const val CHANNEL_EVENTS = "event_reminders"
    const val CHANNEL_BACKUP = "backup_reminders"
    const val BACKUP_NOTIFICATION_ID = 900_001

    fun createChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val eventChannel = NotificationChannel(
            CHANNEL_EVENTS,
            "Birthday & Date Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Reminders for saved birthdays, anniversaries, and special dates."
        }

        val backupChannel = NotificationChannel(
            CHANNEL_BACKUP,
            "Backup Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Gentle daily reminder for 7 days after adding a new date to back up your data."
        }

        manager.createNotificationChannel(eventChannel)
        manager.createNotificationChannel(backupChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showEventNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)

        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_EVENTS)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (_: SecurityException) {
            // Ignored if permission was revoked concurrently.
        }
    }

    fun showBackupNotification(
        context: Context,
        remainingDays: Int
    ) {
        if (!hasNotificationPermission(context)) return
        createChannels(context)

        val contentIntent = PendingIntent.getActivity(
            context,
            BACKUP_NOTIFICATION_ID,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_OPEN_BACKUP, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dayText = if (remainingDays == 1) "Last day" else "$remainingDays days left"
        val notification = NotificationCompat.Builder(context, CHANNEL_BACKUP)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Back up your special dates")
            .setContentText("New entries haven't been backed up to Google Cloud/Drive yet ($dayText of reminder).")
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "You added new birthdays or special dates. Tap to export a JSON backup to Google Drive / Google Cloud. ($dayText of this 7-day reminder.)"
                )
            )
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(BACKUP_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Ignored if permission was revoked concurrently.
        }
    }

    fun cancelBackupNotification(context: Context) {
        NotificationManagerCompat.from(context).cancel(BACKUP_NOTIFICATION_ID)
    }
}
