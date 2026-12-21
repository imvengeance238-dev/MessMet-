package com.messmate.ai.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.messmate.ai.data.local.dao.MealRequestDao
import com.messmate.ai.data.local.dao.NotificationAndAuditDao
import com.messmate.ai.data.local.entity.AuditLogEntity
import com.messmate.ai.data.remote.SupabaseDataSource
import com.messmate.ai.data.remote.SupabaseTables
import com.messmate.ai.data.update.AppUpdateManager
import com.messmate.ai.domain.model.CancellationRequestStatus
import com.messmate.ai.util.NotificationHelper
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.OffsetDateTime
import java.util.concurrent.TimeUnit

/**
 * Periodic background checker scheduled every 15 minutes (network-required, KEEP policy) from
 * MessMateApplication and MainViewModel, so the checks run even when the app is closed:
 * app update checks, bazar-duty reminders, and non-FCM meal-request alerts are all posted via
 * NotificationHelper using stable delivered_notif_ids keys (req_<id>, upd_<version>, bazar_<id>)
 * with deterministic notification id hashes — a delivered id is never posted again.
 */
@HiltWorker
class MessBackgroundCheckWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val appUpdateManager: AppUpdateManager,
    private val notificationHelper: NotificationHelper,
    private val supabaseDataSource: SupabaseDataSource,
    private val mealRequestDao: MealRequestDao,
    private val notificationAndAuditDao: NotificationAndAuditDao
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return try {
            checkAppUpdates()
            checkBazarReminders()
            checkPendingMealRequests()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    /** Active mess/user context persisted by MessLiveNotificationService ("messmate_live_service"). */
    private fun activeContext(): Triple<String, String, String>? {
        val prefs = applicationContext.getSharedPreferences("messmate_live_service", Context.MODE_PRIVATE)
        val messId = prefs.getString("mess_id", null).orEmpty()
        val uid = prefs.getString("uid", null).orEmpty()
        val adminUid = prefs.getString("admin_uid", null).orEmpty()
        return if (messId.isNotBlank() && uid.isNotBlank()) Triple(messId, uid, adminUid) else null
    }

    private suspend fun checkAppUpdates() {
        val update = appUpdateManager.checkForUpdate() ?: return
        notificationHelper.showNotificationOnce(
            "upd_${update.latestVersion}",
            "MessMate AI Update (v${update.latestVersion})",
            "A new version is available. Update to the latest version to continue."
        )
    }

    private suspend fun checkBazarReminders() {
        val (messId, uid, _) = activeContext() ?: return
        val now = System.currentTimeMillis()
        val logs = supabaseDataSource.getByColumn(SupabaseTables.AUDIT_LOGS, "mess_id", messId)
        logs.forEach { d ->
            val actionType = d.str("action_type")
            val targetUid = d.str("entity_id")
            if (actionType != "BAZAR_REMINDER" || targetUid != uid) return@forEach
            val id = d.str("id").ifBlank { return@forEach }
            val summary = d.str("summary").ifBlank { "Bazar Reminder" }
            val ts = parseTimestamp(d.str("timestamp").ifBlank { d.str("created_at") })
            notificationAndAuditDao.upsertAuditLog(
                AuditLogEntity(
                    id = id,
                    messId = messId,
                    actorUid = d.str("actor_uid"),
                    actorName = d.str("actor_name"),
                    actionType = actionType,
                    entityType = d.str("entity_type"),
                    entityId = targetUid,
                    summary = summary,
                    timestamp = ts ?: now
                )
            )
            val withinDay = ts != null && now - ts in 0..DAY_MS
            if (withinDay || ts == null) {
                notificationHelper.showNotificationOnce(
                    "bazar_$id",
                    "Bazar Reminder",
                    summary,
                    isReminder = true
                )
            }
        }
    }

    private suspend fun checkPendingMealRequests() {
        val (messId, uid, adminUid) = activeContext() ?: return
        // Request alerts target the admin only.
        if (adminUid.isBlank() || adminUid != uid) return
        val now = System.currentTimeMillis()
        mealRequestDao.observeAllRequests(messId).first().forEach { r ->
            if (r.status == CancellationRequestStatus.PENDING.name &&
                r.memberUid != uid &&
                now - r.createdAt in 0..DAY_MS
            ) {
                notificationHelper.showNotificationOnce(
                    "req_${r.id}",
                    "New Meal Off Request",
                    "${r.memberName}: ${r.mealPeriod} on ${r.dateIso}"
                )
            }
        }
    }

    private fun parseTimestamp(raw: String): Long? {
        if (raw.isBlank()) return null
        raw.toLongOrNull()?.let { return it }
        return runCatching { OffsetDateTime.parse(raw).toInstant().toEpochMilli() }.getOrNull()
            ?: runCatching { Instant.parse(raw).toEpochMilli() }.getOrNull()
    }

    private fun JsonObject.str(key: String): String = this[key]?.jsonPrimitive?.contentOrNull.orEmpty()

    companion object {
        const val UNIQUE_WORK_NAME = "messmate_background_check"
        private const val DAY_MS = 24 * 60 * 60 * 1000L

        /**
         * Enqueues the 15-minute periodic background check with a CONNECTED-network constraint.
         * KEEP policy makes this idempotent — safe to call from both MessMateApplication and
         * MainViewModel without stacking duplicate work.
         */
        fun schedule(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<MessBackgroundCheckWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
