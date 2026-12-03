package com.messmate.ai.data.remote

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.messmate.ai.data.local.dao.*
import com.messmate.ai.data.local.entity.*
import com.messmate.ai.domain.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps local Room database synchronized in real time with Cloud Firestore
 * for the active mess workspace across all devices and members.
 */
@Singleton
class MessRealtimeSyncManager @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val messDao: MessDao,
    private val memberDao: MemberDao,
    private val attendanceDao: AttendanceDao,
    private val mealRequestDao: MealRequestDao,
    private val marketDao: MarketDao,
    private val expenseDao: ExpenseDao,
    private val paymentDao: PaymentDao,
    private val billingDao: BillingDao,
    private val messagingDao: MessagingDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeMessId: String? = null
    private val registrations = mutableListOf<ListenerRegistration>()

    @Synchronized
    fun startSync(messId: String) {
        if (activeMessId == messId && registrations.isNotEmpty()) return
        stopSync()
        activeMessId = messId

        // 1. Mess workspace document
        registrations += firestore.collection(FirestoreCollections.MESSES)
            .document(messId)
            .addSnapshotListener { snap, _ ->
                val data = snap?.data ?: return@addSnapshotListener
                scope.launch {
                    val mess = Mess(
                        id = data["id"] as? String ?: messId,
                        name = data["name"] as? String ?: "Mess",
                        currentAdminUid = data["currentAdminUid"] as? String ?: "",
                        inviteCode = data["inviteCode"] as? String ?: "",
                        createdAt = (data["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                        updatedAt = (data["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                        version = (data["version"] as? Number)?.toLong() ?: 1L
                    )
                    messDao.upsertMess(mess.toEntity())
                }
            }

        // 2. Members
        registrations += firestore.collection(FirestoreCollections.MEMBERS)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    val entities = docs.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        Member(
                            uid = d["uid"] as? String ?: return@mapNotNull null,
                            messId = messId,
                            fullName = d["fullName"] as? String ?: "",
                            email = d["email"] as? String ?: "",
                            phoneNumber = d["phoneNumber"] as? String ?: "",
                            photoUrl = d["photoUrl"] as? String,
                            role = runCatching { MemberRole.valueOf(d["role"] as? String ?: "MEMBER") }.getOrDefault(MemberRole.MEMBER),
                            status = runCatching { MembershipStatus.valueOf(d["status"] as? String ?: "ACTIVE") }.getOrDefault(MembershipStatus.ACTIVE),
                            joiningDate = (d["joiningDate"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            updatedAt = (d["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            version = (d["version"] as? Number)?.toLong() ?: 1L,
                            syncState = SyncState.SYNCED
                        ).toEntity()
                    }
                    if (entities.isNotEmpty()) memberDao.upsertMembers(entities)
                }
            }

        // 3. Attendance
        registrations += firestore.collection(FirestoreCollections.ATTENDANCE)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    val entities = docs.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        AttendanceRecord(
                            id = d["id"] as? String ?: doc.id,
                            messId = messId,
                            memberUid = d["memberUid"] as? String ?: return@mapNotNull null,
                            dateIso = d["dateIso"] as? String ?: return@mapNotNull null,
                            mealPeriod = runCatching { MealPeriod.valueOf(d["mealPeriod"] as? String ?: "") }.getOrNull() ?: return@mapNotNull null,
                            status = runCatching { AttendanceStatus.valueOf(d["status"] as? String ?: "NOT_RECORDED") }.getOrDefault(AttendanceStatus.NOT_RECORDED),
                            updatedByUid = d["updatedByUid"] as? String ?: "",
                            updatedAt = (d["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            version = (d["version"] as? Number)?.toLong() ?: 1L,
                            syncState = SyncState.SYNCED
                        ).toEntity()
                    }
                    if (entities.isNotEmpty()) attendanceDao.upsertAttendanceList(entities)
                }
            }

        // 4. Meal Cancellation Requests
        registrations += firestore.collection(FirestoreCollections.MEAL_REQUESTS)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    val entities = docs.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        MealCancellationRequest(
                            id = d["id"] as? String ?: doc.id,
                            messId = messId,
                            memberUid = d["memberUid"] as? String ?: return@mapNotNull null,
                            memberName = d["memberName"] as? String ?: "",
                            dateIso = d["dateIso"] as? String ?: return@mapNotNull null,
                            mealPeriod = runCatching { MealPeriod.valueOf(d["mealPeriod"] as? String ?: "") }.getOrNull() ?: return@mapNotNull null,
                            reason = d["reason"] as? String ?: "",
                            status = runCatching { CancellationRequestStatus.valueOf(d["status"] as? String ?: "PENDING") }.getOrDefault(CancellationRequestStatus.PENDING),
                            reviewedByUid = d["reviewedByUid"] as? String,
                            reviewedAt = (d["reviewedAt"] as? Number)?.toLong(),
                            createdAt = (d["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            updatedAt = (d["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            version = (d["version"] as? Number)?.toLong() ?: 1L,
                            syncState = SyncState.SYNCED
                        ).toEntity()
                    }
                    if (entities.isNotEmpty()) mealRequestDao.upsertRequests(entities)
                }
            }

        // 5. Market Purchases
        registrations += firestore.collection(FirestoreCollections.MARKET_PURCHASES)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    val entities = docs.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        MarketPurchase(
                            id = d["id"] as? String ?: doc.id,
                            messId = messId,
                            monthKey = d["monthKey"] as? String ?: return@mapNotNull null,
                            purchaseDateIso = d["purchaseDateIso"] as? String ?: return@mapNotNull null,
                            itemName = d["itemName"] as? String ?: "",
                            quantity = (d["quantity"] as? Number)?.toDouble() ?: 0.0,
                            unit = d["unit"] as? String ?: "pcs",
                            unitPrice = (d["unitPrice"] as? Number)?.toDouble() ?: 0.0,
                            totalPrice = (d["totalPrice"] as? Number)?.toDouble() ?: 0.0,
                            paidByUid = d["paidByUid"] as? String ?: "",
                            notes = d["notes"] as? String ?: "",
                            createdByUid = d["createdByUid"] as? String ?: "",
                            createdAt = (d["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            updatedAt = (d["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            version = (d["version"] as? Number)?.toLong() ?: 1L,
                            syncState = SyncState.SYNCED
                        ).toEntity()
                    }
                    if (entities.isNotEmpty()) marketDao.upsertPurchases(entities)
                }
            }

        // 6. Gas Configs
        registrations += firestore.collection(FirestoreCollections.GAS_CONFIGS)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    docs.forEach { doc ->
                        val d = doc.data ?: return@forEach
                        val config = MonthlyGasConfig(
                            id = d["id"] as? String ?: doc.id,
                            messId = messId,
                            monthKey = d["monthKey"] as? String ?: return@forEach,
                            gasChargePerMember = (d["gasChargePerMember"] as? Number)?.toDouble() ?: MonthlyGasConfig.DEFAULT_GAS_CHARGE,
                            updatedByUid = d["updatedByUid"] as? String ?: "",
                            updatedAt = (d["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            version = (d["version"] as? Number)?.toLong() ?: 1L,
                            syncState = SyncState.SYNCED
                        )
                        expenseDao.upsertGasConfig(config.toEntity())
                    }
                }
            }

        // 7. Rent Configs
        registrations += firestore.collection(FirestoreCollections.RENT_CONFIGS)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    val entities = docs.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        MemberRentConfig(
                            id = d["id"] as? String ?: doc.id,
                            messId = messId,
                            monthKey = d["monthKey"] as? String ?: return@mapNotNull null,
                            memberUid = d["memberUid"] as? String ?: return@mapNotNull null,
                            rentAmount = (d["rentAmount"] as? Number)?.toDouble() ?: 0.0,
                            notes = d["notes"] as? String ?: "",
                            updatedByUid = d["updatedByUid"] as? String ?: "",
                            updatedAt = (d["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            version = (d["version"] as? Number)?.toLong() ?: 1L,
                            syncState = SyncState.SYNCED
                        ).toEntity()
                    }
                    if (entities.isNotEmpty()) expenseDao.upsertRentConfigs(entities)
                }
            }

        // 8. Other Expenses
        registrations += firestore.collection(FirestoreCollections.EXPENSES)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    val entities = docs.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        @Suppress("UNCHECKED_CAST")
                        val assigned = (d["assignedMemberUids"] as? List<String>).orEmpty()
                        @Suppress("UNCHECKED_CAST")
                        val rawCustom = (d["customShares"] as? Map<String, Number>).orEmpty()
                        OtherExpense(
                            id = d["id"] as? String ?: doc.id,
                            messId = messId,
                            monthKey = d["monthKey"] as? String ?: return@mapNotNull null,
                            expenseName = d["expenseName"] as? String ?: "",
                            amount = (d["amount"] as? Number)?.toDouble() ?: 0.0,
                            dateIso = d["dateIso"] as? String ?: return@mapNotNull null,
                            sharingMethod = runCatching { ExpenseSharingMethod.valueOf(d["sharingMethod"] as? String ?: "EQUAL") }.getOrDefault(ExpenseSharingMethod.EQUAL),
                            assignedMemberUids = assigned,
                            customShares = rawCustom.mapValues { it.value.toDouble() },
                            notes = d["notes"] as? String ?: "",
                            createdByUid = d["createdByUid"] as? String ?: "",
                            createdAt = (d["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            updatedAt = (d["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            version = (d["version"] as? Number)?.toLong() ?: 1L,
                            syncState = SyncState.SYNCED
                        ).toEntity()
                    }
                    if (entities.isNotEmpty()) expenseDao.upsertOtherExpenses(entities)
                }
            }

        // 9. Payments
        registrations += firestore.collection(FirestoreCollections.PAYMENTS)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    val entities = docs.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        Payment(
                            id = d["id"] as? String ?: doc.id,
                            messId = messId,
                            monthKey = d["monthKey"] as? String ?: return@mapNotNull null,
                            memberUid = d["memberUid"] as? String ?: return@mapNotNull null,
                            amount = (d["amount"] as? Number)?.toDouble() ?: 0.0,
                            paymentDateIso = d["paymentDateIso"] as? String ?: return@mapNotNull null,
                            paymentMethod = runCatching { PaymentMethod.valueOf(d["paymentMethod"] as? String ?: "CASH") }.getOrDefault(PaymentMethod.CASH),
                            reference = d["reference"] as? String ?: "",
                            notes = d["notes"] as? String ?: "",
                            recordedByUid = d["recordedByUid"] as? String ?: "",
                            createdAt = (d["createdAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            updatedAt = (d["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            version = (d["version"] as? Number)?.toLong() ?: 1L,
                            syncState = SyncState.SYNCED
                        ).toEntity()
                    }
                    if (entities.isNotEmpty()) paymentDao.upsertPayments(entities)
                }
            }

        // 10. Monthly Snapshots & Bills
        registrations += firestore.collection(FirestoreCollections.MONTHLY_SNAPSHOTS)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    docs.forEach { doc ->
                        val d = doc.data ?: return@forEach
                        val snapshot = MonthlySnapshot(
                            id = d["id"] as? String ?: doc.id,
                            messId = messId,
                            monthKey = d["monthKey"] as? String ?: return@forEach,
                            isClosed = d["isClosed"] as? Boolean ?: false,
                            totalMarketExpense = (d["totalMarketExpense"] as? Number)?.toDouble() ?: 0.0,
                            totalWeightedMeals = (d["totalWeightedMeals"] as? Number)?.toDouble() ?: 0.0,
                            appliedMealRate = (d["appliedMealRate"] as? Number)?.toDouble() ?: 0.0,
                            gasChargePerMember = (d["gasChargePerMember"] as? Number)?.toDouble() ?: 500.0,
                            totalOtherExpenses = (d["totalOtherExpenses"] as? Number)?.toDouble() ?: 0.0,
                            totalPayments = (d["totalPayments"] as? Number)?.toDouble() ?: 0.0,
                            closedByUid = d["closedByUid"] as? String,
                            closedAt = (d["closedAt"] as? Number)?.toLong(),
                            reopenedByUid = d["reopenedByUid"] as? String,
                            reopenedAt = (d["reopenedAt"] as? Number)?.toLong(),
                            adjustmentReason = d["adjustmentReason"] as? String,
                            version = (d["version"] as? Number)?.toLong() ?: 1L
                        )
                        billingDao.upsertSnapshot(snapshot.toEntity())
                    }
                }
            }

        registrations += firestore.collection(FirestoreCollections.MONTHLY_BILLS)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    val entities = docs.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        MonthlyBill(
                            id = d["id"] as? String ?: doc.id,
                            messId = messId,
                            monthKey = d["monthKey"] as? String ?: return@mapNotNull null,
                            memberUid = d["memberUid"] as? String ?: return@mapNotNull null,
                            memberName = d["memberName"] as? String ?: "",
                            weightedMeals = (d["weightedMeals"] as? Number)?.toDouble() ?: 0.0,
                            mealRate = (d["mealRate"] as? Number)?.toDouble() ?: 0.0,
                            mealCost = (d["mealCost"] as? Number)?.toDouble() ?: 0.0,
                            gasCharge = (d["gasCharge"] as? Number)?.toDouble() ?: 0.0,
                            rentCharge = (d["rentCharge"] as? Number)?.toDouble() ?: 0.0,
                            otherExpenseShare = (d["otherExpenseShare"] as? Number)?.toDouble() ?: 0.0,
                            totalCharges = (d["totalCharges"] as? Number)?.toDouble() ?: 0.0,
                            marketPayerCredit = (d["marketPayerCredit"] as? Number)?.toDouble() ?: 0.0,
                            paymentsTotal = (d["paymentsTotal"] as? Number)?.toDouble() ?: 0.0,
                            netPayable = (d["netPayable"] as? Number)?.toDouble() ?: 0.0,
                            remainingBalance = (d["remainingBalance"] as? Number)?.toDouble() ?: 0.0,
                            isClosedSnapshot = d["isClosedSnapshot"] as? Boolean ?: false,
                            generatedAt = (d["generatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                        ).toEntity()
                    }
                    if (entities.isNotEmpty()) billingDao.upsertBills(entities)
                }
            }

        // 11. Conversations & Private Messages
        registrations += firestore.collection(FirestoreCollections.CONVERSATIONS)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    val entities = docs.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        Conversation(
                            id = d["id"] as? String ?: doc.id,
                            messId = messId,
                            memberUid = d["memberUid"] as? String ?: return@mapNotNull null,
                            memberName = d["memberName"] as? String ?: "",
                            lastMessageText = d["lastMessageText"] as? String ?: "",
                            lastMessageAt = (d["lastMessageAt"] as? Number)?.toLong() ?: 0L,
                            unreadByAdminCount = (d["unreadByAdminCount"] as? Number)?.toInt() ?: 0,
                            unreadByMemberCount = (d["unreadByMemberCount"] as? Number)?.toInt() ?: 0,
                            updatedAt = (d["updatedAt"] as? Number)?.toLong() ?: System.currentTimeMillis()
                        ).toEntity()
                    }
                    if (entities.isNotEmpty()) messagingDao.upsertConversations(entities)
                }
            }

        registrations += firestore.collection(FirestoreCollections.MESSAGES)
            .whereEqualTo("messId", messId)
            .addSnapshotListener { snap, _ ->
                val docs = snap?.documents ?: return@addSnapshotListener
                scope.launch {
                    val entities = docs.mapNotNull { doc ->
                        val d = doc.data ?: return@mapNotNull null
                        ChatMessage(
                            id = d["id"] as? String ?: doc.id,
                            conversationId = d["conversationId"] as? String ?: return@mapNotNull null,
                            messId = messId,
                            senderUid = d["senderUid"] as? String ?: return@mapNotNull null,
                            senderName = d["senderName"] as? String ?: "",
                            senderRole = runCatching { MemberRole.valueOf(d["senderRole"] as? String ?: "MEMBER") }.getOrDefault(MemberRole.MEMBER),
                            text = d["text"] as? String ?: "",
                            sentAt = (d["sentAt"] as? Number)?.toLong() ?: System.currentTimeMillis(),
                            readAt = (d["readAt"] as? Number)?.toLong(),
                            isRead = d["isRead"] as? Boolean ?: false,
                            syncState = SyncState.SYNCED
                        ).toEntity()
                    }
                    if (entities.isNotEmpty()) messagingDao.upsertMessages(entities)
                }
            }
    }

    @Synchronized
    fun stopSync() {
        registrations.forEach { it.remove() }
        registrations.clear()
        activeMessId = null
    }
}
