package com.messmate.ai.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.messmate.ai.domain.model.*

@Entity(tableName = "users")
data class UserProfileEntity(
    @PrimaryKey val uid: String,
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val photoUrl: String?,
    val activeMessId: String?,
    val linkedProviders: List&lt;String&gt;,
    val profileCompleted: Boolean,
    val createdAt: Long,
    val updatedAt: Long
)

@Entity(tableName = "messes")
data class MessEntity(
    @PrimaryKey val id: String,
    val name: String,
    val currentAdminUid: String,
    val inviteCode: String,
    val createdAt: Long,
    val updatedAt: Long,
    val version: Long
)

@Entity(
    tableName = "members",
    indices = [Index("messId"), Index("status"), Index("fullName")]
)
data class MemberEntity(
    @PrimaryKey val uid: String,
    val messId: String,
    val fullName: String,
    val email: String,
    val phoneNumber: String,
    val photoUrl: String?,
    val role: String,
    val status: String,
    val joiningDate: Long,
    val updatedAt: Long,
    val version: Long,
    val syncState: String
)

@Entity(
    tableName = "attendance",
    indices = [Index("messId"), Index("memberUid"), Index("dateIso")]
)
data class AttendanceEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val memberUid: String,
    val dateIso: String,
    val mealPeriod: String,
    val status: String,
    val updatedByUid: String,
    val updatedAt: Long,
    val version: Long,
    val syncState: String
)

@Entity(
    tableName = "meal_requests",
    indices = [Index("messId"), Index("memberUid"), Index("status")]
)
data class MealRequestEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val memberUid: String,
    val memberName: String,
    val dateIso: String,
    val mealPeriod: String,
    val reason: String,
    val status: String,
    val reviewedByUid: String?,
    val reviewedAt: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val version: Long,
    val syncState: String
)

@Entity(
    tableName = "market_purchases",
    indices = [Index("messId"), Index("monthKey"), Index("paidByUid")]
)
data class MarketPurchaseEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val monthKey: String,
    val purchaseDateIso: String,
    val itemName: String,
    val quantity: Double,
    val unit: String,
    val unitPrice: Double,
    val totalPrice: Double,
    val paidByUid: String,
    val notes: String,
    val createdByUid: String,
    val createdAt: Long,
    val updatedAt: Long,
    val version: Long,
    val syncState: String
)

@Entity(
    tableName = "monthly_gas_configs",
    indices = [Index("messId"), Index("monthKey")]
)
data class MonthlyGasConfigEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val monthKey: String,
    val gasChargePerMember: Double,
    val updatedByUid: String,
    val updatedAt: Long,
    val version: Long,
    val syncState: String
)

@Entity(
    tableName = "member_rent_configs",
    indices = [Index("messId"), Index("monthKey"), Index("memberUid")]
)
data class MemberRentConfigEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val monthKey: String,
    val memberUid: String,
    val rentAmount: Double,
    val notes: String,
    val updatedByUid: String,
    val updatedAt: Long,
    val version: Long,
    val syncState: String
)

@Entity(
    tableName = "other_expenses",
    indices = [Index("messId"), Index("monthKey")]
)
data class OtherExpenseEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val monthKey: String,
    val expenseName: String,
    val amount: Double,
    val dateIso: String,
    val sharingMethod: String,
    val assignedMemberUids: List&lt;String&gt;,
    val customShares: Map<String, Double>,
    val notes: String,
    val createdByUid: String,
    val createdAt: Long,
    val updatedAt: Long,
    val version: Long,
    val syncState: String
)

@Entity(
    tableName = "payments",
    indices = [Index("messId"), Index("monthKey"), Index("memberUid")]
)
data class PaymentEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val monthKey: String,
    val memberUid: String,
    val amount: Double,
    val paymentDateIso: String,
    val paymentMethod: String,
    val reference: String,
    val notes: String,
    val recordedByUid: String,
    val createdAt: Long,
    val updatedAt: Long,
    val version: Long,
    val syncState: String
)

@Entity(
    tableName = "monthly_bills",
    indices = [Index("messId"), Index("monthKey"), Index("memberUid")]
)
data class MonthlyBillEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val monthKey: String,
    val memberUid: String,
    val memberName: String,
    val weightedMeals: Double,
    val mealRate: Double,
    val mealCost: Double,
    val gasCharge: Double,
    val rentCharge: Double,
    val otherExpenseShare: Double,
    val totalCharges: Double,
    val marketPayerCredit: Double,
    val paymentsTotal: Double,
    val netPayable: Double,
    val remainingBalance: Double,
    val isClosedSnapshot: Boolean,
    val generatedAt: Long
)

@Entity(
    tableName = "monthly_snapshots",
    indices = [Index("messId"), Index("monthKey")]
)
data class MonthlySnapshotEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val monthKey: String,
    val isClosed: Boolean,
    val totalMarketExpense: Double,
    val totalWeightedMeals: Double,
    val appliedMealRate: Double,
    val gasChargePerMember: Double,
    val totalOtherExpenses: Double,
    val totalPayments: Double,
    val closedByUid: String?,
    val closedAt: Long?,
    val reopenedByUid: String?,
    val reopenedAt: Long?,
    val adjustmentReason: String?,
    val version: Long
)

@Entity(
    tableName = "conversations",
    indices = [Index("messId"), Index("memberUid")]
)
data class ConversationEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val memberUid: String,
    val memberName: String,
    val lastMessageText: String,
    val lastMessageAt: Long,
    val unreadByAdminCount: Int,
    val unreadByMemberCount: Int,
    val updatedAt: Long
)

@Entity(
    tableName = "messages",
    indices = [Index("conversationId"), Index("sentAt")]
)
data class ChatMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val messId: String,
    val senderUid: String,
    val senderName: String,
    val senderRole: String,
    val text: String,
    val sentAt: Long,
    val readAt: Long?,
    val isRead: Boolean,
    val syncState: String
)

@Entity(
    tableName = "notifications",
    indices = [Index("messId"), Index("recipientUid")]
)
data class NotificationEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val recipientUid: String,
    val title: String,
    val body: String,
    val type: String,
    val referenceId: String?,
    val isRead: Boolean,
    val createdAt: Long
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("messId"), Index("timestamp")]
)
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val messId: String,
    val actorUid: String,
    val actorName: String,
    val actionType: String,
    val entityType: String,
    val entityId: String,
    val summary: String,
    val timestamp: Long
)

@Entity(
    tableName = "pending_sync_operations",
    indices = [Index("status"), Index("createdAt")]
)
data class PendingSyncOperationEntity(
    @PrimaryKey val operationId: String,
    val messId: String,
    val collectionName: String,
    val documentId: String,
    val operationType: String, // UPSERT, DELETE
    val payloadJson: String,
    val expectedVersion: Long,
    val retryCount: Int = 0,
    val status: String = SyncState.PENDING.name,
    val lastError: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// Mappers
fun UserProfileEntity.toDomain() = UserProfile(
    uid, fullName, email, phoneNumber, photoUrl, activeMessId, linkedProviders, profileCompleted, createdAt, updatedAt
)

fun UserProfile.toEntity() = UserProfileEntity(
    uid, fullName, email, phoneNumber, photoUrl, activeMessId, linkedProviders, profileCompleted, createdAt, updatedAt
)

fun MessEntity.toDomain() = Mess(id, name, currentAdminUid, inviteCode, createdAt, updatedAt, version)
fun Mess.toEntity() = MessEntity(id, name, currentAdminUid, inviteCode, createdAt, updatedAt, version)

fun MemberEntity.toDomain() = Member(
    uid, messId, fullName, email, phoneNumber, photoUrl,
    MemberRole.valueOf(role), MembershipStatus.valueOf(status),
    joiningDate, updatedAt, version, SyncState.valueOf(syncState)
)

fun Member.toEntity() = MemberEntity(
    uid, messId, fullName, email, phoneNumber, photoUrl,
    role.name, status.name, joiningDate, updatedAt, version, syncState.name
)

fun AttendanceEntity.toDomain() = AttendanceRecord(
    id, messId, memberUid, dateIso, MealPeriod.valueOf(mealPeriod),
    AttendanceStatus.valueOf(status), updatedByUid, updatedAt, version, SyncState.valueOf(syncState)
)

fun AttendanceRecord.toEntity() = AttendanceEntity(
    id, messId, memberUid, dateIso, mealPeriod.name,
    status.name, updatedByUid, updatedAt, version, syncState.name
)

fun MealRequestEntity.toDomain() = MealCancellationRequest(
    id, messId, memberUid, memberName, dateIso, MealPeriod.valueOf(mealPeriod),
    reason, CancellationRequestStatus.valueOf(status), reviewedByUid, reviewedAt,
    createdAt, updatedAt, version, SyncState.valueOf(syncState)
)

fun MealCancellationRequest.toEntity() = MealRequestEntity(
    id, messId, memberUid, memberName, dateIso, mealPeriod.name,
    reason, status.name, reviewedByUid, reviewedAt, createdAt, updatedAt, version, syncState.name
)

fun MarketPurchaseEntity.toDomain() = MarketPurchase(
    id, messId, monthKey, purchaseDateIso, itemName, quantity, unit, unitPrice, totalPrice,
    paidByUid, notes, createdByUid, createdAt, updatedAt, version, SyncState.valueOf(syncState)
)

fun MarketPurchase.toEntity() = MarketPurchaseEntity(
    id, messId, monthKey, purchaseDateIso, itemName, quantity, unit, unitPrice, totalPrice,
    paidByUid, notes, createdByUid, createdAt, updatedAt, version, syncState.name
)

fun MonthlyGasConfigEntity.toDomain() = MonthlyGasConfig(
    id, messId, monthKey, gasChargePerMember, updatedByUid, updatedAt, version, SyncState.valueOf(syncState)
)

fun MonthlyGasConfig.toEntity() = MonthlyGasConfigEntity(
    id, messId, monthKey, gasChargePerMember, updatedByUid, updatedAt, version, syncState.name
)

fun MemberRentConfigEntity.toDomain() = MemberRentConfig(
    id, messId, monthKey, memberUid, rentAmount, notes, updatedByUid, updatedAt, version, SyncState.valueOf(syncState)
)

fun MemberRentConfig.toEntity() = MemberRentConfigEntity(
    id, messId, monthKey, memberUid, rentAmount, notes, updatedByUid, updatedAt, version, syncState.name
)

fun OtherExpenseEntity.toDomain() = OtherExpense(
    id, messId, monthKey, expenseName, amount, dateIso, ExpenseSharingMethod.valueOf(sharingMethod),
    assignedMemberUids, customShares, notes, createdByUid, createdAt, updatedAt, version, SyncState.valueOf(syncState)
)

fun OtherExpense.toEntity() = OtherExpenseEntity(
    id, messId, monthKey, expenseName, amount, dateIso, sharingMethod.name,
    assignedMemberUids, customShares, notes, createdByUid, createdAt, updatedAt, version, syncState.name
)

fun PaymentEntity.toDomain() = Payment(
    id, messId, monthKey, memberUid, amount, paymentDateIso, PaymentMethod.valueOf(paymentMethod),
    reference, notes, recordedByUid, createdAt, updatedAt, version, SyncState.valueOf(syncState)
)

fun Payment.toEntity() = PaymentEntity(
    id, messId, monthKey, memberUid, amount, paymentDateIso, paymentMethod.name,
    reference, notes, recordedByUid, createdAt, updatedAt, version, syncState.name
)

fun MonthlyBillEntity.toDomain() = MonthlyBill(
    id, messId, monthKey, memberUid, memberName, weightedMeals, mealRate, mealCost,
    gasCharge, rentCharge, otherExpenseShare, totalCharges, marketPayerCredit,
    paymentsTotal, netPayable, remainingBalance, isClosedSnapshot, generatedAt
)

fun MonthlyBill.toEntity() = MonthlyBillEntity(
    id, messId, monthKey, memberUid, memberName, weightedMeals, mealRate, mealCost,
    gasCharge, rentCharge, otherExpenseShare, totalCharges, marketPayerCredit,
    paymentsTotal, netPayable, remainingBalance, isClosedSnapshot, generatedAt
)

fun MonthlySnapshotEntity.toDomain() = MonthlySnapshot(
    id, messId, monthKey, isClosed, totalMarketExpense, totalWeightedMeals, appliedMealRate,
    gasChargePerMember, totalOtherExpenses, totalPayments, closedByUid, closedAt,
    reopenedByUid, reopenedAt, adjustmentReason, version
)

fun MonthlySnapshot.toEntity() = MonthlySnapshotEntity(
    id, messId, monthKey, isClosed, totalMarketExpense, totalWeightedMeals, appliedMealRate,
    gasChargePerMember, totalOtherExpenses, totalPayments, closedByUid, closedAt,
    reopenedByUid, reopenedAt, adjustmentReason, version
)

fun ConversationEntity.toDomain() = Conversation(
    id, messId, memberUid, memberName, lastMessageText, lastMessageAt,
    unreadByAdminCount, unreadByMemberCount, updatedAt
)

fun Conversation.toEntity() = ConversationEntity(
    id, messId, memberUid, memberName, lastMessageText, lastMessageAt,
    unreadByAdminCount, unreadByMemberCount, updatedAt
)

fun ChatMessageEntity.toDomain() = ChatMessage(
    id, conversationId, messId, senderUid, senderName, MemberRole.valueOf(senderRole),
    text, sentAt, readAt, isRead, SyncState.valueOf(syncState)
)

fun ChatMessage.toEntity() = ChatMessageEntity(
    id, conversationId, messId, senderUid, senderName, senderRole.name,
    text, sentAt, readAt, isRead, syncState.name
)

fun NotificationEntity.toDomain() = AppNotification(
    id, messId, recipientUid, title, body, NotificationType.valueOf(type), referenceId, isRead, createdAt
)

fun AppNotification.toEntity() = NotificationEntity(
    id, messId, recipientUid, title, body, type.name, referenceId, isRead, createdAt
)

fun AuditLogEntity.toDomain() = AuditLog(
    id, messId, actorUid, actorName, actionType, entityType, entityId, summary, timestamp
)

fun AuditLog.toEntity() = AuditLogEntity(
    id, messId, actorUid, actorName, actionType, entityType, entityId, summary, timestamp
)


@Entity(tableName = "ai_chat_sessions")
data class AiChatSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "ai_chat_messages",
    indices = [Index("sessionId")]
)
data class AiChatMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val isUser: Boolean,
    val text: String,
    val attachmentNames: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
