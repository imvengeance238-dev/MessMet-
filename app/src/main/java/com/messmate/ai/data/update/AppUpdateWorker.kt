package com.messmate.ai.data.update

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.messmate.ai.util.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class AppUpdateWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val appUpdateManager: AppUpdateManager,
    private val notificationHelper: NotificationHelper
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val update = appUpdateManager.checkForUpdate()
        if (update != null) {
            notificationHelper.showNotificationOnce(
                "upd_" + update.latestVersion,
                title = "MessMate AI আপডেট (v${update.latestVersion})",
                body = "নতুন ভার্সন এসেছে! অ্যাপটি ব্যবহার করতে এখনই আপডেট করুন।"
            )
        }
        return Result.success()
    }
}
