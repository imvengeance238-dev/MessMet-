package com.messmate.ai

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.messmate.ai.data.sync.MessBackgroundCheckWorker
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class MessMateApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // 15-minute periodic background checks (updates, bazar reminders, non-FCM alerts).
        // KEEP policy keeps this idempotent even though MainViewModel schedules it too.
        MessBackgroundCheckWorker.schedule(this)
    }
}
