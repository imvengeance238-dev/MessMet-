package com.messmate.ai.data.sync

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.messmate.ai.data.remote.SupabaseDataSource
import com.messmate.ai.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MessMateFirebaseMessagingService : FirebaseMessagingService() {

    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var supabaseDataSource: SupabaseDataSource

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val data = remoteMessage.data
        // Instant new-release pushes sent to the "app_updates" topic by the
        // notify_app_update GitHub Actions workflow (data.type == "app_update").
        // NotificationHelper dedupes them with the persistent `upd_<version>`
        // key in `delivered_notif_ids`, so each release is shown exactly once.
        val type = data["type"]?.trim().orEmpty()
        val version = data["version"]?.trim().orEmpty()
        if (type == "app_update") {
            val title = data["title"]
                ?: remoteMessage.notification?.title
                ?: "MessMate AI Update Available"
            val body = data["body"]
                ?: remoteMessage.notification?.body
                ?: if (version.isNotBlank()) {
                    "$version is now available. Open MessMate AI to update."
                } else {
                    "A new version of MessMate AI is now available. Open the app to update."
                }
            notificationHelper.showAppUpdateNotification(version = version, title = title, body = body)
            return
        }
        val title = remoteMessage.data["title"]
            ?: remoteMessage.notification?.title
            ?: "MessMate AI"
        val body = remoteMessage.data["body"]
            ?: remoteMessage.notification?.body
            ?: "New mess update"
        val prefs = getSharedPreferences("messmate_live_service", MODE_PRIVATE)
        val notifId = (remoteMessage.messageId ?: "$title:$body").hashCode()
        val messId = remoteMessage.data["mess_id"].orEmpty().ifBlank { prefs.getString("mess_id", "").orEmpty() }
        val convId = remoteMessage.data["conversation_id"].orEmpty()
        val isChatPush = convId.isNotBlank() || title.startsWith("Message from ", ignoreCase = true)
        val sender = remoteMessage.data["sender_name"]
            ?: title.removePrefix("Message from ").trim().ifBlank { title }
        if (isChatPush && messId.isNotBlank()) {
            val targetConv = convId.ifBlank { "AUTO:$sender" }
            notificationHelper.showChatNotification(notifId, sender, body, messId, targetConv)
        } else {
            notificationHelper.showNotification(notifId, title, body)
        }
    }

    override fun onNewToken(token: String) {
        scope.launch {
            val prefs = getSharedPreferences("messmate_live_service", MODE_PRIVATE)
            val uid = prefs.getString("uid", null)
            val messId = prefs.getString("mess_id", null)
            if (!uid.isNullOrBlank() && !messId.isNullOrBlank()) {
                supabaseDataSource.registerFcmToken(uid, messId, token)
            }
        }
    }
}
