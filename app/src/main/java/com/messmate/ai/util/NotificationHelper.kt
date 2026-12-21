package com.messmate.ai.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.messmate.ai.MainActivity
import com.messmate.ai.R
import com.messmate.ai.data.sync.NotificationReplyReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NotificationHelper @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        const val CHANNEL_UPDATES = "messmate_fcm_sound_v3"
        const val CHANNEL_REMINDERS = "messmate_reminders_v2"
        const val CHANNEL_LIVE_SYNC = "messmate_live_sync"
        const val LIVE_SYNC_NOTIFICATION_ID = 9001
        const val KEY_TEXT_REPLY = "key_text_reply"
        const val EXTRA_MESS_ID = "extra_mess_id"
        const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
        const val EXTRA_NOTIF_ID = "extra_notif_id"
        const val KEY_DELIVERED_IDS = "delivered_notif_ids"
        const val MAX_DELIVERED_IDS = 600
    }

    fun ensureChannels() {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val updates = NotificationChannel(
            CHANNEL_UPDATES,
            "MessMate Messages & Requests",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Instant heads-up alerts with sound for meal requests and messages"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 120, 250)
            setSound(soundUri, audioAttr)
        }
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Monthly Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Monthly closing and Admin handover reminders"
            enableVibration(true)
            setSound(soundUri, audioAttr)
        }
        val liveSync = NotificationChannel(
            CHANNEL_LIVE_SYNC,
            "Live Sync Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps real-time alerts active in the background"
            setShowBadge(false)
            setSound(null, null)
        }
        manager.createNotificationChannel(updates)
        manager.createNotificationChannel(reminders)
        manager.createNotificationChannel(liveSync)
    }

    private fun launchAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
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
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .setSilent(true)
            .setGroup("messmate_service_group")
            .setContentIntent(launchAppPendingIntent())
            .build()
    }

    private val dedupPrefs by lazy {
        context.getSharedPreferences("messmate_notif_dedup", Context.MODE_PRIVATE)
    }

    private val deliveredPrefs by lazy {
        context.getSharedPreferences("messmate_notif_delivered", Context.MODE_PRIVATE)
    }

    @Synchronized
    private fun shouldShowDeduped(key: String, windowMs: Long = 10 * 60_000L): Boolean {
        val now = System.currentTimeMillis()
        val lastShown = dedupPrefs.getLong(key, 0L)
        if (lastShown > 0L && (now - lastShown) < windowMs) {
            return false
        }
        val editor = dedupPrefs.edit()
        if (dedupPrefs.all.size > 150) {
            dedupPrefs.all.forEach { (k, v) ->
                if (v is Long && (now - v) > windowMs) editor.remove(k)
            }
        }
        editor.putLong(key, now).apply()
        return true
    }

    /** Deterministic notification id for a stable key — the same key always maps to the same id. */
    fun deterministicNotifId(stableKey: String): Int = stableKey.hashCode()

    @Synchronized
    fun isAlreadyDelivered(stableKey: String): Boolean =
        deliveredPrefs.getStringSet(KEY_DELIVERED_IDS, emptySet())!!.contains(stableKey)

    @Synchronized
    fun markDelivered(stableKey: String) {
        val current = deliveredPrefs.getStringSet(KEY_DELIVERED_IDS, emptySet())!!.toMutableSet()
        current.add(stableKey)
        if (current.size > MAX_DELIVERED_IDS) {
            val pruned = current.sorted().take(MAX_DELIVERED_IDS / 2).toSet()
            deliveredPrefs.edit().putStringSet(KEY_DELIVERED_IDS, pruned).apply()
        } else {
            deliveredPrefs.edit().putStringSet(KEY_DELIVERED_IDS, current).apply()
        }
    }

    /**
     * Posts a system notification at most once per stable key for the lifetime of the app data.
     * Stable keys follow the scheme req_<id>, msg_<id>, upd_<version>, bazar_<id>, and the
     * notification id is the deterministic hash of that key. Never posts again for an id
     * already present in the delivered_notif_ids SharedPreferences set.
     */
    @Synchronized
    fun showNotificationOnce(stableKey: String, title: String, body: String, isReminder: Boolean = false) {
        if (isAlreadyDelivered(stableKey)) return
        markDelivered(stableKey)
        showNotification(deterministicNotifId(stableKey), title, body, isReminder)
    }

    /**
     * Chat variant of showNotificationOnce — deduped via the delivered_notif_ids set using a
     * msg_<id> stable key, with a deterministic notification id derived from that key.
     */
    @Synchronized
    fun showChatNotificationOnce(
        stableKey: String,
        senderName: String,
        messageText: String,
        messId: String,
        conversationId: String
    ) {
        if (isAlreadyDelivered(stableKey)) return
        markDelivered(stableKey)
        showChatNotification(deterministicNotifId(stableKey), senderName, messageText, messId, conversationId)
    }

    fun showChatNotification(
        id: Int,
        senderName: String,
        messageText: String,
        messId: String,
        conversationId: String
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        if (!shouldShowDeduped("chat:${senderName.trim()}:${messageText.trim()}")) return
        ensureChannels()
        val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
            .setLabel("উত্তর লিখুন...")
            .build()

        val replyIntent = Intent(context, NotificationReplyReceiver::class.java).apply {
            putExtra(EXTRA_MESS_ID, messId)
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
            putExtra(EXTRA_NOTIF_ID, id)
        }
        val replyPendingIntent = PendingIntent.getBroadcast(
            context,
            id,
            replyIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        val replyAction = NotificationCompat.Action.Builder(
            R.drawable.ic_launcher_foreground,
            "উত্তর দিন",
            replyPendingIntent
        ).addRemoteInput(remoteInput).setAllowGeneratedReplies(true).build()

        val sender = Person.Builder().setName(senderName).build()
        val style = NotificationCompat.MessagingStyle(sender)
            .setConversationTitle(senderName)
            .addMessage(messageText, System.currentTimeMillis(), sender)

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setColor(0xFF2DD4BF.toInt())
            .setStyle(style)
            .addAction(replyAction)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 250, 120, 250))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setGroup("messmate_chat_group")
            .addAction(R.drawable.ic_launcher_foreground, "খুলুন", launchAppPendingIntent())
            .setContentIntent(launchAppPendingIntent())
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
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
        if (!shouldShowDeduped("alert:${title.trim()}:${body.trim()}")) return
        ensureChannels()
        val channelId = if (isReminder) CHANNEL_REMINDERS else CHANNEL_UPDATES
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setColor(0xFF2DD4BF.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body).setBigContentTitle(title))
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 250, 120, 250))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
            .setGroup("messmate_alerts_group")
            .setContentIntent(launchAppPendingIntent())
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(id, notification)
    }
}
