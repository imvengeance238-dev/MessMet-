package com.messmate.ai.data.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.messmate.ai.data.local.dao.PendingSyncDao
import com.messmate.ai.data.remote.FirestoreDataSource
import com.messmate.ai.data.remote.SyncConflictException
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
    private val firestoreDataSource: FirestoreDataSource
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val operations = pendingSyncDao.getQueuedOperations()
        if (operations.isEmpty()) return@withContext Result.success()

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
                    "UPSERT" -> {
                        val map = FirestoreDataSource.jsonToMap(op.payloadJson)
                        firestoreDataSource.upsertWithVersionCheck(
                            collection = op.collectionName,
                            documentId = op.documentId,
                            data = map,
                            expectedVersion = op.expectedVersion
                        )
                    }
                    "DELETE" -> {
                        firestoreDataSource.deleteDocument(
                            collection = op.collectionName,
                            documentId = op.documentId
                        )
                    }
                }
                pendingSyncDao.deleteOperation(op.operationId)
            } catch (conflict: SyncConflictException) {
                pendingSyncDao.updateStatus(
                    operationId = op.operationId,
                    status = SyncState.CONFLICT.name,
                    retryCount = op.retryCount,
                    lastError = conflict.message,
                    updatedAt = System.currentTimeMillis()
                )
            } catch (e: Exception) {
                hasTransientFailure = true
                pendingSyncDao.updateStatus(
                    operationId = op.operationId,
                    status = SyncState.ERROR.name,
                    retryCount = op.retryCount + 1,
                    lastError = e.localizedMessage,
                    updatedAt = System.currentTimeMillis()
                )
            }
        }

        if (hasTransientFailure) Result.retry() else Result.success()
    }
}
