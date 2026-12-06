package com.messmate.ai.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.messmate.ai.data.local.dao.PendingSyncDao
import com.messmate.ai.data.remote.SupabaseDataSource
import com.messmate.ai.domain.model.SyncState
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val pendingSyncDao: PendingSyncDao,
    private val supabaseDataSource: SupabaseDataSource
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val operations = pendingSyncDao.getQueuedOperations()
        if (operations.isEmpty()) return@withContext Result.success()

        // Ensure Supabase Auth session JWT is loaded from storage before calling Postgrest RLS
        val hasSession = supabaseDataSource.awaitAuthSession()
        if (!hasSession) {
            return@withContext Result.retry()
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
                        msg.contains("22P02") ||
                        msg.contains("invalid input syntax", ignoreCase = true) ||
                        msg.contains("row-level security", ignoreCase = true) ||
                        msg.contains("violates", ignoreCase = true)
                    )
                if (isPermanentRejection) {
                    // Drop permanently rejected stale operation so it doesn't block the queue forever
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

        if (hasTransientFailure) Result.retry() else Result.success()
    }
}
