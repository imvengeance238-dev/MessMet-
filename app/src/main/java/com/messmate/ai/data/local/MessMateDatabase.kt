package com.messmate.ai.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.messmate.ai.data.local.dao.*
import com.messmate.ai.data.local.entity.*

@Database(
    entities = [
        UserProfileEntity::class,
        MessEntity::class,
        MemberEntity::class,
        AttendanceEntity::class,
        MealRequestEntity::class,
        MarketPurchaseEntity::class,
        MonthlyGasConfigEntity::class,
        MemberRentConfigEntity::class,
        OtherExpenseEntity::class,
        PaymentEntity::class,
        MonthlyBillEntity::class,
        MonthlySnapshotEntity::class,
        ConversationEntity::class,
        ChatMessageEntity::class,
        NotificationEntity::class,
        AuditLogEntity::class,
        PendingSyncOperationEntity::class,
        AiChatSessionEntity::class,
        AiChatMessageEntity::class
    ],
    version = 2,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class MessMateDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun messDao(): MessDao
    abstract fun memberDao(): MemberDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun mealRequestDao(): MealRequestDao
    abstract fun marketDao(): MarketDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun paymentDao(): PaymentDao
    abstract fun billingDao(): BillingDao
    abstract fun messagingDao(): MessagingDao
    abstract fun notificationAndAuditDao(): NotificationAndAuditDao
    abstract fun pendingSyncDao(): PendingSyncDao
    abstract fun aiChatDao(): AiChatDao
}
