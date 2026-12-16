package com.messmate.ai.data.sync

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.messmate.ai.data.remote.MessRealtimeSyncManager
import com.messmate.ai.util.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MessLiveNotificationService : Service() {

    @Inject lateinit var realtimeSyncManager: MessRealtimeSyncManager
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (intent?.action == ACTION_STOP) {
            prefs.edit().clear().apply()
            realtimeSyncManager.stopSync()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val messId = intent?.getStringExtra(EXTRA_MESS_ID) ?: prefs.getString(KEY_MESS_ID, null)
        val uid = intent?.getStringExtra(EXTRA_UID) ?: prefs.getString(KEY_UID, null)
        val adminUid = intent?.getStringExtra(EXTRA_ADMIN_UID) ?: prefs.getString(KEY_ADMIN_UID, null)

        if (intent != null && !messId.isNullOrBlank()) {
            prefs.edit()
                .putString(KEY_MESS_ID, messId)
                .putString(KEY_UID, uid)
                .putString(KEY_ADMIN_UID, adminUid)
                .apply()
        }

        val notification = notificationHelper.buildLiveSyncNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NotificationHelper.LIVE_SYNC_NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            startForeground(NotificationHelper.LIVE_SYNC_NOTIFICATION_ID, notification)
        }

        if (!messId.isNullOrBlank() && !uid.isNullOrBlank()) {
            realtimeSyncManager.updateUserContext(uid, adminUid, notificationsEnabled = true)
            realtimeSyncManager.startSync(messId)
        }

        return START_STICKY
    }

    companion object {
        private const val PREFS_NAME = "messmate_live_service"
        private const val KEY_MESS_ID = "mess_id"
        private const val KEY_UID = "uid"
        private const val KEY_ADMIN_UID = "admin_uid"
        private const val ACTION_START = "com.messmate.ai.action.START_LIVE_SYNC"
        private const val ACTION_STOP = "com.messmate.ai.action.STOP_LIVE_SYNC"
        private const val EXTRA_MESS_ID = "extra_mess_id"
        private const val EXTRA_UID = "extra_uid"
        private const val EXTRA_ADMIN_UID = "extra_admin_uid"

        fun start(context: Context, messId: String, uid: String?, adminUid: String?) {
            val intent = Intent(context, MessLiveNotificationService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_MESS_ID, messId)
                putExtra(EXTRA_UID, uid)
                putExtra(EXTRA_ADMIN_UID, adminUid)
            }
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            val intent = Intent(context, MessLiveNotificationService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.startService(intent) }
        }
    }
}
