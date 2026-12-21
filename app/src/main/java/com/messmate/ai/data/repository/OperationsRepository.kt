package com.messmate.ai.data.repository

import com.messmate.ai.data.local.dao.*
import com.messmate.ai.data.local.entity.toDomain
import com.messmate.ai.data.local.entity.toEntity
import com.messmate.ai.data.remote.SupabaseDataSource
import com.messmate.ai.data.remote.SupabaseTables
import com.messmate.ai.data.sync.SyncManager
import com.messmate.ai.domain.engine.AccountingEngine
import com.messmate.ai.domain.engine.MonthlyCalculationSummary
import com.messmate.ai.domain.engine.MonthlyClosingValidationResult
import com.messmate.ai.domain.model.*
import com.messmate.ai.util.NetworkUtils
import com.messmate.ai.util.OfflineNoticeBus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OperationsRepository @Inject constructor(
    private val attendanceDao: AttendanceDao,
    private val messDao: MessDao,
    private val mealRequestDao: MealRequestDao,
    private val marketDao: MarketDao,
    private val expenseDao: ExpenseDao,
    private val paymentDao: PaymentDao,
    private val billingDao: BillingDao,
    private val memberDao: MemberDao,
    private val auditDao: NotificationAndAuditDao,
    private val syncManager: SyncManager,
    private val supabaseDataSource: SupabaseDataSource,
    private val accountingEngine: AccountingEngine
) {
    fun observeMonthAttendance(messId: String, monthKey: String): Flow<List&lt;AttendanceRecord&gt;> =
        attendanceDao.observeMonthAttendance(messId, monthKey).map { it.map { e -> e.toDomain() } }

    fun observeDateAttendance(messId: String, dateIso: String): Flow<List<AttendanceRecord>> =
        attendanceDao.observeDateAttendance(messId, dateIso).map { it.map { e -> e.toDomain() } }

    fun observeMemberMonthAttendance(messId: String, memberUid: String, monthKey: String): Flow<List<AttendanceRecord>> =
        attendanceDao.observeMemberMonthAttendance(messId, memberUid, monthKey).map { it.map { e -> e.toDomain() } }

    fun observeAllMealRequests(messId: String): Flow<List<MealCancellationRequest>> =
        mealRequestDao.observeAllRequests(messId).map { it.map { e -> e.toDomain() } }

    fun observeMemberMealRequests(messId: String, memberUid: String): Flow<List<MealCancellationRequest>> =
        mealRequestDao.observeMemberRequests(messId, memberUid).map { it.map { e -> e.toDomain() } }

    fun observePendingRequestsCount(messId: String): Flow<Int> =
        mealRequestDao.observePendingCount(messId)

    fun observeMonthPurchases(messId: String, monthKey: String): Flow<List<MarketPurchase>> =
        marketDao.observeMonthPurchases(messId, monthKey).map { it.map { e -> e.toDomain() } }

    fun observeGasConfig(messId: String, monthKey: String): Flow<MonthlyGasConfig?> =
        expenseDao.observeGasConfig(messId, monthKey).map { it?.toDomain() }

    fun observeMonthRents(messId: String, monthKey: String): Flow<List<MemberRentConfig>> =
        expenseDao.observeMonthRents(messId, monthKey).map { it.map { e -> e.toDomain() } }

    fun observeMonthOtherExpenses(messId: String, monthKey: String): Flow<List<OtherExpense>> =
        expenseDao.observeMonthOtherExpenses(messId, monthKey).map { it.map { e -> e.toDomain() } }

    fun observeMonthPayments(messId: String, monthKey: String): Flow<List<Payment>> =
        paymentDao.observeMonthPayments(messId, monthKey).map { it.map { e -> e.toDomain() } }

    fun observeMemberPayments(messId: String, memberUid: String): Flow<List<Payment>> =
        paymentDao.observeMemberPayments(messId, memberUid).map { it.map { e -> e.toDomain() } }

    fun observeMonthSnapshot(messId: String, monthKey: String): Flow<MonthlySnapshot?> =
        billingDao.observeMonthSnapshot(messId, monthKey).map { it?.toDomain() }

    fun observeAllSnapshots(messId: String): Flow<List<MonthlySnapshot>> =
        billingDao.observeAllSnapshots(messId).map { it.map { e -> e.toDomain() } }

    fun observeLiveMonthlyCalculation(messId: String, monthKey: String): Flow<MonthlyCalculationSummary> {
        val part1 = combine(
            memberDao.observeAllMembers(messId).map { it.map { e -> e.toDomain() } },
            attendanceDao.observeMonthAttendance(messId, monthKey).map { it.map { e -> e.toDomain() } },
            marketDao.observeMonthPurchases(messId, monthKey).map { it.map { e -> e.toDomain() } },
            expenseDao.observeGasConfig(messId, monthKey).map { it?.toDomain() },
            expenseDao.observeMonthRents(messId, monthKey).map { it.map { e -> e.toDomain() } }
        ) { members, attendance, purchases, gas, rents ->
            listOf(members, attendance, purchases, gas, rents)
        }

        return combine(
            part1,
            expenseDao.observeMonthOtherExpenses(messId, monthKey).map { it.map { e -> e.toDomain() } },
            paymentDao.observeMonthPayments(messId, monthKey).map { it.map { e -> e.toDomain() } },
            billingDao.observeMonthSnapshot(messId, monthKey).map { it?.toDomain() },
            billingDao.observeMonthBills(messId, monthKey).map { it.map { e -> e.toDomain() } }
        ) { p1, otherExpenses, payments, snapshot, savedBills ->
            @Suppress("UNCHECKED_CAST")
            val members = p1[0] as List<Member>
            @Suppress("UNCHECKED_CAST")
            val attendance = p1[1] as List<AttendanceRecord>
            @Suppress("UNCHECKED_CAST")
            val purchases = p1[2] as List<MarketPurchase>
            val gas = p1[3] as MonthlyGasConfig?
            @Suppress("UNCHECKED_CAST")
            val rents = p1[4] as List<MemberRentConfig>

            if (snapshot?.isClosed == true && savedBills.isNotEmpty()) {
                MonthlyCalculationSummary(
                    monthKey = monthKey,
                    totalMarketExpense = snapshot.totalMarketExpense,
                    totalWeightedMeals = snapshot.totalWeightedMeals,
                    mealRate = snapshot.appliedMealRate,
                    gasChargePerMember = snapshot.gasChargePerMember,
                    totalOtherExpenses = snapshot.totalOtherExpenses,
                    totalPayments = snapshot.totalPayments,
                    bills = savedBills
                )
            } else {
                accountingEngine.calculateMonthlySummary(
                    messId = messId,
                    monthKey = monthKey,
                    members = members,
                    attendanceRecords = attendance,
                    marketPurchases = purchases,
                    gasConfig = gas,
                    rentConfigs = rents,
                    otherExpenses = otherExpenses,
                    payments = payments,
                    isClosedSnapshot = false
                )
            }
        }.distinctUntilChanged().flowOn(Dispatchers.Default)
    }

    suspend fun setAttendance(
        messId: String,
        actorUid: String,
        actorName: String,
        memberUid: String,
        memberName: String,
        dateIso: String,
        mealPeriod: MealPeriod,
        status: AttendanceStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            val monthKey = dateIso.take(7)
            ensureMonthOpen(messId, monthKey)
            val id = "${messId}_${memberUid}_${dateIso}_${mealPeriod.name}"
            val now = System.currentTimeMillis()
            val record = AttendanceRecord(
                id = id,
                messId = messId,
                memberUid = memberUid,
                dateIso = dateIso,
                mealPeriod = mealPeriod,
                status = status,
                updatedByUid = actorUid,
                updatedAt = now,
                version = now,
                syncState = SyncState.PENDING
            )
            attendanceDao.upsertAttendance(record.toEntity())
            syncManager.enqueueUpsert(
                messId, SupabaseTables.ATTENDANCE, id,
                mapOf(
                    "id" to id, "mess_id" to messId, "member_uid" to memberUid,
                    "date_iso" to dateIso, "meal_period" to mealPeriod.name,
                    "status" to status.name, "updated_by_uid" to actorUid,
                     "version" to now
                ),
                0L
            )
            logAudit(messId, actorUid, actorName, "ATTENDANCE", "ATTENDANCE", id, "$memberName ${mealPeriod.displayName} on $dateIso -> $status")
        }
    }

    suspend fun setGuestMeals(
        messId: String,
        actorUid: String,
        actorName: String,
        memberUid: String,
        memberName: String,
        dateIso: String,
        mealPeriod: MealPeriod,
        guestCount: Int
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            val monthKey = dateIso.take(7)
            ensureMonthOpen(messId, monthKey)
            val safeCount = guestCount.coerceIn(0, 10)
            val prefix = "${messId}_${memberUid}_${dateIso}_${mealPeriod.name}_GUEST_"
            val existingGuestIds = attendanceDao.getDateAttendanceOnce(messId, dateIso)
                .filter { it.id.startsWith(prefix) }
                .mapNotNull { it.id.removePrefix(prefix).toIntOrNull() }
            val maxIdx = maxOf(safeCount, existingGuestIds.maxOrNull() ?: 0)
            val now = System.currentTimeMillis()
            for (idx in 1..maxIdx) {
                val id = "$prefix$idx"
                val status = if (idx <= safeCount) AttendanceStatus.PRESENT else AttendanceStatus.ABSENT
                val record = AttendanceRecord(
                    id = id,
                    messId = messId,
                    memberUid = memberUid,
                    dateIso = dateIso,
                    mealPeriod = mealPeriod,
                    status = status,
                    updatedByUid = actorUid,
                    updatedAt = now + idx,
                    version = now + idx,
                    syncState = SyncState.PENDING
                )
                attendanceDao.upsertAttendance(record.toEntity())
                syncManager.enqueueUpsert(
                    messId, SupabaseTables.ATTENDANCE, id,
                    mapOf(
                        "id" to id, "mess_id" to messId, "member_uid" to memberUid,
                        "date_iso" to dateIso, "meal_period" to mealPeriod.name,
                        "status" to status.name, "updated_by_uid" to actorUid,
                        "version" to (now + idx)
                    ),
                    0L
                )
            }
            logAudit(messId, actorUid, actorName, "ATTENDANCE", "GUEST_MEAL", "${prefix}$safeCount", "$memberName guest ${mealPeriod.displayName} on $dateIso -> $safeCount")
        }
    }

    suspend fun copyYesterdayAttendance(
        messId: String,
        actorUid: String,
        actorName: String,
        targetDateIso: String
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            val monthKey = targetDateIso.take(7)
            ensureMonthOpen(messId, monthKey)
            val yesterdayIso = java.time.LocalDate.parse(targetDateIso).minusDays(1).toString()
            val yesterdayRecords = attendanceDao.getDateAttendanceOnce(messId, yesterdayIso)
                .filter { !it.id.contains("_GUEST_") && (it.status == AttendanceStatus.PRESENT.name || it.status == AttendanceStatus.ABSENT.name) }
            var copiedCount = 0
            yesterdayRecords.forEach { prev ->
                val period = runCatching { MealPeriod.valueOf(prev.mealPeriod) }.getOrNull() ?: return@forEach
                val st = runCatching { AttendanceStatus.valueOf(prev.status) }.getOrNull() ?: return@forEach
                val member = memberDao.getMember(messId, prev.memberUid)
                if (member != null && member.status != MembershipStatus.ACTIVE.name) return@forEach
                val memberName = member?.fullName ?: prev.memberUid
                setAttendance(
                    messId = messId,
                    actorUid = actorUid,
                    actorName = actorName,
                    memberUid = prev.memberUid,
                    memberName = memberName,
                    dateIso = targetDateIso,
                    mealPeriod = period,
                    status = st
                ).getOrThrow()
                copiedCount++
            }
            copiedCount
        }
    }

    suspend fun submitMealCancellationRequest(
        messId: String,
        memberUid: String,
        memberName: String,
        dateIso: String,
        mealPeriod: MealPeriod,
        reason: String
    ): Result<MealCancellationRequest> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            ensureMonthOpen(messId, dateIso.take(7))
            val existingPending = mealRequestDao.observeMemberRequests(messId, memberUid).firstOrNull()
                ?.any {
                    it.dateIso == dateIso &&
                        it.mealPeriod == mealPeriod.name &&
                        it.status == CancellationRequestStatus.PENDING.name
                } == true
            if (existingPending) {
                error("A pending meal cancellation request already exists for ${mealPeriod.displayName} on $dateIso.")
            }
            val now = System.currentTimeMillis()
            val req = MealCancellationRequest(
                id = UUID.randomUUID().toString(),
                messId = messId,
                memberUid = memberUid,
                memberName = memberName,
                dateIso = dateIso,
                mealPeriod = mealPeriod,
                reason = reason.trim().ifBlank { "Meal cancellation requested" },
                status = CancellationRequestStatus.PENDING,
                createdAt = now,
                updatedAt = now,
                version = 1L,
                syncState = SyncState.PENDING
            )
            mealRequestDao.upsertRequest(req.toEntity())
            syncManager.enqueueUpsert(
                messId, SupabaseTables.MEAL_REQUESTS, req.id,
                mapOf(
                    "id" to req.id, "mess_id" to messId, "member_uid" to memberUid,
                    "member_name" to memberName, "date_iso" to dateIso,
                    "meal_period" to mealPeriod.name, "reason" to req.reason,
                    "status" to req.status.name,
                     "version" to 1L
                ),
                0L
            )
            val adminUid = messDao.getMess(messId)?.currentAdminUid.orEmpty()
            if (adminUid.isNotBlank() && adminUid != memberUid) {
                supabaseDataSource.sendWebPush(
                    adminUid,
                    messId,
                    "New Meal Off Request",
                    "$memberName: ${mealPeriod.displayName} on $dateIso"
                )
            }
            req
        }
    }

    suspend fun reviewMealCancellationRequest(
        request: MealCancellationRequest,
        adminUid: String,
        adminName: String,
        decision: CancellationRequestStatus
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            require(decision == CancellationRequestStatus.APPROVED || decision == CancellationRequestStatus.REJECTED || decision == CancellationRequestStatus.CANCELLED)
            if (request.status != CancellationRequestStatus.PENDING) {
                error("This request has already been ${request.status.name.lowercase()}.")
            }
            ensureMonthOpen(request.messId, request.monthKey)
            val now = System.currentTimeMillis()
            val updated = request.copy(
                status = decision,
                reviewedByUid = adminUid,
                reviewedAt = now,
                updatedAt = now,
                version = request.version + 1,
                syncState = SyncState.PENDING
            )
            mealRequestDao.upsertRequest(updated.toEntity())
            syncManager.enqueueUpsert(
                request.messId, SupabaseTables.MEAL_REQUESTS, request.id,
                mapOf(
                    "id" to request.id,
                    "mess_id" to request.messId,
                    "member_uid" to request.memberUid,
                    "member_name" to request.memberName,
                    "date_iso" to request.dateIso,
                    "meal_period" to request.mealPeriod.name,
                    "reason" to request.reason,
                    "status" to decision.name,
                    "reviewed_by_uid" to adminUid,
                    "version" to updated.version
                ),
                request.version
            )
            // Only after Admin approval can the corresponding attendance be changed to ABSENT
            if (decision == CancellationRequestStatus.APPROVED) {
                setAttendance(
                    messId = request.messId,
                    actorUid = adminUid,
                    actorName = adminName,
                    memberUid = request.memberUid,
                    memberName = request.memberName,
                    dateIso = request.dateIso,
                    mealPeriod = request.mealPeriod,
                    status = AttendanceStatus.ABSENT
                ).getOrThrow()
            }
            if (request.memberUid != adminUid) {
                supabaseDataSource.sendWebPush(
                    request.memberUid,
                    request.messId,
                    "Meal Request ${decision.name}",
                    "${request.mealPeriod.displayName} on ${request.dateIso}"
                )
            }
            logAudit(
                request.messId, adminUid, adminName, "MEAL_REQUEST_$decision",
                "MEAL_REQUEST", request.id,
                "${decision.name} meal cancellation for ${request.memberName} (${request.dateIso} ${request.mealPeriod.displayName})"
            )
        }
    }

    suspend fun saveMarketPurchase(
        messId: String,
        actorUid: String,
        actorName: String,
        existingId: String?,
        purchaseDateIso: String,
        itemName: String,
        quantity: Double,
        unit: String,
        unitPrice: Double,
        paidByUid: String,
        notes: String
    ): Result<MarketPurchase> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            require(itemName.isNotBlank()) { "Item name is required." }
            require(paidByUid.isNotBlank()) { "Payer is required." }
            val monthKey = purchaseDateIso.take(7)
            ensureMonthOpen(messId, monthKey)
            val totalPrice = accountingEngine.calculateItemTotal(quantity, unitPrice)
            val now = System.currentTimeMillis()
            val id = existingId ?: UUID.randomUUID().toString()
            val purchase = MarketPurchase(
                id = id,
                messId = messId,
                monthKey = monthKey,
                purchaseDateIso = purchaseDateIso,
                itemName = itemName.trim(),
                quantity = quantity,
                unit = unit.trim().ifBlank { "pcs" },
                unitPrice = accountingEngine.roundMoneyDouble(unitPrice),
                totalPrice = totalPrice,
                paidByUid = paidByUid,
                notes = notes.trim(),
                createdByUid = actorUid,
                createdAt = now,
                updatedAt = now,
                version = now,
                syncState = SyncState.PENDING
            )
            marketDao.upsertPurchase(purchase.toEntity())
            syncManager.enqueueUpsert(
                messId, SupabaseTables.MARKET_PURCHASES, id,
                mapOf(
                    "id" to id, "mess_id" to messId, "month_key" to monthKey,
                    "purchase_date_iso" to purchaseDateIso, "item_name" to purchase.itemName,
                    "quantity" to purchase.quantity, "unit" to purchase.unit,
                    "unit_price" to purchase.unitPrice, "total_price" to purchase.totalPrice,
                    "paid_by_uid" to paidByUid, "notes" to purchase.notes,
                    "created_by_uid" to actorUid,
                     "version" to now
                ),
                0L
            )
            logAudit(messId, actorUid, actorName, "MARKET_UPSERT", "MARKET", id, "${purchase.itemName} (${purchase.quantity} ${purchase.unit}) = ৳${purchase.totalPrice}")
            purchase
        }
    }

    suspend fun deleteMarketPurchase(messId: String, actorUid: String, actorName: String, purchase: MarketPurchase): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
                ensureMonthOpen(messId, purchase.monthKey)
                marketDao.deletePurchaseById(purchase.id)
                syncManager.enqueueDelete(messId, SupabaseTables.MARKET_PURCHASES, purchase.id)
                logAudit(messId, actorUid, actorName, "MARKET_DELETE", "MARKET", purchase.id, "Deleted market item ${purchase.itemName}")
            }
        }

    suspend fun setMonthlyGasCharge(
        messId: String,
        monthKey: String,
        adminUid: String,
        adminName: String,
        amount: Double
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            require(amount >= 0.0) { "Gas charge cannot be negative." }
            ensureMonthOpen(messId, monthKey)
            val now = System.currentTimeMillis()
            val id = "${messId}_${monthKey}_gas"
            val config = MonthlyGasConfig(
                id = id,
                messId = messId,
                monthKey = monthKey,
                gasChargePerMember = accountingEngine.roundMoneyDouble(amount),
                updatedByUid = adminUid,
                updatedAt = now,
                version = now,
                syncState = SyncState.PENDING
            )
            expenseDao.upsertGasConfig(config.toEntity())
            syncManager.enqueueUpsert(
                messId, SupabaseTables.GAS_CONFIGS, id,
                mapOf(
                    "id" to id, "mess_id" to messId, "month_key" to monthKey,
                    "gas_charge_per_member" to config.gasChargePerMember,
                    "updated_by_uid" to adminUid,  "version" to now
                ),
                0L
            )
            logAudit(messId, adminUid, adminName, "GAS_UPDATE", "GAS", id, "Updated $monthKey gas charge to ৳${config.gasChargePerMember}")
        }
    }

    suspend fun setMemberRent(
        messId: String,
        monthKey: String,
        memberUid: String,
        memberName: String,
        adminUid: String,
        adminName: String,
        rentAmount: Double,
        notes: String = ""
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            require(rentAmount >= 0.0) { "Rent cannot be negative." }
            ensureMonthOpen(messId, monthKey)
            val now = System.currentTimeMillis()
            val id = "${messId}_${monthKey}_$memberUid"
            val config = MemberRentConfig(
                id = id,
                messId = messId,
                monthKey = monthKey,
                memberUid = memberUid,
                rentAmount = accountingEngine.roundMoneyDouble(rentAmount),
                notes = notes.trim(),
                updatedByUid = adminUid,
                updatedAt = now,
                version = now,
                syncState = SyncState.PENDING
            )
            expenseDao.upsertRentConfig(config.toEntity())
            syncManager.enqueueUpsert(
                messId, SupabaseTables.RENT_CONFIGS, id,
                mapOf(
                    "id" to id, "mess_id" to messId, "month_key" to monthKey,
                    "member_uid" to memberUid, "rent_amount" to config.rentAmount,
                    "notes" to config.notes, "updated_by_uid" to adminUid,
                     "version" to now
                ),
                0L
            )
            logAudit(messId, adminUid, adminName, "RENT_UPDATE", "RENT", id, "Set $monthKey rent for $memberName to ৳${config.rentAmount}")
        }
    }

    suspend fun saveOtherExpense(
        messId: String,
        actorUid: String,
        actorName: String,
        existingId: String?,
        expenseName: String,
        amount: Double,
        dateIso: String,
        sharingMethod: ExpenseSharingMethod,
        assignedMemberUids: List<String>,
        customShares: Map<String, Double>,
        notes: String
    ): Result<OtherExpense> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            require(expenseName.isNotBlank()) { "Expense name is required." }
            val monthKey = dateIso.take(7)
            ensureMonthOpen(messId, monthKey)
            val now = System.currentTimeMillis()
            val id = existingId ?: UUID.randomUUID().toString()
            val expense = OtherExpense(
                id = id,
                messId = messId,
                monthKey = monthKey,
                expenseName = expenseName.trim(),
                amount = accountingEngine.roundMoneyDouble(amount),
                dateIso = dateIso,
                sharingMethod = sharingMethod,
                assignedMemberUids = assignedMemberUids.distinct(),
                customShares = customShares,
                notes = notes.trim(),
                createdByUid = actorUid,
                createdAt = now,
                updatedAt = now,
                version = now,
                syncState = SyncState.PENDING
            )
            // Validate allocation before persisting
            accountingEngine.allocateExpenseShares(expense)
            expenseDao.upsertOtherExpense(expense.toEntity())
            syncManager.enqueueUpsert(
                messId, SupabaseTables.EXPENSES, id,
                mapOf(
                    "id" to id, "mess_id" to messId, "month_key" to monthKey,
                    "expense_name" to expense.expenseName, "amount" to expense.amount,
                    "date_iso" to dateIso, "sharing_method" to sharingMethod.name,
                    "assigned_member_uids" to expense.assignedMemberUids,
                    "custom_shares" to expense.customShares, "notes" to expense.notes,
                    "created_by_uid" to actorUid,
                     "version" to now
                ),
                0L
            )
            logAudit(messId, actorUid, actorName, "EXPENSE_UPSERT", "EXPENSE", id, "${expense.expenseName}: ৳${expense.amount} ($sharingMethod)")
            expense
        }
    }

    suspend fun savePayment(
        messId: String,
        actorUid: String,
        actorName: String,
        existingId: String?,
        memberUid: String,
        memberName: String,
        amount: Double,
        paymentDateIso: String,
        paymentMethod: PaymentMethod,
        reference: String,
        notes: String
    ): Result<Payment> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            require(amount > 0.0) { "Payment amount must be greater than zero." }
            val monthKey = paymentDateIso.take(7)
            ensureMonthOpen(messId, monthKey)
            val now = System.currentTimeMillis()
            val id = existingId ?: UUID.randomUUID().toString()
            val payment = Payment(
                id = id,
                messId = messId,
                monthKey = monthKey,
                memberUid = memberUid,
                amount = accountingEngine.roundMoneyDouble(amount),
                paymentDateIso = paymentDateIso,
                paymentMethod = paymentMethod,
                reference = reference.trim(),
                notes = notes.trim(),
                recordedByUid = actorUid,
                createdAt = now,
                updatedAt = now,
                version = now,
                syncState = SyncState.PENDING
            )
            paymentDao.upsertPayment(payment.toEntity())
            syncManager.enqueueUpsert(
                messId, SupabaseTables.PAYMENTS, id,
                mapOf(
                    "id" to id, "mess_id" to messId, "month_key" to monthKey,
                    "member_uid" to memberUid, "amount" to payment.amount,
                    "payment_date_iso" to paymentDateIso, "payment_method" to paymentMethod.name,
                    "reference" to payment.reference, "notes" to payment.notes,
                    "recorded_by_uid" to actorUid,
                     "version" to now
                ),
                0L
            )
            logAudit(messId, actorUid, actorName, "PAYMENT_RECORDED", "PAYMENT", id, "Recorded ৳${payment.amount} payment for $memberName")
            payment
        }
    }

    suspend fun validateMonthClosing(messId: String, monthKey: String): MonthlyClosingValidationResult =
        withContext(Dispatchers.IO) {
            val snapshot = billingDao.observeMonthSnapshot(messId, monthKey).first()?.toDomain()
            val requests = mealRequestDao.observeAllRequests(messId).first().map { it.toDomain() }
            val attendance = attendanceDao.observeMonthAttendance(messId, monthKey).first().map { it.toDomain() }
            val purchases = marketDao.observeMonthPurchases(messId, monthKey).first().map { it.toDomain() }
            val expenses = expenseDao.observeMonthOtherExpenses(messId, monthKey).first().map { it.toDomain() }
            val payments = paymentDao.observeMonthPayments(messId, monthKey).first().map { it.toDomain() }

            accountingEngine.validateMonthlyClosing(
                monthKey = monthKey,
                existingSnapshot = snapshot,
                cancellationRequests = requests,
                attendanceRecords = attendance,
                marketPurchases = purchases,
                otherExpenses = expenses,
                payments = payments
            )
        }

    suspend fun closeMonth(messId: String, monthKey: String, adminUid: String, adminName: String): Result<MonthlySnapshot> =
        withContext(Dispatchers.IO) {
            runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
                val validation = validateMonthClosing(messId, monthKey)
                require(validation.canClose) { validation.blockers.joinToString("\n") }

                val summary = observeLiveMonthlyCalculation(messId, monthKey).first()
                val now = System.currentTimeMillis()
                val frozenBills = summary.bills.map { it.copy(isClosedSnapshot = true, generatedAt = now) }
                val snapshotId = "${messId}_$monthKey"
                val existing = billingDao.observeMonthSnapshot(messId, monthKey).first()?.toDomain()
                val snapshot = MonthlySnapshot(
                    id = snapshotId,
                    messId = messId,
                    monthKey = monthKey,
                    isClosed = true,
                    totalMarketExpense = summary.totalMarketExpense,
                    totalWeightedMeals = summary.totalWeightedMeals,
                    appliedMealRate = summary.mealRate,
                    gasChargePerMember = summary.gasChargePerMember,
                    totalOtherExpenses = summary.totalOtherExpenses,
                    totalPayments = summary.totalPayments,
                    closedByUid = adminUid,
                    closedAt = now,
                    version = (existing?.version ?: 0L) + 1L
                )

                billingDao.upsertBills(frozenBills.map { it.toEntity() })
                billingDao.upsertSnapshot(snapshot.toEntity())

                syncManager.enqueueUpsert(
                    messId, SupabaseTables.MONTHLY_SNAPSHOTS, snapshotId,
                    mapOf(
                        "id" to snapshotId, "mess_id" to messId, "month_key" to monthKey,
                        "is_closed" to true, "total_market_expense" to snapshot.totalMarketExpense,
                        "total_weighted_meals" to snapshot.totalWeightedMeals,
                        "applied_meal_rate" to snapshot.appliedMealRate,
                        "gas_charge_per_member" to snapshot.gasChargePerMember,
                        "total_other_expenses" to snapshot.totalOtherExpenses,
                        "total_payments" to snapshot.totalPayments,
                        "closed_by_uid" to adminUid,  "version" to snapshot.version
                    ),
                    existing?.version ?: 0L
                )
                for (bill in frozenBills) {
                    syncManager.enqueueUpsert(
                        messId, SupabaseTables.MONTHLY_BILLS, bill.id,
                        mapOf(
                            "id" to bill.id, "mess_id" to messId, "month_key" to monthKey,
                            "member_uid" to bill.memberUid, "member_name" to bill.memberName,
                            "weighted_meals" to bill.weightedMeals, "meal_rate" to bill.mealRate,
                            "meal_cost" to bill.mealCost, "gas_charge" to bill.gasCharge,
                            "rent_charge" to bill.rentCharge, "other_expense_share" to bill.otherExpenseShare,
                            "total_charges" to bill.totalCharges, "market_payer_credit" to bill.marketPayerCredit,
                            "payments_total" to bill.paymentsTotal, "net_payable" to bill.netPayable,
                            "remaining_balance" to bill.remainingBalance, "is_closed_snapshot" to true,

                        ),
                        0L
                    )
                }
                logAudit(messId, adminUid, adminName, "MONTH_CLOSED", "SNAPSHOT", snapshotId, "Closed month $monthKey (Meal Rate ৳${snapshot.appliedMealRate})")
                snapshot
            }
        }

    suspend fun reopenMonth(
        messId: String,
        monthKey: String,
        adminUid: String,
        adminName: String,
        reason: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (!OfflineNoticeBus.requireOnline()) error(NetworkUtils.offlineActionMessage(OfflineNoticeBus.isBangla))
            require(reason.isNotBlank()) { "Adjustment reason is required to reopen a closed month." }
            val existing = billingDao.observeMonthSnapshot(messId, monthKey).first()?.toDomain()
                ?: error("Snapshot not found for $monthKey.")
            val now = System.currentTimeMillis()
            val updated = existing.copy(
                isClosed = false,
                reopenedByUid = adminUid,
                reopenedAt = now,
                adjustmentReason = reason.trim(),
                version = existing.version + 1
            )
            billingDao.upsertSnapshot(updated.toEntity())
            syncManager.enqueueUpsert(
                messId, SupabaseTables.MONTHLY_SNAPSHOTS, existing.id,
                mapOf(
                    "id" to existing.id,
                    "mess_id" to messId,
                    "month_key" to monthKey,
                    "is_closed" to false,
                    "total_market_expense" to existing.totalMarketExpense,
                    "total_weighted_meals" to existing.totalWeightedMeals,
                    "applied_meal_rate" to existing.appliedMealRate,
                    "gas_charge_per_member" to existing.gasChargePerMember,
                    "total_other_expenses" to existing.totalOtherExpenses,
                    "total_payments" to existing.totalPayments,
                    "reopened_by_uid" to adminUid,
                    "adjustment_reason" to updated.adjustmentReason,
                    "version" to updated.version
                ),
                existing.version
            )
            logAudit(messId, adminUid, adminName, "MONTH_REOPENED", "SNAPSHOT", existing.id, "Reopened $monthKey: ${reason.trim()}")
        }
    }

    private suspend fun ensureMonthOpen(messId: String, monthKey: String) {
        val realCurrent = java.time.YearMonth.now()
        val target = runCatching { java.time.YearMonth.parse(monthKey) }.getOrNull()
        require(target == realCurrent) {
            "Only the current month ($realCurrent) can be edited. Past months are read-only archives and future months are locked."
        }
        val snapshot = billingDao.observeMonthSnapshot(messId, monthKey).first()?.toDomain()
        require(snapshot?.isClosed != true) {
            "Month $monthKey is closed and frozen. Reopen it from Monthly Bills before making edits."
        }
    }

    private suspend fun logAudit(
        messId: String,
        actorUid: String,
        actorName: String,
        actionType: String,
        entityType: String,
        entityId: String,
        summary: String
    ) {
        val log = AuditLog(
            id = UUID.randomUUID().toString(),
            messId = messId,
            actorUid = actorUid,
            actorName = actorName,
            actionType = actionType,
            entityType = entityType,
            entityId = entityId,
            summary = summary
        )
        auditDao.upsertAuditLog(log.toEntity())
    }
}

