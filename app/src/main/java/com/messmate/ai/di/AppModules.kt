package com.messmate.ai.di

import android.content.Context
import androidx.room.Room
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

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MessMateDatabase {
        return Room.databaseBuilder(
            context,
            MessMateDatabase::class.java,
            "messmate_ai.db"
        ).fallbackToDestructiveMigration().build()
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
