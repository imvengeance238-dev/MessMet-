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
import com.messmate.ai.data.repository.MessRepository
import com.messmate.ai.data.repository.MessagingAndLogsRepository
import com.messmate.ai.data.repository.OperationsRepository
import com.messmate.ai.domain.engine.*
import com.messmate.ai.domain.model.*
import com.messmate.ai.util.CsvExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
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
@OptIn(FlowPreview::class)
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

// ---------------- OFFLINE AI PARSER ----------------

@HiltViewModel
class AiParserViewModel @Inject constructor(
    private val parser: OfflineBanglaCommandParser,
    private val messRepository: MessRepository,
    private val operationsRepository: OperationsRepository
) : ViewModel() {

    private val _commandInput = MutableStateFlow("")
    val commandInput: StateFlow<String> = _commandInput.asStateFlow()

    private val _parsedResult = MutableStateFlow<ParsedCommandResult?>(null)
    val parsedResult: StateFlow<ParsedCommandResult?> = _parsedResult.asStateFlow()

    private val _executionFeedback = MutableStateFlow<String?>(null)
    val executionFeedback: StateFlow<String?> = _executionFeedback.asStateFlow()

    fun updateInput(text: String) { _commandInput.value = text }

    fun parseCommand(messId: String) {
        viewModelScope.launch {
            val members = messRepository.observeActiveMembers(messId).first()
            _parsedResult.value = parser.parse(_commandInput.value, members)
        }
    }

    fun confirmAndExecute(messId: String, adminUid: String, adminName: String, members: List<Member>) {
        val result = _parsedResult.value ?: return
        if (!result.isValid) return

        viewModelScope.launch {
            when (result.commandType) {
                ParsedCommandType.MARKET_PURCHASE -> {
                    val payerUid = result.matchedMemberUid ?: adminUid
                    val qty = result.quantity ?: 1.0
                    val total = result.totalPrice ?: 0.0
                    val unitPrice = if (qty > 0.0) total / qty else total
                    operationsRepository.saveMarketPurchase(
                        messId = messId,
                        actorUid = adminUid,
                        actorName = adminName,
                        existingId = null,
                        purchaseDateIso = result.dateIso,
                        itemName = result.itemName ?: "Daily Market",
                        quantity = qty,
                        unit = result.unit ?: "lot",
                        unitPrice = unitPrice,
                        paidByUid = payerUid,
                        notes = "Added via Offline AI Parser"
                    ).onSuccess {
                        _executionFeedback.value = "Market purchase '${it.itemName}' (৳${it.totalPrice}) saved."
                        _parsedResult.value = null
                        _commandInput.value = ""
                    }.onFailure { _executionFeedback.value = it.localizedMessage }
                }

                ParsedCommandType.PAYMENT -> {
                    val targetUid = result.matchedMemberUid ?: return@launch
                    val targetName = result.matchedMemberName ?: members.firstOrNull { it.uid == targetUid }?.fullName ?: "Member"
                    operationsRepository.savePayment(
                        messId = messId,
                        actorUid = adminUid,
                        actorName = adminName,
                        existingId = null,
                        memberUid = targetUid,
                        memberName = targetName,
                        amount = result.totalPrice ?: 0.0,
                        paymentDateIso = result.dateIso,
                        paymentMethod = PaymentMethod.CASH,
                        reference = "AI Parser",
                        notes = result.rawCommand
                    ).onSuccess {
                        _executionFeedback.value = "Payment ৳${it.amount} for $targetName recorded."
                        _parsedResult.value = null
                        _commandInput.value = ""
                    }.onFailure { _executionFeedback.value = it.localizedMessage }
                }

                ParsedCommandType.EXPENSE -> {
                    val activeUids = members.map { it.uid }
                    operationsRepository.saveOtherExpense(
                        messId = messId,
                        actorUid = adminUid,
                        actorName = adminName,
                        existingId = null,
                        expenseName = result.itemName ?: "Other Expense",
                        amount = result.totalPrice ?: 0.0,
                        dateIso = result.dateIso,
                        sharingMethod = ExpenseSharingMethod.EQUAL,
                        assignedMemberUids = activeUids,
                        customShares = emptyMap(),
                        notes = "Added via Offline AI Parser"
                    ).onSuccess {
                        _executionFeedback.value = "Expense '${it.expenseName}' (৳${it.amount}) saved."
                        _parsedResult.value = null
                        _commandInput.value = ""
                    }.onFailure { _executionFeedback.value = it.localizedMessage }
                }

                ParsedCommandType.UNKNOWN -> Unit
            }
        }
    }

    fun dismissPreview() { _parsedResult.value = null }
    fun clearFeedback() { _executionFeedback.value = null }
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

