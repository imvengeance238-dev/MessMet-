package com.messmate.ai.di

import android.content.Context
import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.messmate.ai.BuildConfig
import com.messmate.ai.data.local.MessMateDatabase
import com.messmate.ai.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.postgrest.Postgrest
import io.github.jan.supabase.realtime.Realtime
import io.github.jan.supabase.storage.Storage
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModules {

    @Provides
    @Singleton
    fun provideSupabaseClient(): SupabaseClient {
        return createSupabaseClient(
            supabaseUrl = BuildConfig.SUPABASE_URL,
            supabaseKey = BuildConfig.SUPABASE_ANON_KEY
        ) {
            install(Auth)
            install(Postgrest)
            install(Realtime)
            install(Storage)
        }
    }

    private val migration1To2 = object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("""CREATE TABLE ai_chat_sessions (
                id TEXT NOT NULL PRIMARY KEY, title TEXT NOT NULL,
                createdAt INTEGER NOT NULL, updatedAt INTEGER NOT NULL
            )""")
            db.execSQL("""CREATE TABLE ai_chat_messages (
                id TEXT NOT NULL PRIMARY KEY, sessionId TEXT NOT NULL,
                isUser INTEGER NOT NULL, text TEXT NOT NULL,
                attachmentNames TEXT NOT NULL, createdAt INTEGER NOT NULL
            )""")
            db.execSQL("CREATE INDEX index_ai_chat_messages_sessionId ON ai_chat_messages(sessionId)")
        }
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MessMateDatabase {
        return Room.databaseBuilder(
            context,
            MessMateDatabase::class.java,
            "messmate_ai.db"
        ).addMigrations(migration1To2).build()
    }

    @Provides fun provideUserDao(db: MessMateDatabase): UserDao = db.userDao()
    @Provides fun provideMessDao(db: MessMateDatabase): MessDao = db.messDao()
    @Provides fun provideMemberDao(db: MessMateDatabase): MemberDao = db.memberDao()
    @Provides fun provideAttendanceDao(db: MessMateDatabase): AttendanceDao = db.attendanceDao()
    @Provides fun provideMealRequestDao(db: MessMateDatabase): MealRequestDao = db.mealRequestDao()
    @Provides fun provideMarketDao(db: MessMateDatabase): MarketDao = db.marketDao()
    @Provides fun provideExpenseDao(db: MessMateDatabase): ExpenseDao = db.expenseDao()
    @Provides fun providePaymentDao(db: MessMateDatabase): PaymentDao = db.paymentDao()
    @Provides fun provideBillingDao(db: MessMateDatabase): BillingDao = db.billingDao()
    @Provides fun provideMessagingDao(db: MessMateDatabase): MessagingDao = db.messagingDao()
    @Provides fun provideNotificationAndAuditDao(db: MessMateDatabase): NotificationAndAuditDao = db.notificationAndAuditDao()
    @Provides fun providePendingSyncDao(db: MessMateDatabase): PendingSyncDao = db.pendingSyncDao()
    @Provides fun provideAiChatDao(db: MessMateDatabase): AiChatDao = db.aiChatDao()
}
