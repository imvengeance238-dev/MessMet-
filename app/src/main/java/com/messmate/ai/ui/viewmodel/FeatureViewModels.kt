package com.messmate.ai.ui.viewmodel

import android.content.Context
import com.messmate.ai.data.stt.OfflineBanglaSttManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.messmate.ai.data.auth.AuthRepository
import com.messmate.ai.data.auth.AuthResultState
import com.messmate.ai.data.local.SettingsDataStore
import com.messmate.ai.data.local.dao.AiChatDao
import com.messmate.ai.data.local.entity.AiChatMessageEntity
import com.messmate.ai.data.local.entity.AiChatSessionEntity
import com.messmate.ai.data.remote.AiAttachmentDto
import com.messmate.ai.data.remote.AiChatMessageDto
import com.messmate.ai.data.remote.AiContextDto
import com.messmate.ai.data.remote.AiMemberDto
import com.messmate.ai.data.remote.AiWorkerResponse
import com.messmate.ai.data.remote.BanglaAiClient
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.util.UUID
import com.messmate.ai.data.repository.MessRepository
import com.messmate.ai.data.repository.MessagingAndLogsRepository
import com.messmate.ai.data.repository.OperationsRepository
import com.messmate.ai.domain.engine.*
import com.messmate.ai.domain.model.*
import com.messmate.ai.util.CsvExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

// ---------------- AUTH & PROFILE ----------------

data class AuthUiState(
    val isLoading: Boolean = false,
    val error: String? = null,
    val infoMessage: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val messRepository: MessRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun loginWithEmail(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.value = AuthUiState(error = "Email and password are required.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            when (val res = authRepository.loginWithEmail(email, password)) {
                is AuthResultState.Success -> _uiState.value = AuthUiState()
                is AuthResultState.Error -> _uiState.value = AuthUiState(error = res.message)
                is AuthResultState.Cancelled -> _uiState.value = AuthUiState()
            }
        }
    }

    fun registerWithEmail(email: String, password: String) {
        if (email.isBlank() || password.length < 6) {
            _uiState.value = AuthUiState(error = "Enter a valid email and a password of at least 6 characters.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            when (val res = authRepository.registerWithEmail(email, password)) {
                is AuthResultState.Success -> _uiState.value = AuthUiState()
                is AuthResultState.Error -> _uiState.value = AuthUiState(error = res.message)
                is AuthResultState.Cancelled -> _uiState.value = AuthUiState()
            }
        }
    }

    fun signInWithGoogle(activityContext: Context) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            when (val res = authRepository.signInWithGoogle(activityContext)) {
                is AuthResultState.Success -> _uiState.value = AuthUiState()
                is AuthResultState.Error -> _uiState.value = AuthUiState(error = res.message)
                is AuthResultState.Cancelled -> _uiState.value = AuthUiState()
            }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _uiState.value = AuthUiState(error = "Enter your email address first.")
            return
        }
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.sendPasswordReset(email)
                .onSuccess { _uiState.value = AuthUiState(infoMessage = "Password reset email sent to $email.") }
                .onFailure { _uiState.value = AuthUiState(error = it.localizedMessage ?: "Failed to send reset email.") }
        }
    }

    fun linkGoogleAccount(activityContext: Context) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.linkGoogleAccount(activityContext)
                .onSuccess { _uiState.value = AuthUiState(infoMessage = "Google account linked successfully.") }
                .onFailure { err ->
                    val msg = (err.localizedMessage ?: err.message).orEmpty()
                    val cancelled = err is GetCredentialCancellationException ||
                        msg.contains("cancelled", ignoreCase = true) ||
                        msg.contains("canceled", ignoreCase = true) ||
                        msg.contains("[16]")
                    _uiState.value = if (cancelled) {
                        AuthUiState()
                    } else {
                        AuthUiState(error = msg.ifBlank { "Account linking failed." })
                    }
                }
        }
    }

    fun setOrLinkPassword(password: String) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.setOrLinkPassword(password)
                .onSuccess { _uiState.value = AuthUiState(infoMessage = "Password saved! You can now sign in with Email or Google.") }
                .onFailure { _uiState.value = AuthUiState(error = it.localizedMessage ?: "Failed to set password.") }
        }
    }

    fun completeProfile(uid: String, fullName: String, email: String, phoneNumber: String, photoUrl: String?) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            authRepository.completeUserProfile(uid, fullName, email, phoneNumber, photoUrl)
                .onSuccess { _uiState.value = AuthUiState() }
                .onFailure { _uiState.value = AuthUiState(error = it.localizedMessage ?: "Failed to save profile.") }
        }
    }

    fun createMessWorkspace(messName: String, profile: UserProfile) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            messRepository.createMessWorkspace(messName, profile)
                .onSuccess { _uiState.value = AuthUiState() }
                .onFailure { _uiState.value = AuthUiState(error = it.localizedMessage ?: "Failed to create mess.") }
        }
    }

    fun joinMessByCode(inviteCode: String, profile: UserProfile) {
        viewModelScope.launch {
            _uiState.value = AuthUiState(isLoading = true)
            messRepository.joinMessByInviteCode(inviteCode, profile)
                .onSuccess { _uiState.value = AuthUiState() }
                .onFailure { _uiState.value = AuthUiState(error = it.localizedMessage ?: "Failed to join mess.") }
        }
    }

    fun clearMessages() {
        _uiState.value = AuthUiState()
    }
}

// ---------------- DASHBOARD ----------------

data class DashboardUiState(
    val monthKey: String = "",
    val totalMembers: Int = 0,
    val todayPresentMeals: Double = 0.0,
    val totalWeightedMeals: Double = 0.0,
    val currentMealRate: Double = 0.0,
    val marketExpense: Double = 0.0,
    val totalOtherExpenses: Double = 0.0,
    val totalPayments: Double = 0.0,
    val totalOutstanding: Double = 0.0,
    val pendingRequestsCount: Int = 0,
    val myBill: MonthlyBill? = null,
    val myWeightedMeals: Double = 0.0,
    val myUnreadMessagesCount: Int = 0,
    val recentAdminMessage: String? = null,
    val isClosed: Boolean = false,
    val myTodayRecords: List<AttendanceRecord> = emptyList(),
    val pendingRequests: List<MealCancellationRequest> = emptyList(),
    val bazarDutyTodayMember: String? = null,
    val bazarDutyTodayUid: String? = null,
    val bazarDutyTomorrowMember: String? = null,
    val bazarMorningSent: Boolean = false,
    val bazarAfternoonSent: Boolean = false
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val messRepository: MessRepository,
    private val operationsRepository: OperationsRepository,
    private val messagingRepository: MessagingAndLogsRepository,
    private val accountingEngine: AccountingEngine
) : ViewModel() {

    fun observeDashboard(messId: String, userUid: String, monthKey: String): Flow<DashboardUiState> {
        val todayIso = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val rawFlows = combine(
            messRepository.observeActiveMembers(messId),
            operationsRepository.observeLiveMonthlyCalculation(messId, monthKey),
            operationsRepository.observeDateAttendance(messId, todayIso),
            operationsRepository.observeAllMealRequests(messId),
            messagingRepository.observeMemberConversation(messId, userUid)
        ) { a, b, c, d, e -> listOf(a, b, c, d, e) }
        return combine(rawFlows, messagingRepository.observeAuditLogs(messId)) { arr, auditLogs ->
            @Suppress("UNCHECKED_CAST")
            val activeMembers = arr[0] as List<Member>
            val summary = arr[1] as MonthlyCalculationSummary
            @Suppress("UNCHECKED_CAST")
            val todayAttendance = arr[2] as List<AttendanceRecord>
            @Suppress("UNCHECKED_CAST")
            val allRequests = arr[3] as List<MealCancellationRequest>
            val myConversation = arr[4] as Conversation?
            val todayZone = java.time.ZoneId.systemDefault()
            val todayLocal = LocalDate.now(todayZone)
            val sortedMembers = activeMembers.sortedWith(compareBy({ it.fullName.lowercase() }, { it.uid }))
            val dayIndex = todayLocal.dayOfYear
            val todayDuty = if (sortedMembers.isNotEmpty()) sortedMembers[dayIndex % sortedMembers.size] else null
            val tomorrowDuty = if (sortedMembers.isNotEmpty()) sortedMembers[(dayIndex + 1) % sortedMembers.size] else null
            val todayReminders = auditLogs.filter {
                it.actionType == "BAZAR_REMINDER" &&
                    (todayDuty == null || it.entityId == todayDuty.uid) &&
                    java.time.Instant.ofEpochMilli(it.timestamp).atZone(todayZone).toLocalDate() == todayLocal
            }
            val morningSent = todayReminders.any {
                java.time.Instant.ofEpochMilli(it.timestamp).atZone(todayZone).hour < 14
            }
            val afternoonSent = todayReminders.any {
                java.time.Instant.ofEpochMilli(it.timestamp).atZone(todayZone).hour >= 14
            }
            val todayMeals = accountingEngine.calculateWeightedMeals(todayAttendance)
            val totalOutstanding = summary.bills.sumOf { maxOf(0.0, it.remainingBalance) }
            val myBill = summary.bills.firstOrNull { it.memberUid == userUid }
            val isClosed = summary.bills.any { it.isClosedSnapshot }
            val pendingList = allRequests.filter { it.status == CancellationRequestStatus.PENDING }

            DashboardUiState(
                monthKey = monthKey,
                totalMembers = activeMembers.size,
                todayPresentMeals = todayMeals,
                totalWeightedMeals = summary.totalWeightedMeals,
                currentMealRate = summary.mealRate,
                marketExpense = summary.totalMarketExpense,
                totalOtherExpenses = summary.totalOtherExpenses,
                totalPayments = summary.totalPayments,
                totalOutstanding = accountingEngine.roundMoneyDouble(totalOutstanding),
                pendingRequestsCount = pendingList.size,
                myBill = myBill,
                myWeightedMeals = myBill?.weightedMeals ?: 0.0,
                myUnreadMessagesCount = myConversation?.unreadByMemberCount ?: 0,
                recentAdminMessage = myConversation?.lastMessageText?.takeIf { it.isNotBlank() },
                isClosed = isClosed,
                myTodayRecords = todayAttendance.filter { it.memberUid == userUid },
                pendingRequests = pendingList,
                bazarDutyTodayMember = todayDuty?.fullName,
                bazarDutyTodayUid = todayDuty?.uid,
                bazarDutyTomorrowMember = tomorrowDuty?.fullName,
                bazarMorningSent = morningSent,
                bazarAfternoonSent = afternoonSent
            )
        }.distinctUntilChanged().flowOn(Dispatchers.Default)
    }
}

// ---------------- MEMBERS ----------------

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class MembersViewModel @Inject constructor(
    private val messRepository: MessRepository,
    private val operationsRepository: OperationsRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _statusFilter = MutableStateFlow<MembershipStatus?>(null)
    val statusFilter: StateFlow<MembershipStatus?> = _statusFilter.asStateFlow()

    private val _roleFilter = MutableStateFlow<MemberRole?>(null)
    val roleFilter: StateFlow<MemberRole?> = _roleFilter.asStateFlow()

    private val _sortBy = MutableStateFlow("NAME_ASC")
    val sortBy: StateFlow<String> = _sortBy.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun pagedMembers(messId: String): Flow<PagingData<Member>> {
        return combine(_searchQuery, _statusFilter, _roleFilter, _sortBy) { q, s, r, sort ->
            listOf(q, s, r, sort)
        }.flatMapLatest { params ->
            messRepository.pagedMembers(
                messId = messId,
                query = params[0] as String,
                statusFilter = params[1] as MembershipStatus?,
                roleFilter = params[2] as MemberRole?,
                sortBy = params[3] as String
            )
        }.cachedIn(viewModelScope)
    }

    fun observeAllMembers(messId: String): Flow<List<Member>> = messRepository.observeAllMembers(messId)

    fun observeMemberDetails(messId: String, memberUid: String, monthKey: String): Flow<Triple<Member?, MonthlyBill?, List<Payment>>> {
        return combine(
            messRepository.observeMember(messId, memberUid),
            operationsRepository.observeLiveMonthlyCalculation(messId, monthKey),
            operationsRepository.observeMemberPayments(messId, memberUid)
        ) { member, summary, payments ->
            Triple(member, summary.bills.firstOrNull { it.memberUid == memberUid }, payments)
        }
    }

    fun updateSearch(q: String) { _searchQuery.value = q }
    fun updateStatusFilter(status: MembershipStatus?) { _statusFilter.value = status }
    fun updateRoleFilter(role: MemberRole?) { _roleFilter.value = role }
    fun updateSortBy(sort: String) { _sortBy.value = sort }

    fun saveMember(messId: String, actorUid: String, actorName: String, uid: String?, name: String, email: String, phone: String) {
        viewModelScope.launch {
            messRepository.addOrUpdateMember(messId, actorUid, actorName, uid, name, email, phone)
                .onSuccess { _actionMessage.value = "Saved member ${it.fullName}." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun toggleStatus(messId: String, actorUid: String, actorName: String, targetUid: String, status: MembershipStatus) {
        viewModelScope.launch {
            messRepository.toggleMemberStatus(messId, actorUid, actorName, targetUid, status)
                .onSuccess { _actionMessage.value = "Member status updated to $status." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun removeMember(messId: String, actorUid: String, actorName: String, targetUid: String) {
        viewModelScope.launch {
            messRepository.removeMemberPermanently(messId, actorUid, actorName, targetUid)
                .onSuccess { _actionMessage.value = "Member removed." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun transferAdmin(messId: String, currentAdminUid: String, targetUid: String) {
        viewModelScope.launch {
            messRepository.transferAdminResponsibility(messId, currentAdminUid, targetUid)
                .onSuccess { _actionMessage.value = "Admin responsibility transferred." }
                .onFailure { _actionMessage.value = it.localizedMessage }
        }
    }

    fun clearMessage() { _actionMessage.value = null }
}

// ---------------- ATTENDANCE & REQUESTS ----------------

@HiltViewModel
class AttendanceAndRequestsViewModel @Inject constructor(
    private val operationsRepository: OperationsRepository,
    private val messRepository: MessRepository
) : ViewModel() {

    private val _selectedDateIso = MutableStateFlow(LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE))
    val selectedDateIso: StateFlow<String> = _selectedDateIso.asStateFlow()

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun setSelectedDate(dateIso: String) { _selectedDateIso.value = dateIso }

    fun observeMembers(messId: String) = messRepository.observeActiveMembers(messId)
    fun observeDateAttendance(messId: String, dateIso: String) = operationsRepository.observeDateAttendance(messId, dateIso)
    fun observeMonthAttendance(messId: String, monthKey: String) = operationsRepository.observeMonthAttendance(messId, monthKey)
    fun observeAllRequests(messId: String) = operationsRepository.observeAllMealRequests(messId)
    fun observeMemberRequests(messId: String, uid: String) = operationsRepository.observeMemberMealRequests(messId, uid)

    fun setAttendance(
        messId: String, actorUid: String, actorName: String,
        memberUid: String, memberName: String, dateIso: String,
        mealPeriod: MealPeriod, status: AttendanceStatus
    ) {
        viewModelScope.launch {
            operationsRepository.setAttendance(messId, actorUid, actorName, memberUid, memberName, dateIso, mealPeriod, status)
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun setGuestMeals(
        messId: String, actorUid: String, actorName: String,
        memberUid: String, memberName: String, dateIso: String,
        mealPeriod: MealPeriod, guestCount: Int
    ) {
        viewModelScope.launch {
            operationsRepository.setGuestMeals(messId, actorUid, actorName, memberUid, memberName, dateIso, mealPeriod, guestCount)
                .onSuccess {
                    _feedback.value = "$memberName-এর গেস্ট মিল আপডেট হয়েছে ($guestCount জন)"
                }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun copyYesterdayAttendance(messId: String, actorUid: String, actorName: String, targetDateIso: String) {
        viewModelScope.launch {
            operationsRepository.copyYesterdayAttendance(messId, actorUid, actorName, targetDateIso)
                .onSuccess { count ->
                    _feedback.value = if (count > 0) {
                        "গতকালের $count টি মিল এন্ট্রি কপি হয়েছে"
                    } else {
                        "গতকালের কোনো উপস্থিতি তথ্য পাওয়া যায়নি"
                    }
                }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    private val inFlightRequestIds = mutableSetOf<String>()

    fun submitCancellationRequest(
        messId: String, memberUid: String, memberName: String,
        dateIso: String, mealPeriod: MealPeriod, reason: String
    ) {
        viewModelScope.launch {
            operationsRepository.submitMealCancellationRequest(messId, memberUid, memberName, dateIso, mealPeriod, reason)
                .onSuccess { _feedback.value = "Cancellation request sent to Admin." }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun reviewRequest(request: MealCancellationRequest, adminUid: String, adminName: String, decision: CancellationRequestStatus) {
        if (!inFlightRequestIds.add(request.id)) return
        viewModelScope.launch {
            try {
                operationsRepository.reviewMealCancellationRequest(request, adminUid, adminName, decision)
                    .onSuccess { _feedback.value = "Request ${decision.name.lowercase()}." }
                    .onFailure { _feedback.value = it.localizedMessage }
            } finally {
                inFlightRequestIds.remove(request.id)
            }
        }
    }

    fun clearFeedback() { _feedback.value = null }
}

// ---------------- MARKET & EXPENSES ----------------

@HiltViewModel
class MarketAndExpensesViewModel @Inject constructor(
    private val operationsRepository: OperationsRepository,
    private val messRepository: MessRepository
) : ViewModel() {

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    fun observeMembers(messId: String) = messRepository.observeActiveMembers(messId)
    fun observePurchases(messId: String, monthKey: String) = operationsRepository.observeMonthPurchases(messId, monthKey)
    fun observeGasConfig(messId: String, monthKey: String) = operationsRepository.observeGasConfig(messId, monthKey)
    fun observeRents(messId: String, monthKey: String) = operationsRepository.observeMonthRents(messId, monthKey)
    fun observeOtherExpenses(messId: String, monthKey: String) = operationsRepository.observeMonthOtherExpenses(messId, monthKey)

    fun savePurchase(
        messId: String, actorUid: String, actorName: String, existingId: String?,
        dateIso: String, itemName: String, quantity: Double, unit: String,
        unitPrice: Double, paidByUid: String, notes: String
    ) {
        viewModelScope.launch {
            operationsRepository.saveMarketPurchase(
                messId, actorUid, actorName, existingId, dateIso, itemName, quantity, unit, unitPrice, paidByUid, notes
            ).onSuccess { _feedback.value = "Saved ${it.itemName} (৳${it.totalPrice})." }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun deletePurchase(messId: String, actorUid: String, actorName: String, purchase: MarketPurchase) {
        viewModelScope.launch {
            operationsRepository.deleteMarketPurchase(messId, actorUid, actorName, purchase)
                .onSuccess { _feedback.value = "Purchase deleted." }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun updateGasCharge(messId: String, monthKey: String, adminUid: String, adminName: String, amount: Double) {
        viewModelScope.launch {
            operationsRepository.setMonthlyGasCharge(messId, monthKey, adminUid, adminName, amount)
                .onSuccess { _feedback.value = "Gas charge for $monthKey updated." }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun updateMemberRent(messId: String, monthKey: String, memberUid: String, memberName: String, adminUid: String, adminName: String, rentAmount: Double, notes: String) {
        viewModelScope.launch {
            operationsRepository.setMemberRent(messId, monthKey, memberUid, memberName, adminUid, adminName, rentAmount, notes)
                .onSuccess { _feedback.value = "Updated rent for $memberName." }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun saveOtherExpense(
        messId: String, actorUid: String, actorName: String, existingId: String?,
        name: String, amount: Double, dateIso: String, method: ExpenseSharingMethod,
        assignedUids: List<String>, customShares: Map<String, Double>, notes: String
    ) {
        viewModelScope.launch {
            operationsRepository.saveOtherExpense(messId, actorUid, actorName, existingId, name, amount, dateIso, method, assignedUids, customShares, notes)
                .onSuccess { _feedback.value = "Saved expense ${it.expenseName}." }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun clearFeedback() { _feedback.value = null }
}

// ---------------- PAYMENTS & BILLING ----------------

@HiltViewModel
class PaymentsAndBillingViewModel @Inject constructor(
    private val operationsRepository: OperationsRepository,
    private val messRepository: MessRepository
) : ViewModel() {

    private val _feedback = MutableStateFlow<String?>(null)
    val feedback: StateFlow<String?> = _feedback.asStateFlow()

    private val _closingValidation = MutableStateFlow<MonthlyClosingValidationResult?>(null)
    val closingValidation: StateFlow<MonthlyClosingValidationResult?> = _closingValidation.asStateFlow()

    fun observeMembers(messId: String) = messRepository.observeAllMembers(messId)
    fun observePayments(messId: String, monthKey: String) = operationsRepository.observeMonthPayments(messId, monthKey)
    fun observePurchases(messId: String, monthKey: String) = operationsRepository.observeMonthPurchases(messId, monthKey)
    fun observeCalculation(messId: String, monthKey: String) = operationsRepository.observeLiveMonthlyCalculation(messId, monthKey)
    fun observeSnapshot(messId: String, monthKey: String) = operationsRepository.observeMonthSnapshot(messId, monthKey)
    fun observeAllSnapshots(messId: String) = operationsRepository.observeAllSnapshots(messId)

    fun savePayment(
        messId: String, actorUid: String, actorName: String, existingId: String?,
        memberUid: String, memberName: String, amount: Double, dateIso: String,
        method: PaymentMethod, reference: String, notes: String
    ) {
        viewModelScope.launch {
            operationsRepository.savePayment(messId, actorUid, actorName, existingId, memberUid, memberName, amount, dateIso, method, reference, notes)
                .onSuccess { _feedback.value = "Recorded ৳${it.amount} payment for $memberName." }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun checkCloseValidation(messId: String, monthKey: String) {
        viewModelScope.launch {
            _closingValidation.value = operationsRepository.validateMonthClosing(messId, monthKey)
        }
    }

    fun closeMonth(messId: String, monthKey: String, adminUid: String, adminName: String) {
        viewModelScope.launch {
            operationsRepository.closeMonth(messId, monthKey, adminUid, adminName)
                .onSuccess {
                    _closingValidation.value = null
                    _feedback.value = "Month $monthKey closed and snapshot frozen."
                }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun reopenMonth(messId: String, monthKey: String, adminUid: String, adminName: String, reason: String) {
        viewModelScope.launch {
            operationsRepository.reopenMonth(messId, monthKey, adminUid, adminName, reason)
                .onSuccess { _feedback.value = "Month $monthKey reopened for adjustment." }
                .onFailure { _feedback.value = it.localizedMessage }
        }
    }

    fun clearFeedback() { _feedback.value = null }
    fun clearValidation() { _closingValidation.value = null }
}

// ---------------- MESSAGING ----------------

@HiltViewModel
class MessagingViewModel @Inject constructor(
    private val messagingRepository: MessagingAndLogsRepository,
    private val messRepository: MessRepository
) : ViewModel() {

    fun observeAdminInbox(messId: String) = messagingRepository.observeAdminInbox(messId)
    fun observeMemberConversation(messId: String, memberUid: String) = messagingRepository.observeMemberConversation(messId, memberUid)
    fun observeMessages(conversationId: String) = messagingRepository.observeMessages(conversationId)
    fun observeMembers(messId: String) = messRepository.observeActiveMembers(messId)

    fun observeAuditLogs(messId: String) = messagingRepository.observeAuditLogs(messId)

    fun sendBazarReminderNotification(
        messId: String, targetUid: String, targetName: String,
        senderUid: String, senderName: String
    ) {
        viewModelScope.launch {
            messagingRepository.sendBazarReminderNotification(messId, targetUid, targetName, senderUid, senderName)
        }
    }

    fun sendMessage(
        messId: String, memberUid: String, memberName: String,
        senderUid: String, senderName: String, senderRole: MemberRole, text: String
    ) {
        viewModelScope.launch {
            messagingRepository.sendMessage(messId, memberUid, memberName, senderUid, senderName, senderRole, text)
        }
    }

    fun editMessage(messId: String, message: ChatMessage, newText: String) {
        viewModelScope.launch { messagingRepository.editMessage(messId, message, newText) }
    }

    fun deleteMessage(messId: String, messageId: String) {
        viewModelScope.launch { messagingRepository.deleteMessage(messId, messageId) }
    }

    fun markRead(messId: String, memberUid: String, readerUid: String, readerRole: MemberRole) {
        viewModelScope.launch {
            messagingRepository.markConversationRead(messId, memberUid, readerUid, readerRole)
        }
    }
}

// ---------------- BANGLA AI CHATBOT ----------------

@Serializable
private data class StoredAiAttachment(
    val name: String,
    val mimeType: String,
    val textContent: String? = null,
    val localUri: String? = null
)

data class AiChatBubble(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isToolStatus: Boolean = false,
    val isFailed: Boolean = false,
    val rawPrompt: String = "",
    val attachments: List<AiAttachmentDto> = emptyList(),
    val animateReveal: Boolean = false
)

data class PendingAiToolCall(
    val tool: String,
    val args: JsonObject,
    val confirmText: String
)

data class BanglaAiUiState(
    val sessionId: String = UUID.randomUUID().toString(),
    val messages: List<AiChatBubble> = emptyList(),
    val pendingToolCall: PendingAiToolCall? = null,
    val attachedFiles: List<AiAttachmentDto> = emptyList(),
    val isLoading: Boolean = false,
    val isTranscribingVoice: Boolean = false,
    val transcribedTextEvent: String? = null,
    val errorMessage: String? = null
)

@HiltViewModel
class AiParserViewModel @Inject constructor(
    @ApplicationContext private val appContext: android.content.Context,
    private val banglaAiClient: BanglaAiClient,
    private val messRepository: MessRepository,
    private val operationsRepository: OperationsRepository,
    private val settingsDataStore: SettingsDataStore,
    private val accountingEngine: AccountingEngine,
    private val aiChatDao: AiChatDao,
    private val messagingAndLogsRepository: MessagingAndLogsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(BanglaAiUiState())
    val uiState: StateFlow<BanglaAiUiState> = _uiState.asStateFlow()

    val sessions: StateFlow<List<AiChatSessionEntity>> = aiChatDao.observeSessions()
        .stateIn(viewModelScope, kotlinx.coroutines.flow.SharingStarted.WhileSubscribed(5_000), emptyList())

    private val apiHistory = mutableListOf<AiChatMessageDto>()
    private var lastContext: AiContextDto? = null
    private var lastIsAdmin: Boolean = false
    private var activeChatJob: kotlinx.coroutines.Job? = null

    fun stopGeneration() {
        activeChatJob?.cancel()
        activeChatJob = null
        _uiState.update { it.copy(isLoading = false) }
    }

    fun markMessageAnimated(bubbleId: String) {
        _uiState.update { state ->
            val target = state.messages.firstOrNull { it.id == bubbleId } ?: return@update state
            if (!target.animateReveal) return@update state
            state.copy(
                messages = state.messages.map {
                    if (it.id == bubbleId) it.copy(animateReveal = false) else it
                }
            )
        }
    }
    private var lastMembers: List<Member> = emptyList()
    private val attJson = Json { ignoreUnknownKeys = true }

    private fun encodeAttachments(atts: List<AiAttachmentDto>): String {
        if (atts.isEmpty()) return ""
        val stored = atts.map {
            StoredAiAttachment(
                name = it.name,
                mimeType = it.mimeType,
                textContent = it.textContent?.take(4000),
                localUri = it.localUri
            )
        }
        return attJson.encodeToString(ListSerializer(StoredAiAttachment.serializer()), stored)
    }

    private fun decodeAttachments(raw: String): List<AiAttachmentDto> {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        return runCatching {
            attJson.decodeFromString(ListSerializer(StoredAiAttachment.serializer()), trimmed).map {
                AiAttachmentDto(
                    name = it.name,
                    mimeType = it.mimeType,
                    textContent = it.textContent,
                    localUri = it.localUri
                )
            }
        }.getOrDefault(emptyList())
    }

    fun startNewChat() {
        activeChatJob?.cancel()
        activeChatJob = null
        apiHistory.clear()
        _uiState.value = BanglaAiUiState(sessionId = UUID.randomUUID().toString())
    }

    fun loadSession(sessionId: String) {
        activeChatJob?.cancel()
        activeChatJob = null
        viewModelScope.launch {
            val saved = aiChatDao.getMessagesForSession(sessionId)
            apiHistory.clear()
            saved.forEach { m ->
                apiHistory.add(AiChatMessageDto(role = if (m.isUser) "user" else "assistant", content = m.text))
            }
            _uiState.value = BanglaAiUiState(
                sessionId = sessionId,
                messages = saved.map { m ->
                    AiChatBubble(
                        id = m.id,
                        isUser = m.isUser,
                        text = m.text,
                        rawPrompt = if (m.isUser) m.text else "",
                        attachments = if (m.isUser) decodeAttachments(m.attachmentNames) else emptyList(),
                        animateReveal = false
                    )
                }
            )
        }
    }

    fun deleteSession(sessionId: String) {
        if (_uiState.value.sessionId == sessionId) {
            activeChatJob?.cancel()
            activeChatJob = null
        }
        viewModelScope.launch {
            aiChatDao.deleteMessagesForSession(sessionId)
            aiChatDao.deleteSession(sessionId)
            if (_uiState.value.sessionId == sessionId) {
                startNewChat()
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun addAttachment(attachment: AiAttachmentDto, userUid: String = "") {
        addAttachments(listOf(attachment), userUid)
    }

    fun addAttachments(newAttachments: List<AiAttachmentDto>, userUid: String = "") {
        if (newAttachments.isEmpty()) return
        val current = _uiState.value.attachedFiles
        var imgCount = current.count { it.mimeType.startsWith("image/", ignoreCase = true) }
        var docCount = current.size - imgCount
        val accepted = mutableListOf<AiAttachmentDto>()
        var limitMsg: String? = null

        for (att in newAttachments) {
            val isImg = att.mimeType.startsWith("image/", ignoreCase = true)
            if (isImg) {
                if (imgCount < 10) {
                    imgCount++
                    accepted.add(att.copy(uploadProgress = if (att.rawBytes != null && userUid.isNotBlank()) 0.05f else 1f))
                } else {
                    limitMsg = "একসাথে সর্বোচ্চ ১০টি ছবি অ্যাটাচ করা যাবে।"
                }
            } else {
                if (docCount < 5) {
                    docCount++
                    accepted.add(att.copy(uploadProgress = if (att.rawBytes != null && userUid.isNotBlank()) 0.05f else 1f))
                } else {
                    limitMsg = "একসাথে সর্বোচ্চ ৫টি ডকুমেন্ট অ্যাটাচ করা যাবে।"
                }
            }
        }

        if (accepted.isNotEmpty()) {
            _uiState.update { state ->
                state.copy(
                    attachedFiles = state.attachedFiles + accepted,
                    errorMessage = limitMsg
                )
            }
            val sessionId = _uiState.value.sessionId
            accepted.forEach { att ->
                val bytes = att.rawBytes
                if (bytes != null && userUid.isNotBlank()) {
                    viewModelScope.launch {
                        val res = banglaAiClient.uploadFileWithProgress(
                            userId = userUid,
                            sessionId = sessionId,
                            fileName = att.name,
                            mimeType = att.mimeType,
                            bytes = bytes,
                            onProgress = { prog ->
                                _uiState.update { st ->
                                    st.copy(
                                        attachedFiles = st.attachedFiles.map {
                                            if (it.id == att.id) it.copy(uploadProgress = prog) else it
                                        }
                                    )
                                }
                            }
                        )
                        val remoteId = res.getOrNull()
                        _uiState.update { st ->
                            st.copy(
                                attachedFiles = st.attachedFiles.map {
                                    if (it.id == att.id) it.copy(uploadProgress = 1f, remoteFileId = remoteId) else it
                                }
                            )
                        }
                    }
                }
            }
        } else if (limitMsg != null) {
            _uiState.update { it.copy(errorMessage = limitMsg) }
        }
    }

    fun transcribeVoiceAudio(audioBytes: ByteArray, language: AppLanguage) {
        if (audioBytes.isEmpty() || _uiState.value.isTranscribingVoice) return
        _uiState.update { it.copy(isTranscribingVoice = true, errorMessage = null) }
        viewModelScope.launch {
            OfflineBanglaSttManager.transcribeWavOrPcm(appContext, audioBytes)
                .onSuccess { text ->
                    _uiState.update {
                        it.copy(
                            isTranscribingVoice = false,
                            transcribedTextEvent = text
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isTranscribingVoice = false,
                            errorMessage = err.localizedMessage ?: "ভয়েস ট্রান্সক্রিপশন ব্যর্থ হয়েছে।"
                        )
                    }
                }
        }
    }

    fun consumeTranscribedText() {
        _uiState.update { it.copy(transcribedTextEvent = null) }
    }

    fun removeAttachment(index: Int) {
        _uiState.update { state ->
            if (index in state.attachedFiles.indices) {
                state.copy(attachedFiles = state.attachedFiles.filterIndexed { i, _ -> i != index })
            } else state
        }
    }

    fun sendMessage(
        userText: String,
        messId: String,
        userUid: String,
        userName: String,
        isAdmin: Boolean,
        activeMonth: String,
        language: AppLanguage,
        members: List<Member>
    ) {
        val clean = userText.trim()
        val rawAtts = _uiState.value.attachedFiles
        if ((clean.isBlank() && rawAtts.isEmpty()) || _uiState.value.isLoading) return
        val autoTxt = clean.length >= 200
        val currentAtts = if (autoTxt) {
            rawAtts + AiAttachmentDto(
                name = "pasted text",
                mimeType = "text/plain",
                textContent = clean,
                uploadProgress = 1f
            )
        } else {
            rawAtts
        }
        val promptText = when {
            autoTxt -> ""
            clean.isNotBlank() -> clean
            else -> "সংযুক্ত ফাইল বা ছবি বিশ্লেষণ করে সংক্ষেপে বলো।"
        }

        lastIsAdmin = isAdmin
        lastMembers = members

        val ctx = AiContextDto(
            userId = userUid,
            userName = userName,
            role = if (isAdmin) "ADMIN" else "MEMBER",
            messId = messId,
            activeMonth = activeMonth,
            today = LocalDate.now().toString(),
            language = language.name,
            sessionId = _uiState.value.sessionId,
            members = members.filter { it.status == MembershipStatus.ACTIVE }.map {
                AiMemberDto(id = it.uid, name = it.fullName, role = it.role.name)
            }
        )
        lastContext = ctx

        val encodedAtts = encodeAttachments(currentAtts)
        val extraText = currentAtts.mapNotNull { a ->
            a.textContent?.let { "[File: ${a.name}]\n$it" }
        }.joinToString("\n\n")
        val apiPrompt = if (extraText.isNotBlank()) "$promptText\n\n$extraText" else promptText

        apiHistory.add(AiChatMessageDto(role = "user", content = apiPrompt))
        val userBubble = AiChatBubble(
            isUser = true,
            text = promptText,
            rawPrompt = clean.ifBlank { promptText },
            attachments = currentAtts
        )
        val activeSessionId = _uiState.value.sessionId
        val isFirstMsg = _uiState.value.messages.isEmpty()

        _uiState.update {
            it.copy(
                messages = it.messages + userBubble,
                isLoading = true,
                attachedFiles = emptyList(),
                errorMessage = null,
                pendingToolCall = null
            )
        }

        activeChatJob?.cancel()
        activeChatJob = viewModelScope.launch {
            val now = System.currentTimeMillis()
            val titleText = if (isFirstMsg) promptText.take(42) else null
            if (titleText != null) {
                aiChatDao.upsertSession(AiChatSessionEntity(id = activeSessionId, title = titleText, createdAt = now, updatedAt = now))
            } else {
                val existingTitle = sessions.value.firstOrNull { it.id == activeSessionId }?.title ?: promptText.take(42)
                aiChatDao.upsertSession(AiChatSessionEntity(id = activeSessionId, title = existingTitle, updatedAt = now))
            }
            aiChatDao.insertMessage(
                AiChatMessageEntity(
                    id = userBubble.id,
                    sessionId = activeSessionId,
                    isUser = true,
                    text = promptText,
                    attachmentNames = encodedAtts,
                    createdAt = now
                )
            )
            val minDelayUntilMs = System.currentTimeMillis() + 1800L
            callWorker(ctx, messId, userUid, userName, isAdmin, members, attachments = currentAtts, minDelayUntilMs = minDelayUntilMs)
        }
    }

    fun confirmPendingTool(
        messId: String,
        userUid: String,
        userName: String,
        isAdmin: Boolean,
        members: List<Member>
    ) {
        val pending = _uiState.value.pendingToolCall ?: return
        val ctx = lastContext ?: return
        _uiState.update { it.copy(pendingToolCall = null, isLoading = true) }

        viewModelScope.launch {
            val resultText = executeToolSafely(
                tool = pending.tool,
                args = pending.args,
                messId = messId,
                userUid = userUid,
                userName = userName,
                isAdmin = isAdmin,
                members = members
            )
            apiHistory.add(AiChatMessageDto(role = "user", content = resultText))
            callWorker(ctx, messId, userUid, userName, isAdmin, members)
        }
    }

    fun cancelPendingTool() {
        val pending = _uiState.value.pendingToolCall ?: return
        val ctx = lastContext ?: return
        _uiState.update { it.copy(pendingToolCall = null, isLoading = true) }

        viewModelScope.launch {
            val cancelMsg = "[TOOL_RESULT tool=\"${pending.tool}\" status=\"cancelled\"] User cancelled this action."
            apiHistory.add(AiChatMessageDto(role = "user", content = cancelMsg))
            callWorker(ctx, ctx.messId, ctx.userId, ctx.userName, lastIsAdmin, lastMembers)
        }
    }

    fun editAndResendMessage(
        bubbleId: String,
        newText: String,
        messId: String,
        userUid: String,
        userName: String,
        isAdmin: Boolean,
        activeMonth: String,
        language: AppLanguage,
        members: List<Member>
    ) {
        val clean = newText.trim()
        if (clean.isBlank()) return
        stopGeneration()
        val msgs = _uiState.value.messages
        val targetIdx = msgs.indexOfFirst { it.id == bubbleId && it.isUser }
        if (targetIdx < 0) return
        val existingBubble = msgs[targetIdx]

        lastIsAdmin = isAdmin
        lastMembers = members
        val ctx = AiContextDto(
            userId = userUid,
            userName = userName,
            role = if (isAdmin) "ADMIN" else "MEMBER",
            messId = messId,
            activeMonth = activeMonth,
            today = LocalDate.now().toString(),
            language = language.name,
            sessionId = _uiState.value.sessionId,
            members = members.filter { it.status == MembershipStatus.ACTIVE }.map {
                AiMemberDto(id = it.uid, name = it.fullName, role = it.role.name)
            }
        )
        lastContext = ctx

        val autoTxt = clean.length >= 200
        val nonPromptAtts = existingBubble.attachments.filterNot {
            it.mimeType == "text/plain" && (it.name == "pasted text" || it.name.startsWith("prompt_"))
        }
        val updatedAtts = if (autoTxt) {
            nonPromptAtts + AiAttachmentDto(
                name = "pasted text",
                mimeType = "text/plain",
                textContent = clean,
                uploadProgress = 1f
            )
        } else {
            nonPromptAtts
        }
        val displayPrompt = if (autoTxt) "" else clean
        val updatedBubble = existingBubble.copy(
            text = displayPrompt,
            rawPrompt = clean,
            attachments = updatedAtts,
            isFailed = false
        )

        // Replace target bubble IN PLACE and drop subsequent messages belonging to old prompt
        val kept = msgs.subList(0, targetIdx) + updatedBubble
        apiHistory.clear()
        kept.forEach { b ->
            val extra = b.attachments.mapNotNull { a -> a.textContent?.let { "[File: ${a.name}]\n$it" } }.joinToString("\n\n")
            val baseTxt = b.rawPrompt.ifBlank { b.text }
            val full = if (extra.isNotBlank() && b.isUser) "$baseTxt\n\n$extra" else baseTxt
            apiHistory.add(AiChatMessageDto(role = if (b.isUser) "user" else "assistant", content = full))
        }

        _uiState.update {
            it.copy(
                messages = kept,
                isLoading = true,
                errorMessage = null,
                pendingToolCall = null
            )
        }

        val activeSessionId = _uiState.value.sessionId
        val encodedAtts = encodeAttachments(updatedAtts)
        activeChatJob = viewModelScope.launch {
            runCatching {
                val now = System.currentTimeMillis()
                aiChatDao.deleteMessagesForSession(activeSessionId)
                kept.forEachIndexed { idx, b ->
                    aiChatDao.insertMessage(
                        AiChatMessageEntity(
                            id = b.id,
                            sessionId = activeSessionId,
                            isUser = b.isUser,
                            text = if (b.isUser) b.rawPrompt.ifBlank { b.text } else b.text,
                            attachmentNames = if (b.id == updatedBubble.id) encodedAtts else if (b.isUser) encodeAttachments(b.attachments) else "",
                            createdAt = now - (kept.size - idx) * 10L
                        )
                    )
                }
            }
            callWorker(ctx, ctx.messId, ctx.userId, ctx.userName, lastIsAdmin, lastMembers)
        }
    }

    fun retryFailedMessage(bubbleId: String) {
        val ctx = lastContext ?: return
        val target = _uiState.value.messages.firstOrNull { it.id == bubbleId && it.isUser } ?: return
        val prompt = target.rawPrompt.ifBlank { target.text }
        if (prompt.isBlank() || _uiState.value.isLoading) return
        _uiState.update { state ->
            state.copy(
                messages = state.messages.map { if (it.id == bubbleId) it.copy(isFailed = false) else it },
                isLoading = true,
                errorMessage = null
            )
        }
        apiHistory.add(AiChatMessageDto(role = "user", content = prompt))
        viewModelScope.launch {
            val minDelayUntilMs = System.currentTimeMillis() + 3000L
            callWorker(ctx, ctx.messId, ctx.userId, ctx.userName, lastIsAdmin, lastMembers, minDelayUntilMs = minDelayUntilMs)
        }
    }

    fun rewriteAiResponse(aiBubbleId: String, mode: String) {
        val ctx = lastContext ?: return
        val msgs = _uiState.value.messages
        val idx = msgs.indexOfFirst { it.id == aiBubbleId && !it.isUser }
        if (idx < 0 || _uiState.value.isLoading) return
        val aiBubble = msgs[idx]
        val prevUser = msgs.subList(0, idx).lastOrNull { it.isUser }

        // Rebuild apiHistory cleanly up to the preceding user prompt so we never duplicate prompts
        val historySlice = msgs.subList(0, idx).map { m ->
            AiChatMessageDto(
                role = if (m.isUser) "user" else "assistant",
                content = if (m.isUser) m.rawPrompt.ifBlank { m.text } else m.text
            )
        }
        apiHistory.clear()
        apiHistory.addAll(historySlice)
        when (mode.uppercase()) {
            "SHORTER" -> {
                apiHistory.add(AiChatMessageDto(role = "assistant", content = aiBubble.text))
                apiHistory.add(AiChatMessageDto(role = "user", content = "উপরের উত্তরটি আরও সংক্ষিপ্ত করে মাত্র ১-২ লাইনে মূল কথা বলো।"))
            }
            "LONGER" -> {
                apiHistory.add(AiChatMessageDto(role = "assistant", content = aiBubble.text))
                apiHistory.add(AiChatMessageDto(role = "user", content = "উপরের উত্তরটি আরও বিস্তারিত ও সুন্দরভাবে ব্যাখ্যা করে বলো।"))
            }
            else -> {
                if (apiHistory.isEmpty() || apiHistory.last().role != "user") {
                    apiHistory.add(AiChatMessageDto(role = "user", content = prevUser?.rawPrompt?.ifBlank { prevUser.text } ?: "আগের প্রশ্নটির উত্তর আবার দাও।"))
                }
            }
        }

        // Remove the old AI bubble in-place while regenerating
        _uiState.update { state ->
            state.copy(
                messages = state.messages.filterNot { it.id == aiBubbleId },
                isLoading = true,
                errorMessage = null,
                pendingToolCall = null
            )
        }
        viewModelScope.launch {
            val minDelayUntilMs = System.currentTimeMillis() + 1400L
            callWorker(
                ctx = ctx,
                messId = ctx.messId,
                userUid = ctx.userId,
                userName = ctx.userName,
                isAdmin = lastIsAdmin,
                members = lastMembers,
                attachments = prevUser?.attachments.orEmpty(),
                minDelayUntilMs = minDelayUntilMs,
                replaceBubbleId = aiBubbleId,
                insertIndex = idx
            )
        }
    }

    private suspend fun callWorker(
        ctx: AiContextDto,
        messId: String,
        userUid: String,
        userName: String,
        isAdmin: Boolean,
        members: List<Member>,
        toolDepth: Int = 0,
        attachments: List<AiAttachmentDto> = emptyList(),
        minDelayUntilMs: Long = 0L,
        replaceBubbleId: String? = null,
        insertIndex: Int? = null
    ) {
        val result = banglaAiClient.sendChat(apiHistory.toList(), ctx, attachments = if (toolDepth == 0) attachments else emptyList())
        result.onSuccess { response ->
            when (response) {
                is AiWorkerResponse.Message -> {
                    apiHistory.add(AiChatMessageDto(role = "assistant", content = response.text))
                    val targetId = replaceBubbleId ?: UUID.randomUUID().toString()
                    val aiBubble = AiChatBubble(
                        id = targetId,
                        isUser = false,
                        text = response.text,
                        animateReveal = true
                    )
                    val activeSessionId = _uiState.value.sessionId
                    val now = System.currentTimeMillis()
                    val savedMsgs = aiChatDao.getMessagesForSession(activeSessionId)
                    val existingCreatedAt = savedMsgs.firstOrNull { it.id == targetId }?.createdAt ?: now
                    aiChatDao.insertMessage(
                        AiChatMessageEntity(
                            id = targetId,
                            sessionId = activeSessionId,
                            isUser = false,
                            text = response.text,
                            createdAt = existingCreatedAt
                        )
                    )
                    val existingTitle = sessions.value.firstOrNull { it.id == activeSessionId }?.title ?: "AI Mate"
                    aiChatDao.upsertSession(AiChatSessionEntity(id = activeSessionId, title = existingTitle, updatedAt = now))
                    val remainingMs = minDelayUntilMs - System.currentTimeMillis()
                    if (remainingMs > 0L) {
                        kotlinx.coroutines.delay(remainingMs)
                    }
                    _uiState.update { state ->
                        val updatedList = if (insertIndex != null && insertIndex in 0..state.messages.size) {
                            state.messages.toMutableList().apply { add(insertIndex, aiBubble) }
                        } else {
                            state.messages + aiBubble
                        }
                        state.copy(
                            messages = updatedList,
                            isLoading = false
                        )
                    }
                }
                is AiWorkerResponse.ToolCall -> {
                    if (response.tool == "analyze_meals" && toolDepth < 2) {
                        val analysisResult = executeToolSafely(
                            tool = response.tool,
                            args = response.args,
                            messId = messId,
                            userUid = userUid,
                            userName = userName,
                            isAdmin = isAdmin,
                            members = members
                        )
                        apiHistory.add(AiChatMessageDto(role = "user", content = analysisResult))
                        callWorker(ctx, messId, userUid, userName, isAdmin, members, toolDepth + 1, minDelayUntilMs = minDelayUntilMs)
                    } else if (toolDepth >= 2) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "AI উত্তর তৈরি করতে বেশি ধাপ নিচ্ছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
                            )
                        }
                    } else if (isAdmin && response.tool == "send_meal_off_request") {
                        val convertedArgs = kotlinx.serialization.json.buildJsonObject {
                            put("memberId", kotlinx.serialization.json.JsonPrimitive(userUid))
                            put("date", kotlinx.serialization.json.JsonPrimitive(
                                response.args["fromDate"]?.jsonPrimitive?.contentOrNull ?: LocalDate.now().toString()
                            ))
                            response.args["meals"]?.let { put("meals", it) }
                            put("status", kotlinx.serialization.json.JsonPrimitive("OFF"))
                        }
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                pendingToolCall = PendingAiToolCall(
                                    tool = "set_meal",
                                    args = convertedArgs,
                                    confirmText = "আপনি মেস অ্যাডমিন—রিকোয়েস্ট না পাঠিয়ে সরাসরি আপনার মিল বন্ধ করতে নিশ্চিত করুন।"
                                )
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                pendingToolCall = PendingAiToolCall(
                                    tool = response.tool,
                                    args = response.args,
                                    confirmText = response.confirmText
                                )
                            )
                        }
                    }
                }
            }
        }.onFailure { err ->
            if (apiHistory.isNotEmpty() && apiHistory.last().role == "user") {
                apiHistory.removeAt(apiHistory.lastIndex)
            }
            _uiState.update { state ->
                val lastUserIdx = state.messages.indexOfLast { it.isUser }
                val updatedMsgs = if (lastUserIdx >= 0) {
                    state.messages.mapIndexed { i, b -> if (i == lastUserIdx) b.copy(isFailed = true) else b }
                } else state.messages
                state.copy(
                    messages = updatedMsgs,
                    isLoading = false,
                    errorMessage = err.localizedMessage ?: "AI সার্ভারে সংযোগ করা যায়নি।"
                )
            }
        }
    }

    private suspend fun executeToolSafely(
        tool: String,
        args: JsonObject,
        messId: String,
        userUid: String,
        userName: String,
        isAdmin: Boolean,
        members: List<Member>
    ): String {
        return when (tool) {
            "add_bazar" -> {
                val date = args["date"]?.jsonPrimitive?.contentOrNull ?: LocalDate.now().toString()
                val paidBy = args["paidBy"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val isMessFund = paidBy.equals("MESS_FUND", ignoreCase = true) ||
                    paidBy.contains("mess fund", ignoreCase = true) ||
                    paidBy.contains("মেস ফান্ড")
                val payerMember = if (isMessFund) null else {
                    members.firstOrNull { it.uid == paidBy }
                        ?: members.firstOrNull { paidBy.isNotBlank() && it.fullName.contains(paidBy, ignoreCase = true) }
                }
                if (!isMessFund && payerMember == null) {
                    return "[TOOL_RESULT tool=\"add_bazar\" status=\"error\"] Invalid paidBy memberId."
                }
                val finalPaidByUid = if (isMessFund) "MESS_FUND" else payerMember!!.uid
                val finalPaidByName = if (isMessFund) "Mess Fund" else payerMember!!.fullName
                val items = args["items"]?.jsonArray ?: emptyList()
                if (items.isEmpty()) {
                    return "[TOOL_RESULT tool=\"add_bazar\" status=\"error\"] No items provided."
                }
                data class ValidatedItem(val name: String, val qty: Double, val unit: String, val unitPrice: Double)
                val validated = items.mapIndexed { idx, el ->
                    val obj = el.jsonObject
                    val name = obj["name"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "Bazar Item" }
                    val qty = obj["quantity"]?.jsonPrimitive?.doubleOrNull ?: 1.0
                    val unit = obj["unit"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty().ifBlank { "pc" }
                    val unitPrice = obj["unitPrice"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                    if (qty <= 0.0 || unitPrice < 0.0) {
                        return "[TOOL_RESULT tool=\"add_bazar\" status=\"error\"] Item #${idx + 1} ($name) has invalid quantity ($qty) or unit price ($unitPrice)."
                    }
                    ValidatedItem(name, qty, unit, unitPrice)
                }
                var savedCount = 0
                var totalAmount = 0.0
                for (item in validated) {
                    val res = operationsRepository.saveMarketPurchase(
                        messId = messId,
                        actorUid = userUid,
                        actorName = userName,
                        existingId = null,
                        purchaseDateIso = date,
                        itemName = item.name,
                        quantity = item.qty,
                        unit = item.unit,
                        unitPrice = item.unitPrice,
                        paidByUid = finalPaidByUid,
                        notes = "Added via AI Mate"
                    )
                    if (res.isSuccess) {
                        savedCount++
                        totalAmount += res.getOrNull()?.totalPrice ?: (item.qty * item.unitPrice)
                    } else {
                        return "[TOOL_RESULT tool=\"add_bazar\" status=\"error\"] Saved $savedCount/${validated.size} item(s) before error: ${res.exceptionOrNull()?.message}"
                    }
                }
                "[TOOL_RESULT tool=\"add_bazar\" status=\"success\"] Saved $savedCount item(s) totaling ৳${"%.2f".format(totalAmount)} under $finalPaidByName on $date."
            }

            "set_meal" -> {
                if (!isAdmin) {
                    return "[TOOL_RESULT tool=\"set_meal\" status=\"error\"] Permission denied: Only Mess Admin can toggle meals. Suggest send_meal_off_request instead."
                }
                val targetUid = args["memberId"]?.jsonPrimitive?.contentOrNull ?: ""
                val target = members.firstOrNull { it.uid == targetUid }
                    ?: return "[TOOL_RESULT tool=\"set_meal\" status=\"error\"] Member not found."
                val date = args["date"]?.jsonPrimitive?.contentOrNull ?: LocalDate.now().toString()
                val mealStr = args["meal"]?.jsonPrimitive?.contentOrNull ?: "LUNCH"
                val meal = runCatching { MealPeriod.valueOf(mealStr.uppercase()) }.getOrNull()
                    ?: return "[TOOL_RESULT tool=\"set_meal\" status=\"error\"] Invalid meal period: $mealStr"
                val on = args["on"]?.jsonPrimitive?.booleanOrNull ?: true
                val status = if (on) AttendanceStatus.PRESENT else AttendanceStatus.ABSENT
                val res = operationsRepository.setAttendance(
                    messId = messId,
                    actorUid = userUid,
                    actorName = userName,
                    memberUid = target.uid,
                    memberName = target.fullName,
                    dateIso = date,
                    mealPeriod = meal,
                    status = status
                )
                if (res.isSuccess) {
                    "[TOOL_RESULT tool=\"set_meal\" status=\"success\"] ${target.fullName}'s ${meal.name} on $date set to ${status.name}."
                } else {
                    "[TOOL_RESULT tool=\"set_meal\" status=\"error\"] ${res.exceptionOrNull()?.message}"
                }
            }

            "send_meal_off_request" -> {
                if (isAdmin) {
                    return "[TOOL_RESULT tool=\"send_meal_off_request\" status=\"error\"] You are Mess Admin. Do not send a request to yourself—use set_meal directly."
                }
                val fromStr = args["fromDate"]?.jsonPrimitive?.contentOrNull ?: LocalDate.now().toString()
                val toStr = args["toDate"]?.jsonPrimitive?.contentOrNull ?: fromStr
                val reason = args["reason"]?.jsonPrimitive?.contentOrNull ?: "Requested via Bangla AI"
                val mealsArr = args["meals"]?.jsonArray?.mapNotNull { el ->
                    runCatching { MealPeriod.valueOf((el.jsonPrimitive.contentOrNull ?: "").uppercase()) }.getOrNull()
                } ?: emptyList()
                if (mealsArr.isEmpty()) {
                    return "[TOOL_RESULT tool=\"send_meal_off_request\" status=\"error\"] No valid meals specified."
                }
                val currentSettings = settingsDataStore.settingsFlow.first()
                val start = runCatching { LocalDate.parse(fromStr) }.getOrElse { LocalDate.now() }
                val end = runCatching { LocalDate.parse(toStr) }.getOrElse { start }
                if (start.isAfter(end)) {
                    return "[TOOL_RESULT tool=\"send_meal_off_request\" status=\"error\"] Start date ($start) cannot be after end date ($end)."
                }
                var d = start
                var count = 0
                var daysChecked = 0
                val blockedList = mutableListOf<String>()
                while (!d.isAfter(end) && count < 42 && daysChecked < 31) {
                    daysChecked++
                    for (m in mealsArr) {
                        if (isMealCutoffPassed(d.toString(), m, currentSettings)) {
                            blockedList.add("${m.displayName} ($d, cutoff ${formatCutoffTime(currentSettings.cutoffMinutesFor(m))})")
                        } else {
                            val res = operationsRepository.submitMealCancellationRequest(
                                messId = messId,
                                memberUid = userUid,
                                memberName = userName,
                                dateIso = d.toString(),
                                mealPeriod = m,
                                reason = reason
                            )
                            if (res.isSuccess) count++
                        }
                    }
                    d = d.plusDays(1)
                }
                if (count == 0 && blockedList.isNotEmpty()) {
                    return "[TOOL_RESULT tool=\"send_meal_off_request\" status=\"error\"] Cutoff time passed for: ${blockedList.joinToString(", ")}. Requests cannot be sent to Admin after cutoff; user can request for tomorrow."
                }
                val blockedNote = if (blockedList.isNotEmpty()) " Skipped past-cutoff: ${blockedList.joinToString(", ")}." else ""
                "[TOOL_RESULT tool=\"send_meal_off_request\" status=\"success\"] Sent $count meal cancellation request(s) to Admin ($fromStr to $toStr).$blockedNote"
            }

            "add_payment" -> {
                if (!isAdmin) {
                    return "[TOOL_RESULT tool=\"add_payment\" status=\"error\"] Permission denied: Only Mess Admin can record payments."
                }
                val targetUid = args["memberId"]?.jsonPrimitive?.contentOrNull ?: ""
                val target = members.firstOrNull { it.uid == targetUid }
                    ?: return "[TOOL_RESULT tool=\"add_payment\" status=\"error\"] Member not found."
                val amount = args["amount"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                if (amount <= 0.0) {
                    return "[TOOL_RESULT tool=\"add_payment\" status=\"error\"] Amount must be positive."
                }
                val methodStr = args["paymentMethod"]?.jsonPrimitive?.contentOrNull ?: "CASH"
                val method = runCatching { PaymentMethod.valueOf(methodStr.uppercase()) }
                    .getOrDefault(PaymentMethod.CASH)
                val note = args["note"]?.jsonPrimitive?.contentOrNull ?: "Added via Bangla AI"
                val res = operationsRepository.savePayment(
                    messId = messId,
                    actorUid = userUid,
                    actorName = userName,
                    existingId = null,
                    memberUid = target.uid,
                    memberName = target.fullName,
                    amount = amount,
                    paymentDateIso = LocalDate.now().toString(),
                    paymentMethod = method,
                    reference = "Bangla AI",
                    notes = note
                )
                if (res.isSuccess) {
                    "[TOOL_RESULT tool=\"add_payment\" status=\"success\"] Recorded ৳${"%.2f".format(amount)} (${method.name}) payment for ${target.fullName}."
                } else {
                    "[TOOL_RESULT tool=\"add_payment\" status=\"error\"] ${res.exceptionOrNull()?.message}"
                }
            }

            "change_setting" -> {
                val key = (args["key"]?.jsonPrimitive?.contentOrNull ?: args["setting"]?.jsonPrimitive?.contentOrNull ?: "").trim().lowercase()
                val value = args["value"]?.jsonPrimitive?.contentOrNull ?: ""
                when (key) {
                    "theme" -> {
                        val mode = runCatching { ThemeMode.valueOf(value.uppercase()) }.getOrNull()
                            ?: return "[TOOL_RESULT tool=\"change_setting\" status=\"error\"] Invalid theme value."
                        settingsDataStore.setThemeMode(mode)
                        "[TOOL_RESULT tool=\"change_setting\" status=\"success\"] Theme changed to ${mode.name}."
                    }
                    "language" -> {
                        val lang = runCatching { AppLanguage.valueOf(value.uppercase()) }.getOrNull()
                            ?: return "[TOOL_RESULT tool=\"change_setting\" status=\"error\"] Invalid language value."
                        settingsDataStore.setLanguage(lang)
                        "[TOOL_RESULT tool=\"change_setting\" status=\"success\"] Language changed to ${lang.name}."
                    }
                    "pull_refresh_animation" -> {
                        val anim = runCatching { RefreshThemeMode.valueOf(value.uppercase()) }.getOrNull()
                            ?: return "[TOOL_RESULT tool=\"change_setting\" status=\"error\"] Invalid animation value."
                        settingsDataStore.setRefreshTheme(anim)
                        "[TOOL_RESULT tool=\"change_setting\" status=\"success\"] Refresh animation changed to ${anim.name}."
                    }
                    "reduced_motion" -> {
                        val enabled = when (value.trim().lowercase()) {
                            "true", "on", "1", "yes" -> true
                            "false", "off", "0", "no" -> false
                            else -> return "[TOOL_RESULT tool=\"change_setting\" status=\"error\"] Invalid boolean value for reduced_motion: $value"
                        }
                        settingsDataStore.setReducedMotion(enabled)
                        "[TOOL_RESULT tool=\"change_setting\" status=\"success\"] Reduced motion set to $enabled."
                    }
                    "notifications" -> {
                        val enabled = when (value.trim().lowercase()) {
                            "true", "on", "1", "yes" -> true
                            "false", "off", "0", "no" -> false
                            else -> return "[TOOL_RESULT tool=\"change_setting\" status=\"error\"] Invalid boolean value for notifications: $value"
                        }
                        settingsDataStore.setNotificationsEnabled(enabled)
                        "[TOOL_RESULT tool=\"change_setting\" status=\"success\"] Notifications set to $enabled."
                    }
                    "admin_payment_number", "payment_number" -> {
                        if (!isAdmin) return "[TOOL_RESULT tool=\"change_setting\" status=\"error\"] Only admins can update the payment number."
                        settingsDataStore.setAdminPaymentNumber(value.trim())
                        "[TOOL_RESULT tool=\"change_setting\" status=\"success\"] Admin payment number updated to ${value.trim()}."
                    }
                    "meal_cutoff", "cutoff" -> {
                        if (!isAdmin) return "[TOOL_RESULT tool=\"change_setting\" status=\"error\"] Only admins can update meal cutoff times."
                        val bMin = args["breakfastMinutes"]?.jsonPrimitive?.intOrNull
                            ?: value.split(",").getOrNull(0)?.trim()?.toIntOrNull()
                        val lMin = args["lunchMinutes"]?.jsonPrimitive?.intOrNull
                            ?: value.split(",").getOrNull(1)?.trim()?.toIntOrNull()
                        val dMin = args["dinnerMinutes"]?.jsonPrimitive?.intOrNull
                            ?: value.split(",").getOrNull(2)?.trim()?.toIntOrNull()
                        if (bMin != null && lMin != null && dMin != null) {
                            settingsDataStore.setMealCutoffs(bMin.coerceIn(0, 1439), lMin.coerceIn(0, 1439), dMin.coerceIn(0, 1439))
                            "[TOOL_RESULT tool=\"change_setting\" status=\"success\"] Meal cutoff times updated (B=$bMin, L=$lMin, D=$dMin min)."
                        } else {
                            val singleHour = value.trim().toIntOrNull()
                            if (singleHour != null) {
                                settingsDataStore.setMealCutoffHour(singleHour.coerceIn(0, 23))
                                "[TOOL_RESULT tool=\"change_setting\" status=\"success\"] Meal cutoff hour updated to $singleHour."
                            } else {
                                "[TOOL_RESULT tool=\"change_setting\" status=\"error\"] Provide breakfastMinutes, lunchMinutes, dinnerMinutes or value='420,660,1020'."
                            }
                        }
                    }
                    else -> "[TOOL_RESULT tool=\"change_setting\" status=\"error\"] Unknown setting key: $key"
                }
            }

            "send_bazar_reminder" -> {
                if (!isAdmin) return "[TOOL_RESULT tool=\"send_bazar_reminder\" status=\"error\"] Only admins can send bazar duty reminders."
                val targetUid = args["memberId"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val targetNameArg = args["memberName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val target = members.firstOrNull { it.uid == targetUid }
                    ?: members.firstOrNull { targetNameArg.isNotBlank() && it.fullName.contains(targetNameArg, ignoreCase = true) }
                    ?: return "[TOOL_RESULT tool=\"send_bazar_reminder\" status=\"error\"] Target member not found."
                messagingAndLogsRepository.sendBazarReminderNotification(
                    messId = messId,
                    targetUid = target.uid,
                    targetName = target.fullName,
                    senderUid = userUid,
                    senderName = userName
                )
                "[TOOL_RESULT tool=\"send_bazar_reminder\" status=\"success\"] Bazar reminder notification sent to ${target.fullName}."
            }

            "send_message" -> {
                val text = args["text"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (text.isBlank()) return "[TOOL_RESULT tool=\"send_message\" status=\"error\"] Message text cannot be empty."
                val targetUid = args["memberId"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val targetNameArg = args["memberName"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                val target = if (!isAdmin) {
                    members.firstOrNull { it.uid == userUid }
                        ?: return "[TOOL_RESULT tool=\"send_message\" status=\"error\"] Member profile not found."
                } else {
                    members.firstOrNull { it.uid == targetUid }
                        ?: members.firstOrNull { targetNameArg.isNotBlank() && it.fullName.contains(targetNameArg, ignoreCase = true) }
                        ?: return "[TOOL_RESULT tool=\"send_message\" status=\"error\"] Recipient member not found."
                }
                messagingAndLogsRepository.sendMessage(
                    messId = messId,
                    memberUid = target.uid,
                    memberName = target.fullName,
                    senderUid = userUid,
                    senderName = userName,
                    senderRole = if (isAdmin) MemberRole.ADMIN else MemberRole.MEMBER,
                    text = text
                )
                "[TOOL_RESULT tool=\"send_message\" status=\"success\"] Message sent to ${target.fullName}."
            }

            "broadcast_message" -> {
                if (!isAdmin) return "[TOOL_RESULT tool=\"broadcast_message\" status=\"error\"] Only admins can broadcast to all members."
                val text = args["text"]?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
                if (text.isBlank()) return "[TOOL_RESULT tool=\"broadcast_message\" status=\"error\"] Broadcast message text cannot be empty."
                val activeTargets = members.filter { it.status == MembershipStatus.ACTIVE && it.uid != userUid }
                if (activeTargets.isEmpty()) return "[TOOL_RESULT tool=\"broadcast_message\" status=\"error\"] No active members to notify."
                var sentCount = 0
                activeTargets.forEach { target ->
                    val sent = runCatching {
                        messagingAndLogsRepository.sendMessage(
                            messId = messId,
                            memberUid = target.uid,
                            memberName = target.fullName,
                            senderUid = userUid,
                            senderName = userName,
                            senderRole = MemberRole.ADMIN,
                            text = text
                        )
                    }.isSuccess
                    if (sent) sentCount++
                }
                if (sentCount == 0) {
                    return "[TOOL_RESULT tool=\"broadcast_message\" status=\"error\"] Failed to deliver broadcast message to active members."
                }
                "[TOOL_RESULT tool=\"broadcast_message\" status=\"success\"] Broadcast message sent to $sentCount/${activeTargets.size} active member(s)."
            }

            "get_account_summary" -> {
                val monthKey = args["monthKey"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() } ?: LocalDate.now().toString().take(7)
                val summary = operationsRepository.observeLiveMonthlyCalculation(messId, monthKey).first()
                val myBill = summary.bills.firstOrNull { it.memberUid == userUid }
                val myMeals = myBill?.weightedMeals ?: 0.0
                val myMarket = myBill?.marketPayerCredit ?: 0.0
                val myPayments = myBill?.paymentsTotal ?: 0.0
                val myGas = myBill?.gasCharge ?: 0.0
                val myRent = myBill?.rentCharge ?: 0.0
                val myOther = myBill?.otherExpenseShare ?: 0.0
                val myTotalBill = myBill?.totalCharges ?: 0.0
                val myRemaining = myBill?.remainingBalance ?: 0.0
                "[TOOL_RESULT tool=\"get_account_summary\" status=\"success\"] Month $monthKey: messTotalMarket=৳${"%.2f".format(summary.totalMarketExpense)}, messOtherExpenses=৳${"%.2f".format(summary.totalOtherExpenses)}, messTotalMeals=${summary.totalWeightedMeals}, mealRate=৳${"%.2f".format(summary.mealRate)}. Your meals=$myMeals, gasCharge=৳${"%.2f".format(myGas)}, rentCharge=৳${"%.2f".format(myRent)}, otherExpenseShare=৳${"%.2f".format(myOther)}, totalCharges=৳${"%.2f".format(myTotalBill)}, yourBazarCredit=৳${"%.2f".format(myMarket)}, yourCashPaid=৳${"%.2f".format(myPayments)}, yourRemainingBalance=৳${"%.2f".format(myRemaining)} (positive=due, negative=advance)."
            }

            "analyze_meals" -> {
                val fromStr = args["from"]?.jsonPrimitive?.contentOrNull ?: LocalDate.now().withDayOfMonth(1).toString()
                val toStr = args["to"]?.jsonPrimitive?.contentOrNull ?: LocalDate.now().toString()
                val fromDate = runCatching { LocalDate.parse(fromStr) }.getOrElse { LocalDate.now().withDayOfMonth(1) }
                val toDate = runCatching { LocalDate.parse(toStr) }.getOrElse { LocalDate.now() }
                if (fromDate.isAfter(toDate)) {
                    return "[TOOL_RESULT tool=\"analyze_meals\" status=\"error\"] Start date ($fromDate) cannot be after end date ($toDate)."
                }
                val normFrom = fromDate.toString()
                val normTo = toDate.toString()
                val targetArg = args["memberId"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                val targetMember = targetArg?.let { key ->
                    members.firstOrNull { it.uid == key }
                        ?: members.firstOrNull { it.fullName.contains(key, ignoreCase = true) }
                }
                val targetUid = targetMember?.uid ?: targetArg

                val monthKeys = mutableListOf<String>()
                var cursorYm = java.time.YearMonth.from(fromDate)
                val endYm = java.time.YearMonth.from(toDate)
                var ymCount = 0
                while (!cursorYm.isAfter(endYm) && ymCount < 12) {
                    monthKeys.add(cursorYm.toString())
                    cursorYm = cursorYm.plusMonths(1)
                    ymCount++
                }

                val attendance = monthKeys.flatMap { mk ->
                    operationsRepository.observeMonthAttendance(messId, mk).first()
                }.filter { it.dateIso in normFrom..normTo && it.status == AttendanceStatus.PRESENT }
                val purchases = monthKeys.flatMap { mk ->
                    operationsRepository.observeMonthPurchases(messId, mk).first()
                }.filter { it.purchaseDateIso in normFrom..normTo }
                val rangePayments = monthKeys.flatMap { mk ->
                    operationsRepository.observeMonthPayments(messId, mk).first()
                }.filter { it.paymentDateIso in normFrom..normTo }

                val totalMarket = purchases.sumOf { it.totalPrice }
                val totalMessWeightedMeals = attendance.sumOf { it.mealPeriod.weight }
                val mealRate = if (totalMessWeightedMeals > 0.0) totalMarket / totalMessWeightedMeals else 0.0

                if (targetUid != null) {
                    val memberName = targetMember?.fullName ?: targetUid
                    val memberAtt = attendance.filter { it.memberUid == targetUid }
                    val bCount = memberAtt.count { it.mealPeriod == MealPeriod.BREAKFAST }
                    val lCount = memberAtt.count { it.mealPeriod == MealPeriod.LUNCH }
                    val dCount = memberAtt.count { it.mealPeriod == MealPeriod.DINNER }
                    val guestWeighted = memberAtt.filter { it.id.contains("_GUEST_") }.sumOf { it.mealPeriod.weight }
                    val weighted = memberAtt.sumOf { it.mealPeriod.weight }
                    val memberPaidMarket = purchases.filter { it.paidByUid == targetUid }.sumOf { it.totalPrice }
                    val memberCashPaid = rangePayments.filter { it.memberUid == targetUid }.sumOf { it.amount }
                    val estMealCost = weighted * mealRate
                    "[TOOL_RESULT tool=\"analyze_meals\" status=\"success\"] Range $normFrom to $normTo for $memberName: totalWeightedMeals=$weighted (including guestMeals=$guestWeighted; breakfast=$bCount, lunch=$lCount, dinner=$dCount), messTotalMeals=$totalMessWeightedMeals, messMarket=৳${"%.2f".format(totalMarket)}, estMealRate=৳${"%.2f".format(mealRate)}, estMealCost=৳${"%.2f".format(estMealCost)}, memberBazarCredit=৳${"%.2f".format(memberPaidMarket)}, memberCashPaid=৳${"%.2f".format(memberCashPaid)}."
                } else {
                    val perMember = members.filter { it.status == MembershipStatus.ACTIVE }.joinToString("; ") { m ->
                        val w = attendance.filter { it.memberUid == m.uid }.sumOf { it.mealPeriod.weight }
                        "${m.fullName}: $w meals"
                    }
                    "[TOOL_RESULT tool=\"analyze_meals\" status=\"success\"] Range $fromStr to $toStr (Whole Mess): totalWeightedMeals=$totalMessWeightedMeals, totalMarket=৳${"%.2f".format(totalMarket)}, estMealRate=৳${"%.2f".format(mealRate)}. Breakdown: $perMember"
                }
            }

            else -> "[TOOL_RESULT tool=\"$tool\" status=\"error\"] Unknown tool."
        }
    }
}

// ---------------- REPORTS & CSV EXPORT ----------------

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val operationsRepository: OperationsRepository,
    private val messRepository: MessRepository,
    private val messagingAndLogsRepository: MessagingAndLogsRepository,
    private val csvExporter: CsvExporter
) : ViewModel() {

    private val _exportStatus = MutableStateFlow<String?>(null)
    val exportStatus: StateFlow<String?> = _exportStatus.asStateFlow()

    fun observeCalculation(messId: String, monthKey: String) = operationsRepository.observeLiveMonthlyCalculation(messId, monthKey)
    fun observePurchases(messId: String, monthKey: String) = operationsRepository.observeMonthPurchases(messId, monthKey)
    fun observePayments(messId: String, monthKey: String) = operationsRepository.observeMonthPayments(messId, monthKey)
    fun observeAttendance(messId: String, monthKey: String) = operationsRepository.observeMonthAttendance(messId, monthKey)
    fun observeOtherExpenses(messId: String, monthKey: String) = operationsRepository.observeMonthOtherExpenses(messId, monthKey)
    fun observeSnapshots(messId: String) = operationsRepository.observeAllSnapshots(messId)
    fun observeMembers(messId: String) = messRepository.observeAllMembers(messId)
    fun observeAuditLogs(messId: String) = messagingAndLogsRepository.observeAuditLogs(messId)

    fun exportBillsCsv(activityContext: Context, monthKey: String, bills: List<MonthlyBill>) {
        viewModelScope.launch {
            runCatching {
                val uri = csvExporter.exportBillsCsv(monthKey, bills)
                csvExporter.shareCsvUri(activityContext, uri, "MessMate Bills $monthKey")
            }.onSuccess { _exportStatus.value = "Bills CSV ready to share." }
                .onFailure { _exportStatus.value = it.localizedMessage }
        }
    }

    fun exportMarketCsv(activityContext: Context, monthKey: String, purchases: List<MarketPurchase>, members: List<Member>) {
        viewModelScope.launch {
            runCatching {
                val names = members.associate { it.uid to it.fullName }
                val uri = csvExporter.exportMarketCsv(monthKey, purchases, names)
                csvExporter.shareCsvUri(activityContext, uri, "MessMate Market $monthKey")
            }.onSuccess { _exportStatus.value = "Market CSV ready to share." }
                .onFailure { _exportStatus.value = it.localizedMessage }
        }
    }

    fun exportPaymentsCsv(activityContext: Context, monthKey: String, payments: List<Payment>, members: List<Member>) {
        viewModelScope.launch {
            runCatching {
                val names = members.associate { it.uid to it.fullName }
                val uri = csvExporter.exportPaymentsCsv(monthKey, payments, names)
                csvExporter.shareCsvUri(activityContext, uri, "MessMate Payments $monthKey")
            }.onSuccess { _exportStatus.value = "Payments CSV ready to share." }
                .onFailure { _exportStatus.value = it.localizedMessage }
        }
    }

    fun exportAttendanceCsv(activityContext: Context, monthKey: String, records: List<AttendanceRecord>, members: List<Member>) {
        viewModelScope.launch {
            runCatching {
                val names = members.associate { it.uid to it.fullName }
                val uri = csvExporter.exportAttendanceCsv(monthKey, records, names)
                csvExporter.shareCsvUri(activityContext, uri, "MessMate Attendance $monthKey")
            }.onSuccess { _exportStatus.value = "Attendance CSV ready to share." }
                .onFailure { _exportStatus.value = it.localizedMessage }
        }
    }

    fun clearStatus() { _exportStatus.value = null }
}
