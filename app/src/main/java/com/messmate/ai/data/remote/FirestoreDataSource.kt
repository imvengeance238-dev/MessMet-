package com.messmate.ai.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

object FirestoreCollections {
    const val USERS = "users"
    const val MESSES = "messes"
    const val MEMBERS = "members"
    const val ATTENDANCE = "attendance"
    const val MEAL_REQUESTS = "mealRequests"
    const val MARKET_PURCHASES = "marketPurchases"
    const val GAS_CONFIGS = "gasConfigs"
    const val RENT_CONFIGS = "rentConfigs"
    const val EXPENSES = "expenses"
    const val PAYMENTS = "payments"
    const val MONTHLY_BILLS = "monthlyBills"
    const val MONTHLY_SNAPSHOTS = "monthlySnapshots"
    const val CONVERSATIONS = "conversations"
    const val MESSAGES = "messages"
    const val NOTIFICATIONS = "notifications"
    const val AUDIT_LOGS = "auditLogs"
    const val APP_SETTINGS = "appSettings"
}

class SyncConflictException(message: String) : Exception(message)

@Singleton
class FirestoreDataSource @Inject constructor(
    private val firestore: FirebaseFirestore
) {
    suspend fun upsertWithVersionCheck(
        collection: String,
        documentId: String,
        data: Map<String, Any?>,
        expectedVersion: Long
    ) {
        val docRef = firestore.collection(collection).document(documentId)
        firestore.runTransaction { tx ->
            val snapshot = tx.get(docRef)
            if (snapshot.exists()) {
                val remoteVersion = snapshot.getLong("version") ?: 0L
                if (expectedVersion > 0L && remoteVersion > expectedVersion) {
                    throw SyncConflictException(
                        "Remote document $collection/$documentId has newer version $remoteVersion > $expectedVersion"
                    )
                }
            }
            tx.set(docRef, data, SetOptions.merge())
        }.await()
    }

    suspend fun deleteDocument(collection: String, documentId: String) {
        firestore.collection(collection).document(documentId).delete().await()
    }

    suspend fun getDocument(collection: String, documentId: String): Map<String, Any?>? {
        val snap = firestore.collection(collection).document(documentId).get().await()
        return if (snap.exists()) snap.data else null
    }

    suspend fun queryByMessId(
        collection: String,
        messId: String,
        limit: Long = 200
    ): List<Map<String, Any?>> {
        val snap = firestore.collection(collection)
            .whereEqualTo("messId", messId)
            .limit(limit)
            .get()
            .await()
        return snap.documents.mapNotNull { it.data }
    }

    suspend fun queryMessByInviteCode(inviteCode: String): Map<String, Any?>? {
        val snap = firestore.collection(FirestoreCollections.MESSES)
            .whereEqualTo("inviteCode", inviteCode.trim().uppercase())
            .limit(1)
            .get()
            .await()
        return snap.documents.firstOrNull()?.data
    }

    suspend fun queryPagedMembers(
        messId: String,
        pageSize: Long = 25,
        lastFullName: String? = null
    ): List<Map<String, Any?>> {
        var query: Query = firestore.collection(FirestoreCollections.MEMBERS)
            .whereEqualTo("messId", messId)
            .orderBy("fullName", Query.Direction.ASCENDING)
            .limit(pageSize)
        if (!lastFullName.isNullOrBlank()) {
            query = query.startAfter(lastFullName)
        }
        return query.get().await().documents.mapNotNull { it.data }
    }

    suspend fun transferAdminTransaction(
        messId: String,
        previousAdminUid: String,
        newAdminUid: String,
        nowMillis: Long
    ) {
        val messRef = firestore.collection(FirestoreCollections.MESSES).document(messId)
        val prevRef = firestore.collection(FirestoreCollections.MEMBERS).document("${messId}_$previousAdminUid")
        val nextRef = firestore.collection(FirestoreCollections.MEMBERS).document("${messId}_$newAdminUid")

        firestore.runTransaction { tx ->
            val messSnap = tx.get(messRef)
            val currentAdmin = messSnap.getString("currentAdminUid")
            if (currentAdmin != previousAdminUid) {
                throw SyncConflictException("Admin has already been changed.")
            }
            val nextVersion = (messSnap.getLong("version") ?: 1L) + 1L
            tx.update(messRef, mapOf("currentAdminUid" to newAdminUid, "updatedAt" to nowMillis, "version" to nextVersion))
            tx.set(prevRef, mapOf("role" to "MEMBER", "updatedAt" to nowMillis), SetOptions.merge())
            tx.set(nextRef, mapOf("role" to "ADMIN", "updatedAt" to nowMillis), SetOptions.merge())
        }.await()
    }

    companion object {
        fun jsonToMap(jsonString: String): Map<String, Any?> {
            val obj = JSONObject(jsonString)
            val map = mutableMapOf<String, Any?>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val value = obj.get(key)
                map[key] = when (value) {
                    JSONObject.NULL -> null
                    is JSONObject -> jsonObjectToMap(value)
                    is JSONArray -> jsonArrayToList(value)
                    else -> value
                }
            }
            return map
        }

        private fun jsonObjectToMap(obj: JSONObject): Map<String, Any?> {
            val map = mutableMapOf<String, Any?>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val v = obj.get(key)
                map[key] = when (v) {
                    JSONObject.NULL -> null
                    is JSONObject -> jsonObjectToMap(v)
                    is JSONArray -> jsonArrayToList(v)
                    else -> v
                }
            }
            return map
        }

        private fun jsonArrayToList(arr: JSONArray): List<Any?> {
            return List(arr.length()) { idx ->
                when (val v = arr.get(idx)) {
                    JSONObject.NULL -> null
                    is JSONObject -> jsonObjectToMap(v)
                    is JSONArray -> jsonArrayToList(v)
                    else -> v
                }
            }
        }
    }
}
