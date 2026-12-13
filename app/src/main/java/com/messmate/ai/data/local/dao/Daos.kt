package com.messmate.ai.data.local.dao

import androidx.paging.PagingSource
import androidx.room.*
import com.messmate.ai.data.local.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {
    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    fun observeUser(uid: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM users WHERE uid = :uid LIMIT 1")
    suspend fun getUser(uid: String): UserProfileEntity?

    @Upsert
    suspend fun upsertUser(user: UserProfileEntity)
}

@Dao
interface MessDao {
    @Query("SELECT * FROM messes ORDER BY updatedAt DESC")
    fun observeAllMesses(): Flow<List&lt;MessEntity&gt;>

    @Query("SELECT * FROM messes WHERE id = :messId LIMIT 1")
    fun observeMess(messId: String): Flow<MessEntity?>

    @Query("SELECT * FROM messes WHERE id = :messId LIMIT 1")
    suspend fun getMess(messId: String): MessEntity?

    @Upsert
    suspend fun upsertMess(mess: MessEntity)

    @Query("DELETE FROM messes WHERE id = :messId")
    suspend fun deleteMessById(messId: String)
}

@Dao
interface MemberDao {
    @Query(
        """
        SELECT * FROM members
        WHERE messId = :messId
          AND (:statusFilter IS NULL OR status = :statusFilter)
          AND (:roleFilter IS NULL OR role = :roleFilter)
          AND (:query = '' OR fullName LIKE '%' || :query || '%' OR email LIKE '%' || :query || '%' OR phoneNumber LIKE '%' || :query || '%')
        ORDER BY
          CASE WHEN :sortBy = 'NAME_DESC' THEN fullName END DESC,
          CASE WHEN :sortBy = 'JOIN_NEWEST' THEN joiningDate END DESC,
          CASE WHEN :sortBy = 'NAME_ASC' OR :sortBy = '' THEN fullName END ASC
        """
    )
    fun pagingMembers(
        messId: String,
        query: String,
        statusFilter: String?,
        roleFilter: String?,
        sortBy: String
    ): PagingSource<Int, MemberEntity>

    @Query("SELECT * FROM members WHERE messId = :messId ORDER BY fullName ASC")
    fun observeAllMembers(messId: String): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE messId = :messId AND status = 'ACTIVE' ORDER BY fullName ASC")
    fun observeActiveMembers(messId: String): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members WHERE uid = :uid AND messId = :messId LIMIT 1")
    fun observeMember(messId: String, uid: String): Flow<MemberEntity?>

    @Query("SELECT * FROM members WHERE uid = :uid AND messId = :messId LIMIT 1")
    suspend fun getMember(messId: String, uid: String): MemberEntity?

    @Upsert
    suspend fun upsertMember(member: MemberEntity)

    @Upsert
    suspend fun upsertMembers(members: List<MemberEntity>)

    @Query("DELETE FROM members WHERE messId = :messId AND uid = :uid")
    suspend fun deleteMember(messId: String, uid: String)

    @Query("DELETE FROM members WHERE messId = :messId")
    suspend fun deleteMembersByMess(messId: String)
}

@Dao
interface AttendanceDao {
    @Query("SELECT * FROM attendance WHERE messId = :messId AND dateIso LIKE :monthKey || '%'")
    fun observeMonthAttendance(messId: String, monthKey: String): Flow<List&lt;AttendanceEntity&gt;>

    @Query("SELECT * FROM attendance WHERE messId = :messId AND dateIso = :dateIso")
    fun observeDateAttendance(messId: String, dateIso: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE messId = :messId AND dateIso = :dateIso")
    suspend fun getDateAttendanceOnce(messId: String, dateIso: String): List<AttendanceEntity>

    @Query("SELECT * FROM attendance WHERE messId = :messId AND memberUid = :memberUid AND dateIso LIKE :monthKey || '%'")
    fun observeMemberMonthAttendance(messId: String, memberUid: String, monthKey: String): Flow<List<AttendanceEntity>>

    @Upsert
    suspend fun upsertAttendance(record: AttendanceEntity)

    @Upsert
    suspend fun upsertAttendanceList(records: List<AttendanceEntity>)
}

@Dao
interface MealRequestDao {
    @Query("SELECT COUNT(*) FROM meal_requests WHERE messId = :messId AND status = 'PENDING'")
    fun observePendingRequestCount(messId: String): Flow&lt;Int&gt;

    @Query("SELECT * FROM meal_requests WHERE messId = :messId ORDER BY createdAt DESC")
    fun observeAllRequests(messId: String): Flow<List<MealRequestEntity>>

    @Query("SELECT * FROM meal_requests WHERE messId = :messId AND memberUid = :memberUid ORDER BY createdAt DESC")
    fun observeMemberRequests(messId: String, memberUid: String): Flow<List<MealRequestEntity>>

    @Query("SELECT COUNT(*) FROM meal_requests WHERE messId = :messId AND status = 'PENDING'")
    fun observePendingCount(messId: String): Flow<Int>

    @Upsert
    suspend fun upsertRequest(request: MealRequestEntity)

    @Upsert
    suspend fun upsertRequests(requests: List<MealRequestEntity>)
}

@Dao
interface MarketDao {
    @Query("SELECT * FROM market_purchases WHERE messId = :messId AND monthKey = :monthKey ORDER BY purchaseDateIso DESC, createdAt DESC")
    fun observeMonthPurchases(messId: String, monthKey: String): Flow<List&lt;MarketPurchaseEntity&gt;>

    @Upsert
    suspend fun upsertPurchase(purchase: MarketPurchaseEntity)

    @Upsert
    suspend fun upsertPurchases(purchases: List<MarketPurchaseEntity>)

    @Query("DELETE FROM market_purchases WHERE id = :id")
    suspend fun deletePurchaseById(id: String)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM monthly_gas_configs WHERE messId = :messId AND monthKey = :monthKey LIMIT 1")
    fun observeGasConfig(messId: String, monthKey: String): Flow<MonthlyGasConfigEntity?>

    @Upsert
    suspend fun upsertGasConfig(config: MonthlyGasConfigEntity)

    @Query("SELECT * FROM member_rent_configs WHERE messId = :messId AND monthKey = :monthKey")
    fun observeMonthRents(messId: String, monthKey: String): Flow<List<MemberRentConfigEntity>>

    @Upsert
    suspend fun upsertRentConfig(config: MemberRentConfigEntity)

    @Upsert
    suspend fun upsertRentConfigs(configs: List<MemberRentConfigEntity>)

    @Query("SELECT * FROM other_expenses WHERE messId = :messId AND monthKey = :monthKey ORDER BY dateIso DESC, createdAt DESC")
    fun observeMonthOtherExpenses(messId: String, monthKey: String): Flow<List<OtherExpenseEntity>>

    @Upsert
    suspend fun upsertOtherExpense(expense: OtherExpenseEntity)

    @Upsert
    suspend fun upsertOtherExpenses(expenses: List<OtherExpenseEntity>)

    @Query("DELETE FROM other_expenses WHERE id = :id")
    suspend fun deleteOtherExpenseById(id: String)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments WHERE messId = :messId AND monthKey = :monthKey ORDER BY paymentDateIso DESC, createdAt DESC")
    fun observeMonthPayments(messId: String, monthKey: String): Flow<List&lt;PaymentEntity&gt;>

    @Query("SELECT * FROM payments WHERE messId = :messId AND memberUid = :memberUid ORDER BY paymentDateIso DESC")
    fun observeMemberPayments(messId: String, memberUid: String): Flow<List<PaymentEntity>>

    @Upsert
    suspend fun upsertPayment(payment: PaymentEntity)

    @Upsert
    suspend fun upsertPayments(payments: List<PaymentEntity>)
}

@Dao
interface BillingDao {
    @Query("SELECT * FROM monthly_bills WHERE messId = :messId AND monthKey = :monthKey ORDER BY memberName ASC")
    fun observeMonthBills(messId: String, monthKey: String): Flow<List&lt;MonthlyBillEntity&gt;>

    @Query("SELECT * FROM monthly_bills WHERE messId = :messId AND memberUid = :memberUid ORDER BY monthKey DESC")
    fun observeMemberBills(messId: String, memberUid: String): Flow<List<MonthlyBillEntity>>

    @Upsert
    suspend fun upsertBills(bills: List<MonthlyBillEntity>)

    @Query("SELECT * FROM monthly_snapshots WHERE messId = :messId AND monthKey = :monthKey LIMIT 1")
    fun observeMonthSnapshot(messId: String, monthKey: String): Flow<MonthlySnapshotEntity?>

    @Query("SELECT * FROM monthly_snapshots WHERE messId = :messId ORDER BY monthKey DESC")
    fun observeAllSnapshots(messId: String): Flow<List<MonthlySnapshotEntity>>

    @Upsert
    suspend fun upsertSnapshot(snapshot: MonthlySnapshotEntity)
}

@Dao
interface MessagingDao {
    @Query("SELECT * FROM conversations WHERE messId = :messId ORDER BY lastMessageAt DESC")
    fun observeConversations(messId: String): Flow<List&lt;ConversationEntity&gt;>

    @Query("SELECT * FROM conversations WHERE messId = :messId AND memberUid = :memberUid LIMIT 1")
    fun observeMemberConversation(messId: String, memberUid: String): Flow<ConversationEntity?>

    @Upsert
    suspend fun upsertConversation(conversation: ConversationEntity)

    @Upsert
    suspend fun upsertConversations(conversations: List<ConversationEntity>)

    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY sentAt ASC")
    fun observeMessages(conversationId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM messages WHERE messId = :messId AND senderUid != :myUid AND isRead = 0")
    fun observeUnreadIncomingMessages(messId: String, myUid: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM messages WHERE messId = :messId AND text LIKE 'আজ আপনার বাজারের পালা%'")
    fun observeBazarReminderMessages(messId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT id FROM messages WHERE messId = :messId AND isRead = 1")
    suspend fun getReadMessageIds(messId: String): List<String>

    @Upsert
    suspend fun upsertMessage(message: ChatMessageEntity)

    @Upsert
    suspend fun upsertMessages(messages: List<ChatMessageEntity>)

    @Query("UPDATE messages SET isRead = 1, readAt = :readAt WHERE conversationId = :conversationId AND senderUid != :readerUid AND isRead = 0")
    suspend fun markConversationMessagesRead(conversationId: String, readerUid: String, readAt: Long)

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessageById(messageId: String)

    @Query("DELETE FROM conversations WHERE id = :conversationId")
    suspend fun deleteConversationById(conversationId: String)
}

@Dao
interface NotificationAndAuditDao {
    @Query("SELECT * FROM notifications WHERE messId = :messId AND recipientUid = :uid ORDER BY createdAt DESC LIMIT 50")
    fun observeNotifications(messId: String, uid: String): Flow<List&lt;NotificationEntity&gt;>

    @Upsert
    suspend fun upsertNotification(notification: NotificationEntity)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationRead(id: String)

    @Query("SELECT * FROM audit_logs WHERE messId = :messId ORDER BY timestamp DESC LIMIT 100")
    fun observeAuditLogs(messId: String): Flow<List<AuditLogEntity>>

    @Upsert
    suspend fun upsertAuditLog(log: AuditLogEntity)
}

@Dao
interface PendingSyncDao {
    @Query("SELECT * FROM pending_sync_operations WHERE status IN ('PENDING', 'ERROR') ORDER BY createdAt ASC")
    suspend fun getQueuedOperations(): List&lt;PendingSyncOperationEntity&gt;

    @Query("SELECT COUNT(*) FROM pending_sync_operations WHERE status IN ('PENDING', 'SYNCING', 'ERROR')")
    fun observePendingCount(): Flow<Int>

    @Upsert
    suspend fun enqueue(operation: PendingSyncOperationEntity)

    @Query("UPDATE pending_sync_operations SET status = :status, retryCount = :retryCount, lastError = :lastError, updatedAt = :updatedAt WHERE operationId = :operationId")
    suspend fun updateStatus(operationId: String, status: String, retryCount: Int, lastError: String?, updatedAt: Long)

    @Query("DELETE FROM pending_sync_operations WHERE operationId = :operationId")
    suspend fun deleteOperation(operationId: String)
}


@Dao
interface AiChatDao {
    @Query("SELECT * FROM ai_chat_sessions ORDER BY updatedAt DESC")
    fun observeSessions(): Flow<List&lt;AiChatSessionEntity&gt;>

    @Query("SELECT * FROM ai_chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    suspend fun getMessagesForSession(sessionId: String): List<AiChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: AiChatSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: AiChatMessageEntity)

    @Query("DELETE FROM ai_chat_messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesForSession(sessionId: String)

    @Query("DELETE FROM ai_chat_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)
}
