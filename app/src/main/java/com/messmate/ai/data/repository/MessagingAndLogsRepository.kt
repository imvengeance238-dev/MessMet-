package com.messmate.ai.data.repository

import com.messmate.ai.data.local.dao.MessDao
import com.messmate.ai.data.local.dao.MessagingDao
import com.messmate.ai.data.local.dao.NotificationAndAuditDao
import com.messmate.ai.data.local.entity.toDomain
import com.messmate.ai.data.local.entity.toEntity
import com.messmate.ai.data.remote.SupabaseDataSource
import com.messmate.ai.data.remote.SupabaseTables
import com.messmate.ai.data.sync.SyncManager
import com.messmate.ai.domain.model.*
import com.messmate.ai.util.NetworkUtils
import com.messmate.ai.util.OfflineNoticeBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MessagingAndLogsRepository @Inject constructor(
    private val messagingDao: MessagingDao,
    private val notificationAndAuditDao: NotificationAndAuditDao,
    private val syncManager: SyncManager,
    private val supabaseDataSource: SupabaseDataSource,
    private val messDao: MessDao
) {
    fun observeAdminInbox(messId: String): Flow<List&lt;Conversation&gt;> =
        messagingDao.observeConversations(messId).map { it.map { e -> e.toDomain() } }

    fun observeMemberConversation(messId: String, memberUid: String): Flow<Conversation?> =
        messagingDao.observeMemberConversation(messId, memberUid).map { it?.toDomain() }

    fun observeBazarReminderMessages(messId: String): Flow<List<ChatMessage>> =
        messagingDao.observeBazarReminderMessages(messId).map { list -> list.map { it.toDomain() } }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        messagingDao.observeMessages(conversationId).map { it.map { e -> e.toDomain() } }

    fun observeNotifications(messId: String, uid: String): Flow<List<AppNotification>> =
        notificationAndAuditDao.observeNotifications(messId, uid).map { it.map { e -> e.toDomain() } }

    fun observeAuditLogs(messId: String): Flow<List<AuditLog>> =
        notificationAndAuditDao.observeAuditLogs(messId).map { it.map { e -> e.toDomain() } }

    /**
     * One private conversation thread per member, tied to (messId, memberUid)
     * so history persists seamlessly across Admin transfers.
     */
    suspend fun sendBazarReminderNotification(
        messId: String,
        targetUid: String,
        targetName: String,
        senderUid: String,
        senderName: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            val now = System.currentTimeMillis()
            val id = java.util.UUID.randomUUID().toString()
            val summary = "আজ আপনার বাজারের পালা 🛒 ($targetName)"
            val entity = com.messmate.ai.data.local.entity.AuditLogEntity(
                id = id,
                messId = messId,
                actorUid = senderUid,
                actorName = senderName,
                actionType = "BAZAR_REMINDER",
                entityType = "bazar_duty",
                entityId = targetUid,
                summary = summary,
                timestamp = now
            )
            notificationAndAuditDao.upsertAuditLog(entity)
            syncManager.enqueueUpsert(
                entityType = "audit_log",
                collectionName = SupabaseTables.AUDIT_LOGS,
                documentId = id,
                payload = mapOf(
                    "id" to id,
                    "mess_id" to messId,
                    "actor_uid" to senderUid,
                    "actor_name" to senderName,
                    "action_type" to "BAZAR_REMINDER",
                    "entity_type" to "bazar_duty",
                    "entity_id" to targetUid,
                    "summary" to summary
                ),
                expectedVersion = 0L
            )
            syncManager.flushPendingNow()
            Unit
        }
    }

    suspend fun sendMessage(
        messId: String,
        memberUid: String,
        memberName: String,
        senderUid: String,
        senderName: String,
        senderRole: MemberRole,
        text: String
    ): Result<ChatMessage> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            require(text.isNotBlank()) { "Message cannot be empty." }
            val conversationId = "${messId}_$memberUid"
            val now = System.currentTimeMillis()
            val existingConv = messagingDao.observeMemberConversation(messId, memberUid).first()?.toDomain()

            val updatedConv = Conversation(
                id = conversationId,
                messId = messId,
                memberUid = memberUid,
                memberName = memberName,
                lastMessageText = text.trim(),
                lastMessageAt = now,
                unreadByAdminCount = if (senderRole == MemberRole.MEMBER) (existingConv?.unreadByAdminCount ?: 0) + 1 else 0,
                unreadByMemberCount = if (senderRole == MemberRole.ADMIN) (existingConv?.unreadByMemberCount ?: 0) + 1 else 0,
                updatedAt = now
            )
            val msg = ChatMessage(
                id = UUID.randomUUID().toString(),
                conversationId = conversationId,
                messId = messId,
                senderUid = senderUid,
                senderName = senderName,
                senderRole = senderRole,
                text = text.trim(),
                sentAt = now,
                isRead = false,
                syncState = SyncState.PENDING
            )

            messagingDao.upsertConversation(updatedConv.toEntity())
            messagingDao.upsertMessage(msg.toEntity())

            syncManager.enqueueUpsert(
                messId, SupabaseTables.CONVERSATIONS, conversationId,
                mapOf(
                    "id" to conversationId, "mess_id" to messId, "member_uid" to memberUid,
                    "member_name" to memberName, "last_message_text" to updatedConv.lastMessageText,
                     "unread_by_admin_count" to updatedConv.unreadByAdminCount,
                    "unread_by_member_count" to updatedConv.unreadByMemberCount,
                ),
                0L
            )
            syncManager.enqueueUpsert(
                messId, SupabaseTables.MESSAGES, msg.id,
                mapOf(
                    "id" to msg.id, "conversation_id" to conversationId, "mess_id" to messId,
                    "sender_uid" to senderUid, "sender_name" to senderName,
                    "sender_role" to senderRole.name, "text" to msg.text,
                     "is_read" to false
                ),
                0L
            )
            val targetUid = if (senderRole == MemberRole.ADMIN) memberUid else messDao.getMess(messId)?.currentAdminUid.orEmpty()
            if (targetUid.isNotBlank() && targetUid != senderUid) {
                supabaseDataSource.sendWebPush(targetUid, messId, "Message from $senderName", msg.text)
            }
            msg
        }
    }


    suspend fun editMessage(
        messId: String,
        message: ChatMessage,
        newText: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            require(newText.isNotBlank()) { "Message cannot be empty." }
            val updated = message.copy(text = newText.trim(), syncState = SyncState.PENDING)
            messagingDao.upsertMessage(updated.toEntity())
            syncManager.enqueueUpsert(
                messId, SupabaseTables.MESSAGES, message.id,
                mapOf(
                    "id" to message.id,
                    "conversation_id" to message.conversationId,
                    "mess_id" to messId,
                    "sender_uid" to message.senderUid,
                    "sender_name" to message.senderName,
                    "sender_role" to message.senderRole.name,
                    "text" to updated.text,
                    "is_read" to message.isRead
                ),
                0L
            )
        }
    }

    suspend fun deleteMessage(
        messId: String,
        messageId: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            messagingDao.deleteMessageById(messageId)
            syncManager.enqueueDelete(messId, SupabaseTables.MESSAGES, messageId)
        }
    }

    suspend fun markConversationRead(
        messId: String,
        memberUid: String,
        readerUid: String,
        readerRole: MemberRole
    ) = withContext(Dispatchers.IO) {
        val conversationId = "${messId}_$memberUid"
        val now = System.currentTimeMillis()
        messagingDao.markConversationMessagesRead(conversationId, readerUid, now)
        supabaseDataSource.markThreadMessagesReadRemote(messId, conversationId, readerUid)
        val existing = messagingDao.observeMemberConversation(messId, memberUid).first()?.toDomain() ?: return@withContext
        val updated = if (readerRole == MemberRole.ADMIN) {
            existing.copy(unreadByAdminCount = 0, updatedAt = now)
        } else {
            existing.copy(unreadByMemberCount = 0, updatedAt = now)
        }
        messagingDao.upsertConversation(updated.toEntity())
        syncManager.enqueueUpsert(
            messId, SupabaseTables.CONVERSATIONS, conversationId,
            mapOf(
                "id" to conversationId,
                "mess_id" to messId,
                "member_uid" to memberUid,
                "member_name" to updated.memberName,
                "last_message_text" to updated.lastMessageText,
                "unread_by_admin_count" to updated.unreadByAdminCount,
                "unread_by_member_count" to updated.unreadByMemberCount
            ),
            0L
        )
    }
}
