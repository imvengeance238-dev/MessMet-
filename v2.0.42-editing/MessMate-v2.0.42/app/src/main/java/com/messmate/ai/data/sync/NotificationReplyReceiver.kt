package com.messmate.ai.data.sync

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.messmate.ai.data.remote.SupabaseDataSource
import com.messmate.ai.data.remote.SupabaseTables
import com.messmate.ai.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import org.json.JSONObject
import java.util.UUID
import javax.inject.Inject

@AndroidEntryPoint
class NotificationReplyReceiver : BroadcastReceiver() {

    @Inject lateinit var supabaseDataSource: SupabaseDataSource
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onReceive(context: Context, intent: Intent) {
        val replyText = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(NotificationHelper.KEY_TEXT_REPLY)
            ?.toString()
            ?.trim()
            .orEmpty()
        val messId = intent.getStringExtra(NotificationHelper.EXTRA_MESS_ID).orEmpty()
        val conversationId = intent.getStringExtra(NotificationHelper.EXTRA_CONVERSATION_ID).orEmpty()
        val notifId = intent.getIntExtra(NotificationHelper.EXTRA_NOTIF_ID, 0)

        if (replyText.isBlank() || messId.isBlank() || conversationId.isBlank()) return

        val prefs = context.getSharedPreferences("messmate_live_service", Context.MODE_PRIVATE)
        val senderUid = prefs.getString("uid", null).orEmpty()
        val adminUid = prefs.getString("admin_uid", null).orEmpty()
        if (senderUid.isBlank()) return

        val isAdmin = senderUid == adminUid
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val resolvedConvId = if (conversationId.startsWith("AUTO:")) {
                    val senderHint = conversationId.removePrefix("AUTO:").trim()
                    val msgs = supabaseDataSource.getByColumn(SupabaseTables.MESSAGES, "mess_id", messId)
                    msgs.sortedByDescending { it["sent_at"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L }
                        .firstOrNull { m ->
                            val sName = m["sender_name"]?.jsonPrimitive?.contentOrNull.orEmpty()
                            val sUid = m["sender_uid"]?.jsonPrimitive?.contentOrNull.orEmpty()
                            sUid != senderUid && (senderHint.isBlank() || sName.equals(senderHint, ignoreCase = true))
                        }?.get("conversation_id")?.jsonPrimitive?.contentOrNull
                        ?: "${messId}_$senderUid"
                } else {
                    conversationId
                }

                val now = System.currentTimeMillis()
                val msgId = UUID.randomUUID().toString()
                val payload = JSONObject().apply {
                    put("id", msgId)
                    put("mess_id", messId)
                    put("conversation_id", resolvedConvId)
                    put("sender_uid", senderUid)
                    put("sender_name", if (isAdmin) "Admin" else "Member")
                    put("sender_role", if (isAdmin) "ADMIN" else "MEMBER")
                    put("text", replyText)
                    put("is_read", false)
                    put("sent_at", now)
                    put("version", now)
                }
                supabaseDataSource.upsertJson(SupabaseTables.MESSAGES, payload.toString())
                notificationHelper.showNotification(
                    id = notifId,
                    title = "উত্তর পাঠানো হয়েছে",
                    body = replyText
                )
            }
            pendingResult.finish()
        }
    }
}
