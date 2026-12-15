package com.messmate.ai.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.messmate.ai.data.auth.AuthRepository
import com.messmate.ai.data.auth.AuthResultState
import com.messmate.ai.data.local.SettingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import com.messmate.ai.data.remote.AiAttachmentDto
import com.messmate.ai.data.remote.AiChatMessageDto
import com.messmate.ai.data.remote.AiSessionSummaryDto
import com.messmate.ai.data.remote.AiContextDto
import com.messmate.ai.data.remote.AiMemberDto
import com.messmate.ai.data.remote.AiWorkerResponse
import com.messmate.ai.data.remote.BanglaAiClient
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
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
        return combine(rawFlows, messagingRepository.observeBazarReminderMessages(messId)) { arr, reminderMsgs ->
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
            val todayReminders = reminderMsgs.filter {
                java.time.Instant.ofEpochMilli(it.sentAt).atZone(todayZone).toLocalDate() == todayLocal
            }
            val morningSent = todayReminders.any {
                java.time.Instant.ofEpochMilli(it.sentAt).atZone(todayZone).hour < 14
            }
            val afternoonSent = todayReminders.any {
                java.time.Instant.ofEpochMilli(it.sentAt).atZone(todayZone).hour >= 14
            }
            val todayMeals = accountingEngine.calculateWeightedMeals(todayAttendance)
            val totalOutstanding = summary.bills.sumOf { maxOf(0.0, it.remainingBalance) }
            val myBill = summary.bills.firstOrNull { it.memberUid == userUid }
            val isClosed = summary.bills.any { it.isClosedSnapshot }
            val pendingList = allRequests.filter { it.status == CancellationRequestStatus.PENDING }
            val sortedMembers = activeMembers.sortedWith(compareBy({ it.fullName.lowercase() }, { it.uid }))
            val dayIndex = LocalDate.now().dayOfYear
            val todayDuty = if (sortedMembers.isNotEmpty()) sortedMembers[dayIndex % sortedMembers.size] else null
            val tomorrowDuty = if (sortedMembers.isNotEmpty()) sortedMembers[(dayIndex + 1) % sortedMembers.size] else null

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
        }.debounce(60).distinctUntilChanged().flowOn(Dispatchers.Default)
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
        viewModelScope.launch {
            operationsRepository.reviewMealCancellationRequest(request, adminUid, adminName, decision)
                .onSuccess { _feedback.value = "Request ${decision.name.lowercase()}." }
                .onFailure { _feedback.value = it.localizedMessage }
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

data class AiChatBubble(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val attachments: List<AiAttachmentDto> = emptyList(),
    val isToolStatus: Boolean = false
)

data class PendingAiToolCall(
    val tool: String,
    val args: JsonObject,
    val confirmText: String
)

data class BanglaAiUiState(
    val sessionId: String = UUID.randomUUID().toString(),
    val messages: List<AiChatBubble> = emptyList(),
    val sessions: List<AiSessionSummaryDto> = emptyList(),
    val pendingAttachments: List<AiAttachmentDto> = emptyList(),
    val pendingToolCall: PendingAiToolCall? = null,
    val isLoading: Boolean = false,
    val isUploadingFile: Boolean = false,
    val isLoadingHistory: Boolean = false,
    val isTranscribing: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class AiParserViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val banglaAiClient: BanglaAiClient,
    private val messRepository: MessRepository,
    private val operationsRepository: OperationsRepository,
    private val settingsDataStore: SettingsDataStore,
    private val accountingEngine: AccountingEngine
) : ViewModel() {

    private val _uiState = MutableStateFlow(BanglaAiUiState())
    val uiState: StateFlow<BanglaAiUiState> = _uiState.asStateFlow()

    private val apiHistory = mutableListOf<AiChatMessageDto>()
    private var lastContext: AiContextDto? = null
    private var lastIsAdmin: Boolean = false
    private var lastMembers: List<Member> = emptyList()

    fun startNewChat() {
        apiHistory.clear()
        _uiState.update {
            BanglaAiUiState(
                sessionId = UUID.randomUUID().toString(),
                sessions = it.sessions
            )
        }
    }


    fun transcribeVoice(audioBytes: ByteArray, mimeType: String = "audio/mp4", onResult: (String) -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isTranscribing = true, errorMessage = null) }
            banglaAiClient.transcribeAudio(audioBytes, mimeType, "bn").onSuccess { txt ->
                _uiState.update { it.copy(isTranscribing = false) }
                if (txt.isNotBlank()) {
                    onResult(txt)
                } else {
                    _uiState.update { it.copy(errorMessage = "ভয়েস থেকে কোনো কথা বোঝা যায়নি, আবার চেষ্টা করুন।") }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isTranscribing = false,
                        errorMessage = err.localizedMessage ?: "ভয়েস ট্রান্সক্রাইব করা যায়নি।"
                    )
                }
            }
        }
    }

    fun dismissError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun loadSessions(userUid: String) {
        if (userUid.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHistory = true) }
            banglaAiClient.listSessions(userUid)
                .onSuccess { list -> _uiState.update { it.copy(sessions = list, isLoadingHistory = false) } }
                .onFailure { _uiState.update { it.copy(isLoadingHistory = false) } }
        }
    }

    fun openSession(userUid: String, sessionId: String) {
        if (userUid.isBlank() || sessionId.isBlank()) return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingHistory = true, errorMessage = null, pendingToolCall = null) }
            banglaAiClient.getSessionMessages(userUid, sessionId)
                .onSuccess { persisted ->
                    apiHistory.clear()
                    val bubbles = persisted.map { m ->
                        val isUser = m.role != "assistant"
                        apiHistory.add(AiChatMessageDto(role = if (isUser) "user" else "assistant", content = m.content))
                        AiChatBubble(
                            id = m.id.ifBlank { UUID.randomUUID().toString() },
                            isUser = isUser,
                            text = m.content,
                            attachments = m.attachments
                        )
                    }
                    _uiState.update {
                        it.copy(
                            sessionId = sessionId,
                            messages = bubbles,
                            pendingAttachments = emptyList(),
                            isLoadingHistory = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLoadingHistory = false,
                            errorMessage = err.localizedMessage ?: "চ্যাট হিস্ট্রি লোড করা যায়নি।"
                        )
                    }
                }
        }
    }

    fun deleteSession(userUid: String, sessionId: String) {
        if (userUid.isBlank() || sessionId.isBlank()) return
        viewModelScope.launch {
            banglaAiClient.deleteSession(userUid, sessionId)
                .onSuccess {
                    val remaining = _uiState.value.sessions.filterNot { it.id == sessionId }
                    if (_uiState.value.sessionId == sessionId) {
                        apiHistory.clear()
                        _uiState.update {
                            BanglaAiUiState(
                                sessionId = UUID.randomUUID().toString(),
                                sessions = remaining
                            )
                        }
                    } else {
                        _uiState.update { it.copy(sessions = remaining) }
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(errorMessage = err.localizedMessage ?: "চ্যাট ডিলিট করা যায়নি।")
                    }
                }
        }
    }

    fun attachFile(userUid: String, fileName: String, mimeType: String, bytes: ByteArray) {
        if (userUid.isBlank() || bytes.isEmpty()) return
        if (bytes.size > 6 * 1024 * 1024) {
            _uiState.update { it.copy(errorMessage = "ফাইল সাইজ সর্বোচ্চ ৬ মেগাবাইট হতে পারবে।") }
            return
        }
        val sid = _uiState.value.sessionId
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingFile = true, errorMessage = null) }
            banglaAiClient.uploadFile(userUid, sid, fileName, mimeType, bytes)
                .onSuccess { att ->
                    runCatching {
                        banglaAiClient.saveFileLocally(appContext, att.id, att.name, bytes)
                    }
                    _uiState.update {
                        it.copy(
                            pendingAttachments = it.pendingAttachments + att,
                            isUploadingFile = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isUploadingFile = false,
                            errorMessage = err.localizedMessage ?: "ফাইল আপলোড করা যায়নি।"
                        )
                    }
                }
        }
    }

    private fun localAttachmentFile(attachment: AiAttachmentDto): java.io.File {
        val safeName = attachment.name.replace(Regex("[^a-zA-Z0-9._-]"), "_")
        return java.io.File(
            java.io.File(appContext.filesDir, "ai_attachments"),
            "${attachment.id}_$safeName"
        )
    }

    fun removePendingAttachment(fileId: String) {
        val removed = _uiState.value.pendingAttachments.firstOrNull { it.id == fileId }
        _uiState.update {
            it.copy(pendingAttachments = it.pendingAttachments.filterNot { a -> a.id == fileId })
        }
        if (removed != null) {
            viewModelScope.launch(Dispatchers.IO) {
                runCatching { localAttachmentFile(removed).delete() }
            }
        }
    }

    fun openAttachment(
        context: Context,
        userUid: String,
        attachment: AiAttachmentDto,
        onReady: (java.io.File, String) -> Unit
    ) {
        viewModelScope.launch {
            val localFile = localAttachmentFile(attachment)
            if (localFile.exists() && localFile.length() > 0L) {
                onReady(localFile, attachment.mimeType)
                return@launch
            }
            banglaAiClient.downloadFileToCache(appContext, userUid, attachment)
                .onSuccess { file ->
                    onReady(file, attachment.mimeType)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "ফাইল খোলা যায়নি।") }
                }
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
        val attachments = _uiState.value.pendingAttachments
        val clean = userText.trim().ifBlank { if (attachments.isNotEmpty()) "সংযুক্ত ফাইলটি দেখুন" else "" }
        if (clean.isBlank() || _uiState.value.isLoading) return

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

        apiHistory.add(AiChatMessageDto(role = "user", content = clean))
        _uiState.update {
            it.copy(
                messages = it.messages + AiChatBubble(isUser = true, text = clean, attachments = attachments),
                pendingAttachments = emptyList(),
                isLoading = true,
                errorMessage = null,
                pendingToolCall = null
            )
        }

        viewModelScope.launch {
            callWorker(ctx, messId, userUid, userName, isAdmin, members, 0, attachments)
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

    private suspend fun callWorker(
        ctx: AiContextDto,
        messId: String,
        userUid: String,
        userName: String,
        isAdmin: Boolean,
        members: List<Member>,
        toolDepth: Int = 0,
        attachments: List<AiAttachmentDto> = emptyList()
    ) {
        val result = banglaAiClient.sendChat(apiHistory.toList(), ctx, attachments)
        result.onSuccess { response ->
            when (response) {
                is AiWorkerResponse.Message -> {
                    apiHistory.add(AiChatMessageDto(role = "assistant", content = response.text))
                    _uiState.update {
                        it.copy(
                            messages = it.messages + AiChatBubble(isUser = false, text = response.text),
                            isLoading = false
                        )
                    }
                    loadSessions(userUid)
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
                        callWorker(ctx, messId, userUid, userName, isAdmin, members, toolDepth + 1)
                    } else if (toolDepth >= 2) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                errorMessage = "AI উত্তর তৈরি করতে বেশি ধাপ নিচ্ছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
                            )
                        }
                    } else if (isAdmin && response.tool == "send_meal_off_request") {
                        val fromDate = response.args["fromDate"]?.jsonPrimitive?.contentOrNull ?: LocalDate.now().toString()
                        val toDate = response.args["toDate"]?.jsonPrimitive?.contentOrNull ?: fromDate
                        val convertedArgs = kotlinx.serialization.json.buildJsonObject {
                            put("memberId", kotlinx.serialization.json.JsonPrimitive(userUid))
                            put("date", kotlinx.serialization.json.JsonPrimitive(fromDate))
                            put("fromDate", kotlinx.serialization.json.JsonPrimitive(fromDate))
                            put("toDate", kotlinx.serialization.json.JsonPrimitive(toDate))
                            response.args["meals"]?.let { put("meals", it) }
                            val firstMeal = runCatching {
                                response.args["meals"]?.jsonArray?.firstOrNull()?.jsonPrimitive?.contentOrNull
                            }.getOrNull() ?: response.args["meal"]?.jsonPrimitive?.contentOrNull
                            if (!firstMeal.isNullOrBlank()) {
                                put("meal", kotlinx.serialization.json.JsonPrimitive(firstMeal))
                            }
                            put("on", kotlinx.serialization.json.JsonPrimitive(false))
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
            _uiState.update {
                it.copy(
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
                val paidBy = args["paidBy"]?.jsonPrimitive?.contentOrNull ?: ""
                val payer = members.firstOrNull { it.uid == paidBy }
                    ?: return "[TOOL_RESULT tool=\"add_bazar\" status=\"error\"] Invalid paidBy memberId."
                val items = args["items"]?.jsonArray ?: emptyList()
                if (items.isEmpty()) {
                    return "[TOOL_RESULT tool=\"add_bazar\" status=\"error\"] No items provided."
                }
                var savedCount = 0
                var totalAmount = 0.0
                for (el in items) {
                    val obj = el.jsonObject
                    val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: "Bazar Item"
                    val qty = obj["quantity"]?.jsonPrimitive?.doubleOrNull ?: 1.0
                    val unit = obj["unit"]?.jsonPrimitive?.contentOrNull ?: "pc"
                    val unitPrice = obj["unitPrice"]?.jsonPrimitive?.doubleOrNull ?: 0.0
                    val res = operationsRepository.saveMarketPurchase(
                        messId = messId,
                        actorUid = userUid,
                        actorName = userName,
                        existingId = null,
                        purchaseDateIso = date,
                        itemName = name,
                        quantity = qty,
                        unit = unit,
                        unitPrice = unitPrice,
                        paidByUid = payer.uid,
                        notes = "Added via Bangla AI"
                    )
                    if (res.isSuccess) {
                        savedCount++
                        totalAmount += res.getOrNull()?.totalPrice ?: (qty * unitPrice)
                    } else {
                        return "[TOOL_RESULT tool=\"add_bazar\" status=\"error\"] ${res.exceptionOrNull()?.message}"
                    }
                }
                "[TOOL_RESULT tool=\"add_bazar\" status=\"success\"] Saved $savedCount item(s) totaling ৳${"%.2f".format(totalAmount)} under ${payer.fullName} on $date."
            }

            "set_meal" -> {
                if (!isAdmin) {
                    return "[TOOL_RESULT tool=\"set_meal\" status=\"error\"] Permission denied: Only Mess Admin can toggle meals. Suggest send_meal_off_request instead."
                }
                val targetUid = args["memberId"]?.jsonPrimitive?.contentOrNull ?: ""
                val target = members.firstOrNull { it.uid == targetUid }
                    ?: return "[TOOL_RESULT tool=\"set_meal\" status=\"error\"] Member not found."
                val fromStr = args["fromDate"]?.jsonPrimitive?.contentOrNull
                    ?: args["date"]?.jsonPrimitive?.contentOrNull
                    ?: LocalDate.now().toString()
                val toStr = args["toDate"]?.jsonPrimitive?.contentOrNull ?: fromStr

                val mealsFromArray = runCatching {
                    args["meals"]?.jsonArray?.mapNotNull { el ->
                        runCatching { MealPeriod.valueOf((el.jsonPrimitive.contentOrNull ?: "").uppercase()) }.getOrNull()
                    }
                }.getOrNull().orEmpty()

                val mealsToUpdate = if (mealsFromArray.isNotEmpty()) {
                    mealsFromArray
                } else {
                    val mealStr = args["meal"]?.jsonPrimitive?.contentOrNull ?: "LUNCH"
                    val meal = runCatching { MealPeriod.valueOf(mealStr.uppercase()) }.getOrNull()
                        ?: return "[TOOL_RESULT tool=\"set_meal\" status=\"error\"] Invalid meal period: $mealStr"
                    listOf(meal)
                }

                val on = args["on"]?.jsonPrimitive?.booleanOrNull
                    ?: args["status"]?.jsonPrimitive?.contentOrNull?.let {
                        !it.equals("OFF", ignoreCase = true) && !it.equals("ABSENT", ignoreCase = true)
                    }
                    ?: true
                val status = if (on) AttendanceStatus.PRESENT else AttendanceStatus.ABSENT

                val start = runCatching { LocalDate.parse(fromStr) }.getOrElse { LocalDate.now() }
                val end = runCatching { LocalDate.parse(toStr) }.getOrElse { start }
                var d = start
                var updatedCount = 0
                while (!d.isAfter(end) && updatedCount < 42) {
                    for (meal in mealsToUpdate) {
                        val res = operationsRepository.setAttendance(
                            messId = messId,
                            actorUid = userUid,
                            actorName = userName,
                            memberUid = target.uid,
                            memberName = target.fullName,
                            dateIso = d.toString(),
                            mealPeriod = meal,
                            status = status
                        )
                        if (res.isSuccess) {
                            updatedCount++
                        } else {
                            return "[TOOL_RESULT tool=\"set_meal\" status=\"error\"] ${res.exceptionOrNull()?.message}"
                        }
                    }
                    d = d.plusDays(1)
                }

                if (updatedCount == 1 && fromStr == toStr && mealsToUpdate.size == 1) {
                    "[TOOL_RESULT tool=\"set_meal\" status=\"success\"] ${target.fullName}'s ${mealsToUpdate.first().name} on $fromStr set to ${status.name}."
                } else {
                    "[TOOL_RESULT tool=\"set_meal\" status=\"success\"] ${target.fullName}'s $updatedCount meal(s) ($fromStr to $toStr) set to ${status.name}."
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
                val start = runCatching { LocalDate.parse(fromStr) }.getOrElse { LocalDate.now() }
                val end = runCatching { LocalDate.parse(toStr) }.getOrElse { start }
                var d = start
                var count = 0
                while (!d.isAfter(end) && count < 42) {
                    for (m in mealsArr) {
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
                    d = d.plusDays(1)
                }
                "[TOOL_RESULT tool=\"send_meal_off_request\" status=\"success\"] Sent $count meal cancellation request(s) to Admin ($fromStr to $toStr)."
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
                val key = args["key"]?.jsonPrimitive?.contentOrNull ?: ""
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
                    else -> "[TOOL_RESULT tool=\"change_setting\" status=\"error\"] Unknown setting key: $key"
                }
            }

            "analyze_meals" -> {
                val fromStr = args["from"]?.jsonPrimitive?.contentOrNull ?: LocalDate.now().withDayOfMonth(1).toString()
                val toStr = args["to"]?.jsonPrimitive?.contentOrNull ?: LocalDate.now().toString()
                val targetUid = args["memberId"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
                val monthKey = fromStr.take(7)

                val attendance = operationsRepository.observeMonthAttendance(messId, monthKey).first()
                    .filter { it.dateIso in fromStr..toStr && it.status == AttendanceStatus.PRESENT }
                val purchases = operationsRepository.observeMonthPurchases(messId, monthKey).first()
                    .filter { it.purchaseDateIso in fromStr..toStr }
                val totalMarket = purchases.sumOf { it.totalPrice }
                val totalMessWeightedMeals = attendance.sumOf { it.mealPeriod.weight }
                val mealRate = if (totalMessWeightedMeals > 0.0) totalMarket / totalMessWeightedMeals else 0.0

                if (targetUid != null) {
                    val memberName = members.firstOrNull { it.uid == targetUid }?.fullName ?: targetUid
                    val memberAtt = attendance.filter { it.memberUid == targetUid }
                    val bCount = memberAtt.count { it.mealPeriod == MealPeriod.BREAKFAST }
                    val lCount = memberAtt.count { it.mealPeriod == MealPeriod.LUNCH }
                    val dCount = memberAtt.count { it.mealPeriod == MealPeriod.DINNER }
                    val guestWeighted = memberAtt.filter { it.id.contains("_GUEST_") }.sumOf { it.mealPeriod.weight }
                    val weighted = memberAtt.sumOf { it.mealPeriod.weight }
                    val memberPaidMarket = purchases.filter { it.paidByUid == targetUid }.sumOf { it.totalPrice }
                    val memberCashPaid = operationsRepository.observeMonthPayments(messId, monthKey).first()
                        .filter { it.memberUid == targetUid }.sumOf { it.amount }
                    val estMealCost = weighted * mealRate
                    "[TOOL_RESULT tool=\"analyze_meals\" status=\"success\"] Range $fromStr to $toStr for $memberName: totalWeightedMeals=$weighted (including guestMeals=$guestWeighted; breakfast=$bCount, lunch=$lCount, dinner=$dCount), messTotalMeals=$totalMessWeightedMeals, messMarket=৳${"%.2f".format(totalMarket)}, estMealRate=৳${"%.2f".format(mealRate)}, estMealCost=৳${"%.2f".format(estMealCost)}, memberBazarCredit=৳${"%.2f".format(memberPaidMarket)}, memberCashPaid=৳${"%.2f".format(memberCashPaid)}."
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
