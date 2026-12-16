package com.messmate.ai.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.messmate.ai.data.local.dao.PendingSyncDao
import com.messmate.ai.data.local.entity.PendingSyncOperationEntity
import com.messmate.ai.data.remote.SupabaseDataSource
import com.messmate.ai.data.update.AppUpdateWorker
import com.messmate.ai.domain.model.SyncState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class SyncStatusSummary(
    val pendingCount: Int = 0,
    val state: SyncState = SyncState.SYNCED
)

@Singleton
class SyncManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val pendingSyncDao: PendingSyncDao,
    private val supabaseDataSource: SupabaseDataSource
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val flushMutex = Mutex()

    val syncStatus: Flow<SyncStatusSummary> = pendingSyncDao.observePendingCount().map { count ->
        SyncStatusSummary(
            pendingCount = count,
            state = if (count > 0) SyncState.PENDING else SyncState.SYNCED
        )
    }

    suspend fun enqueueUpsert(
        messId: String,
        collectionName: String,
        documentId: String,
        payload: Map<String, Any?>,
        expectedVersion: Long
    ) {
        val op = PendingSyncOperationEntity(
            operationId = UUID.randomUUID().toString(),
            messId = messId,
            collectionName = collectionName,
            documentId = documentId,
            operationType = "UPSERT",
            payloadJson = JSONObject(payload).toString(),
            expectedVersion = expectedVersion
        )
        pendingSyncDao.enqueue(op)
        ioScope.launch { flushPendingNow() }
    }

    suspend fun enqueueDelete(
        messId: String,
        collectionName: String,
        documentId: String
    ) {
        val op = PendingSyncOperationEntity(
            operationId = UUID.randomUUID().toString(),
            messId = messId,
            collectionName = collectionName,
            documentId = documentId,
            operationType = "DELETE",
            payloadJson = "{}",
            expectedVersion = 0L
        )
        pendingSyncDao.enqueue(op)
        ioScope.launch { flushPendingNow() }
    }

    suspend fun flushPendingNow(): Boolean = flushMutex.withLock {
        val operations = pendingSyncDao.getQueuedOperations()
        if (operations.isEmpty()) return@withLock true

        val hasSession = supabaseDataSource.awaitAuthSession()
        if (!hasSession) {
            enqueueBackgroundWorker()
            return@withLock false
        }

        var hasTransientFailure = false
        for (op in operations) {
            pendingSyncDao.updateStatus(
                operationId = op.operationId,
                status = SyncState.SYNCING.name,
                retryCount = op.retryCount,
                lastError = null,
                updatedAt = System.currentTimeMillis()
            )
            try {
                when (op.operationType) {
                    "UPSERT" -> supabaseDataSource.upsertJson(op.collectionName, op.payloadJson)
                    "DELETE" -> supabaseDataSource.deleteById(op.collectionName, "id", op.documentId)
                }
                pendingSyncDao.deleteOperation(op.operationId)
            } catch (e: Exception) {
                val msg = e.localizedMessage.orEmpty()
                val isPermanentRejection = (
                    msg.contains("42501") ||
                        msg.contains("23502") ||
                        msg.contains("23503") ||
                        msg.contains("row-level security", ignoreCase = true) ||
                        msg.contains("violates", ignoreCase = true)
                    )
                if (isPermanentRejection) {
                    pendingSyncDao.deleteOperation(op.operationId)
                } else {
                    hasTransientFailure = true
                    pendingSyncDao.updateStatus(
                        operationId = op.operationId,
                        status = SyncState.ERROR.name,
                        retryCount = op.retryCount + 1,
                        lastError = msg,
                        updatedAt = System.currentTimeMillis()
                    )
                }
            }
        }
        if (hasTransientFailure) enqueueBackgroundWorker()
        !hasTransientFailure
    }

    fun scheduleUpdateChecks() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = PeriodicWorkRequestBuilder<AppUpdateWorker>(6, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "messmate_app_update_check",
            ExistingPeriodicWorkPolicy.KEEP,
            req
        )
    }

    fun scheduleSync() {
        ioScope.launch { flushPendingNow() }
    }

    private fun enqueueBackgroundWorker() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<SyncWorker>()
            .setConstraints(constraints)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 5, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_SYNC_WORK,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    companion object {
        private const val UNIQUE_SYNC_WORK = "messmate_offline_sync_work"
    }
}
