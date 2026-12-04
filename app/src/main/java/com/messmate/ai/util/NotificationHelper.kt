package com.messmate.ai.util

import android.Manifest
import android.app.Notification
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
import com.messmate.ai.MainActivity
import com.messmate.ai.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_UPDATES = "messmate_updates_high"
        const val CHANNEL_REMINDERS = "messmate_reminders"
        const val CHANNEL_LIVE_SYNC = "messmate_live_sync"
        const val LIVE_SYNC_NOTIFICATION_ID = 9001
    }

    fun ensureChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val updates = NotificationChannel(
            CHANNEL_UPDATES,
            "MessMate Messages & Requests",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Instant heads-up alerts for meal requests, messages, and payment updates"
            enableVibration(true)
        }
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Monthly Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Monthly closing and Admin handover reminders"
        }
        val liveSync = NotificationChannel(
            CHANNEL_LIVE_SYNC,
            "Live Sync Service",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Keeps real-time alerts active in the background"
            setShowBadge(false)
        }
        manager.createNotificationChannel(updates)
        manager.createNotificationChannel(reminders)
        manager.createNotificationChannel(liveSync)
    }

    private fun launchAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun buildLiveSyncNotification(): Notification {
        ensureChannels()
        return NotificationCompat.Builder(context, CHANNEL_LIVE_SYNC)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("MessMate AI")
            .setContentText("Live alerts active")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setOngoing(true)
            .setSilent(true)
            .setContentIntent(launchAppPendingIntent())
            .build()
    }

    fun showNotification(
        id: Int,
        title: String,
        body: String,
        isReminder: Boolean = false
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannels()
        val channelId = if (isReminder) CHANNEL_REMINDERS else CHANNEL_UPDATES
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(launchAppPendingIntent())
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
