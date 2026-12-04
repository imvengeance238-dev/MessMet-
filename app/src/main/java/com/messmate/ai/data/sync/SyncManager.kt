package com.messmate.ai.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.messmate.ai.data.local.dao.PendingSyncDao
import com.messmate.ai.data.local.entity.PendingSyncOperationEntity
import com.messmate.ai.domain.model.SyncState
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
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
    private val pendingSyncDao: PendingSyncDao
) {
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
        scheduleSync()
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
        scheduleSync()
    }

    fun scheduleSync() {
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
