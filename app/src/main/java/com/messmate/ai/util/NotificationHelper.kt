package com.messmate.ai.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.messmate.ai.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_UPDATES = "messmate_updates"
        const val CHANNEL_REMINDERS = "messmate_reminders"
    }

    fun ensureChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val updates = NotificationChannel(
            CHANNEL_UPDATES,
            "MessMate Activity",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Meal requests, messages, and payment updates"
        }
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Monthly Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Monthly closing and Admin handover reminders"
        }
        manager.createNotificationChannel(updates)
        manager.createNotificationChannel(reminders)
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
            .setPriority(if (isReminder) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
