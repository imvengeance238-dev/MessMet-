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
            notificationHelper.showChatNotificationOnce(
                "msg_" + (remoteMessage.messageId ?: notifId.toString()),
                sender, body, messId, targetConv
            )
        } else {
            notificationHelper.showNotificationOnce(
                "fcm_" + (remoteMessage.messageId ?: notifId.toString()),
                title, body
            )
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
