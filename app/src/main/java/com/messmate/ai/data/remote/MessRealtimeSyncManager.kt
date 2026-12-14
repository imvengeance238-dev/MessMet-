package com.messmate.ai.data.remote

import com.messmate.ai.data.local.dao.*
import com.messmate.ai.data.local.entity.*
import com.messmate.ai.domain.model.*
import com.messmate.ai.util.NotificationHelper
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.realtime.PostgresAction
import io.github.jan.supabase.realtime.RealtimeChannel
import io.github.jan.supabase.realtime.channel
import io.github.jan.supabase.realtime.postgresChangeFlow
import io.github.jan.supabase.realtime.realtime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.serialization.json.*
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps local Room database synchronized in real time with Supabase Postgres
 * across devices and triggers local notifications for new messages & meal requests.
 */
@Singleton
class MessRealtimeSyncManager @Inject constructor(
    private val supabase: SupabaseClient,
    private val supabaseDataSource: SupabaseDataSource,
    private val messDao: MessDao,
    private val memberDao: MemberDao,
    private val attendanceDao: AttendanceDao,
    private val mealRequestDao: MealRequestDao,
    private val marketDao: MarketDao,
    private val expenseDao: ExpenseDao,
    private val paymentDao: PaymentDao,
    private val billingDao: BillingDao,
    private val messagingDao: MessagingDao,
    private val notificationAndAuditDao: NotificationAndAuditDao,
    private val notificationHelper: NotificationHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var activeMessId: String? = null
    private var activeChannel: RealtimeChannel? = null
    private var syncJob: Job? = null
    private var listenerJob: Job? = null
    private var pollJob: Job? = null
    private var seededInitialIds = false
    private val seenMessageIds = mutableSetOf&lt;String&gt;()
    private val seenPendingRequestIds = mutableSetOf&lt;String&gt;()
    private val seenBazarReminderIds = mutableSetOf&lt;String&gt;()

    @Volatile private var currentUserUid: String? = null
    @Volatile private var currentAdminUid: String? = null
    @Volatile private var notificationsEnabled: Boolean = true

    fun updateUserContext(uid: String?, adminUid: String?, notificationsEnabled: Boolean) {
        this.currentUserUid = uid
        this.currentAdminUid = adminUid
        this.notificationsEnabled = notificationsEnabled
    }

    @Synchronized
    fun startSync(messId: String) {
        if (activeMessId == messId && (activeChannel != null || syncJob?.isActive == true || pollJob?.isActive == true)) return
        stopSync()
        activeMessId = messId
        seededInitialIds = false
        seenMessageIds.clear()
        seenPendingRequestIds.clear()
        seenBazarReminderIds.clear()

        syncJob = scope.launch {
            pullAllMessData(messId)
            subscribeRealtime(messId)
        }
        pollJob = scope.launch {
            while (isActive && activeMessId == messId) {
                delay(15_000)
                if (activeMessId == messId) {
                    pullAllMessData(messId)
                }
            }
        }
    }

    suspend fun refreshNow() {
        val id = activeMessId ?: return
        pullAllMessData(id)
    }

    private suspend fun pullAllMessData(messId: String) {
        runCatching {
            supabaseDataSource.getByColumn(SupabaseTables.MESSES, "id", messId).firstOrNull()?.let { d ->
                val adminUid = d.str("current_admin_uid")
                currentAdminUid = adminUid
                messDao.upsertMess(
                    Mess(
                        id = d.str("id").ifBlank { messId },
                        name = d.str("name").ifBlank { "Mess" },
                        currentAdminUid = adminUid,
                        inviteCode = d.str("invite_code")
                    ).toEntity()
                )
            }

            val members = supabaseDataSource.getByColumn(SupabaseTables.MEMBERS, "mess_id", messId).mapNotNull { d ->
                val uid = d.str("uid").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                Member(
                    uid = uid,
                    messId = messId,
                    fullName = d.str("full_name"),
                    email = d.str("email"),
                    phoneNumber = d.str("phone_number"),
                    photoUrl = d.optStr("photo_url"),
                    role = runCatching { MemberRole.valueOf(d.str("role")) }.getOrDefault(MemberRole.MEMBER),
                    status = runCatching { MembershipStatus.valueOf(d.str("status")) }.getOrDefault(MembershipStatus.ACTIVE),
                    syncState = SyncState.SYNCED
                ).toEntity()
            }
            if (members.isNotEmpty()) memberDao.upsertMembers(members)

            val attendance = supabaseDataSource.getByColumn(SupabaseTables.ATTENDANCE, "mess_id", messId).mapNotNull { d ->
                AttendanceRecord(
                    id = d.str("id"),
                    messId = messId,
                    memberUid = d.str("member_uid"),
                    dateIso = d.str("date_iso"),
                    mealPeriod = runCatching { MealPeriod.valueOf(d.str("meal_period")) }.getOrNull() ?: return@mapNotNull null,
                    status = runCatching { AttendanceStatus.valueOf(d.str("status")) }.getOrDefault(AttendanceStatus.NOT_RECORDED),
                    updatedByUid = d.str("updated_by_uid"),
                    syncState = SyncState.SYNCED
                ).toEntity()
            }
            if (attendance.isNotEmpty()) attendanceDao.upsertAttendanceList(attendance)

            val reqs = supabaseDataSource.getByColumn(SupabaseTables.MEAL_REQUESTS, "mess_id", messId).mapNotNull { d ->
                MealCancellationRequest(
                    id = d.str("id"),
                    messId = messId,
                    memberUid = d.str("member_uid"),
                    memberName = d.str("member_name"),
                    dateIso = d.str("date_iso"),
                    mealPeriod = runCatching { MealPeriod.valueOf(d.str("meal_period")) }.getOrNull() ?: return@mapNotNull null,
                    reason = d.str("reason"),
                    status = runCatching { CancellationRequestStatus.valueOf(d.str("status")) }.getOrDefault(CancellationRequestStatus.PENDING),
                    reviewedByUid = d.optStr("reviewed_by_uid"),
                    syncState = SyncState.SYNCED
                ).toEntity()
            }
            if (reqs.isNotEmpty()) {
                mealRequestDao.upsertRequests(reqs)
                val myUid = currentUserUid
                val isAdmin = myUid != null && myUid == currentAdminUid
                reqs.forEach { r ->
                    if (!seededInitialIds) {
                        seenPendingRequestIds.add(r.id)
                    } else if (r.status == CancellationRequestStatus.PENDING.name && seenPendingRequestIds.add(r.id)) {
                        if (notificationsEnabled && isAdmin && r.memberUid != myUid) {
                            notificationHelper.showNotification(
                                r.id.hashCode(),
                                "New Meal Off Request",
                                "${r.memberName}: ${r.mealPeriod} on ${r.dateIso}"
                            )
                        }
                    }
                }
            }

            val purchases = supabaseDataSource.getByColumn(SupabaseTables.MARKET_PURCHASES, "mess_id", messId).map { d ->
                MarketPurchase(
                    id = d.str("id"),
                    messId = messId,
                    monthKey = d.str("month_key"),
                    purchaseDateIso = d.str("purchase_date_iso"),
                    itemName = d.str("item_name"),
                    quantity = d.dbl("quantity"),
                    unit = d.str("unit").ifBlank { "pcs" },
                    unitPrice = d.dbl("unit_price"),
                    totalPrice = d.dbl("total_price"),
                    paidByUid = d.str("paid_by_uid").ifBlank { "MESS_FUND" },
                    notes = d.str("notes"),
                    createdByUid = d.str("created_by_uid"),
                    syncState = SyncState.SYNCED
                ).toEntity()
            }
            if (purchases.isNotEmpty()) marketDao.upsertPurchases(purchases)

            supabaseDataSource.getByColumn(SupabaseTables.GAS_CONFIGS, "mess_id", messId).forEach { d ->
                expenseDao.upsertGasConfig(
                    MonthlyGasConfig(
                        id = d.str("id"),
                        messId = messId,
                        monthKey = d.str("month_key"),
                        gasChargePerMember = d.dbl("gas_charge_per_member", 500.0),
                        updatedByUid = d.str("updated_by_uid"),
                        syncState = SyncState.SYNCED
                    ).toEntity()
                )
            }

            val rents = supabaseDataSource.getByColumn(SupabaseTables.RENT_CONFIGS, "mess_id", messId).map { d ->
                MemberRentConfig(
                    id = d.str("id"),
                    messId = messId,
                    monthKey = d.str("month_key"),
                    memberUid = d.str("member_uid"),
                    rentAmount = d.dbl("rent_amount"),
                    notes = d.str("notes"),
                    updatedByUid = d.str("updated_by_uid"),
                    syncState = SyncState.SYNCED
                ).toEntity()
            }
            if (rents.isNotEmpty()) expenseDao.upsertRentConfigs(rents)

            val payments = supabaseDataSource.getByColumn(SupabaseTables.PAYMENTS, "mess_id", messId).map { d ->
                Payment(
                    id = d.str("id"),
                    messId = messId,
                    monthKey = d.str("month_key"),
                    memberUid = d.str("member_uid"),
                    amount = d.dbl("amount"),
                    paymentDateIso = d.str("payment_date_iso"),
                    paymentMethod = runCatching { PaymentMethod.valueOf(d.str("payment_method")) }.getOrDefault(PaymentMethod.CASH),
                    reference = d.str("reference"),
                    notes = d.str("notes"),
                    recordedByUid = d.str("recorded_by_uid"),
                    syncState = SyncState.SYNCED
                ).toEntity()
            }
            if (payments.isNotEmpty()) paymentDao.upsertPayments(payments)

            val convs = supabaseDataSource.getByColumn(SupabaseTables.CONVERSATIONS, "mess_id", messId).map { d ->
                Conversation(
                    id = d.str("id"),
                    messId = messId,
                    memberUid = d.str("member_uid"),
                    memberName = d.str("member_name"),
                    lastMessageText = d.str("last_message_text")
                ).toEntity()
            }
            if (convs.isNotEmpty()) messagingDao.upsertConversations(convs)

            val locallyReadIds = messagingDao.getReadMessageIds(messId).toHashSet()
            val msgs = supabaseDataSource.getByColumn(SupabaseTables.MESSAGES, "mess_id", messId).map { d ->
                val msgId = d.str("id")
                val remoteRead = d["is_read"]?.jsonPrimitive?.booleanOrNull ?: false
                ChatMessage(
                    id = msgId,
                    conversationId = d.str("conversation_id"),
                    messId = messId,
                    senderUid = d.str("sender_uid"),
                    senderName = d.str("sender_name"),
                    senderRole = runCatching { MemberRole.valueOf(d.str("sender_role")) }.getOrDefault(MemberRole.MEMBER),
                    text = d.str("text"),
                    isRead = remoteRead || locallyReadIds.contains(msgId),
                    syncState = SyncState.SYNCED
                ).toEntity()
            }
            if (msgs.isNotEmpty()) {
                messagingDao.upsertMessages(msgs)
                val myUid = currentUserUid
                val isAdmin = myUid != null && myUid == currentAdminUid
                msgs.forEach { m ->
                    if (!seededInitialIds) {
                        seenMessageIds.add(m.id)
                    } else if (seenMessageIds.add(m.id)) {
                        val threadMemberUid = m.conversationId.removePrefix("${messId}_")
                        if (notificationsEnabled && myUid != null && m.senderUid != myUid && (isAdmin || threadMemberUid == myUid)) {
                            notificationHelper.showChatNotification(
                                id = m.id.hashCode(),
                                senderName = m.senderName,
                                messageText = m.text,
                                messId = messId,
                                conversationId = m.conversationId
                            )
                        }
                    }
                }
            }
            val auditRows = supabaseDataSource.getByColumn(SupabaseTables.AUDIT_LOGS, "mess_id", messId).mapNotNull { d ->
                val id = d.str("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val createdAtStr = d.optStr("created_at").orEmpty()
                val ts = runCatching { java.time.Instant.parse(createdAtStr).toEpochMilli() }.getOrElse { System.currentTimeMillis() }
                AuditLogEntity(
                    id = id,
                    messId = messId,
                    actorUid = d.str("actor_uid"),
                    actorName = d.str("actor_name"),
                    actionType = d.str("action_type"),
                    entityType = d.str("entity_type"),
                    entityId = d.str("entity_id"),
                    summary = d.str("summary"),
                    timestamp = ts
                )
            }
            if (auditRows.isNotEmpty()) {
                auditRows.forEach { notificationAndAuditDao.upsertAuditLog(it) }
                val myUid = currentUserUid
                auditRows.filter { it.actionType == "BAZAR_REMINDER" }.forEach { log ->
                    if (!seededInitialIds) {
                        seenBazarReminderIds.add(log.id)
                    } else if (seenBazarReminderIds.add(log.id)) {
                        if (notificationsEnabled && myUid != null && log.entityId == myUid) {
                            notificationHelper.showNotification(
                                log.id.hashCode(),
                                "আজকের বাজারের পালা",
                                log.summary,
                                isReminder = true
                            )
                        }
                    }
                }
            }

            seededInitialIds = true
        }
    }

    private suspend fun subscribeRealtime(messId: String) {
        runCatching {
            val ch = supabase.realtime.channel("mess_sync_$messId")

            val changeFlow = ch.postgresChangeFlow<PostgresAction>(schema = "public")
            listenerJob = changeFlow.onEach { action ->
                when (action) {
                    is PostgresAction.Insert -> {
                        val record = action.record
                        // Supabase 3.0.2 no longer exposes the table on PostgresAction.
                        val table = when {
                            "conversation_id" in record && "text" in record -> SupabaseTables.MESSAGES
                            "meal_period" in record && "member_name" in record -> SupabaseTables.MEAL_REQUESTS
                            "action_type" in record && "summary" in record -> SupabaseTables.AUDIT_LOGS
                            else -> null
                        }
                        if (notificationsEnabled && table == SupabaseTables.MESSAGES) {
                            val msgId = record.str("id")
                            val isNewMsg = msgId.isBlank() || seenMessageIds.add(msgId)
                            val senderUid = record.str("sender_uid")
                            val senderName = record.str("sender_name")
                            val text = record.str("text")
                            val convId = record.str("conversation_id")
                            val myUid = currentUserUid
                            val isAdmin = myUid != null && myUid == currentAdminUid
                            val threadMemberUid = convId.removePrefix("${messId}_")
                            if (isNewMsg && myUid != null && senderUid != myUid && (isAdmin || threadMemberUid == myUid)) {
                                notificationHelper.showChatNotification(
                                    id = record.str("id").hashCode(),
                                    senderName = senderName,
                                    messageText = text,
                                    messId = messId,
                                    conversationId = convId
                                )
                            }
                        } else if (notificationsEnabled && table == SupabaseTables.MEAL_REQUESTS) {
                            val reqId = record.str("id")
                            val isNewReq = reqId.isBlank() || seenPendingRequestIds.add(reqId)
                            val myUid = currentUserUid
                            val isAdmin = myUid != null && myUid == currentAdminUid
                            if (isNewReq && isAdmin && record.str("member_uid") != myUid) {
                                notificationHelper.showNotification(
                                    record.str("id").hashCode(),
                                    "New Meal Off Request",
                                    "${record.str("member_name")}: ${record.str("meal_period")} on ${record.str("date_iso")}"
                                )
                            }
                        } else if (notificationsEnabled && table == SupabaseTables.AUDIT_LOGS && record.str("action_type") == "BAZAR_REMINDER") {
                            val logId = record.str("id")
                            val isNewLog = logId.isBlank() || seenBazarReminderIds.add(logId)
                            val myUid = currentUserUid
                            if (isNewLog && myUid != null && record.str("entity_id") == myUid) {
                                notificationHelper.showNotification(
                                    logId.hashCode(),
                                    "আজকের বাজারের পালা",
                                    record.str("summary"),
                                    isReminder = true
                                )
                            }
                        }
                        pullAllMessData(messId)
                    }
                    is PostgresAction.Update, is PostgresAction.Delete -> pullAllMessData(messId)
                    else -> Unit
                }
            }.launchIn(scope)

            ch.subscribe()
            activeChannel = ch
        }.onFailure {
            listenerJob?.cancel()
            listenerJob = null
            activeChannel = null
        }
    }

    @Synchronized
    fun stopSync() {
        syncJob?.cancel()
        syncJob = null
        listenerJob?.cancel()
        listenerJob = null
        pollJob?.cancel()
        pollJob = null
        val ch = activeChannel
        activeChannel = null
        activeMessId = null
        if (ch != null) {
            scope.launch { runCatching { supabase.realtime.removeChannel(ch) } }
        }
    }

    private fun JsonObject.str(key: String): String = this[key]?.jsonPrimitive?.contentOrNull.orEmpty()
    private fun JsonObject.optStr(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull
    private fun JsonObject.dbl(key: String, default: Double = 0.0): Double = this[key]?.jsonPrimitive?.doubleOrNull ?: default
}
