package com.messmate.ai.di

import android.content.Context
import androidx.room.Room
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.messmate.ai.data.local.MessMateDatabase
import com.messmate.ai.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModules {

    @Provides
    @Singleton
    fun provideFirebaseAuth(): FirebaseAuth = FirebaseAuth.getInstance()

    @Provides
    @Singleton
    fun provideFirebaseFirestore(): FirebaseFirestore {
        return FirebaseFirestore.getInstance().apply {
            firestoreSettings = FirebaseFirestoreSettings.Builder()
                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                .build()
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
}
