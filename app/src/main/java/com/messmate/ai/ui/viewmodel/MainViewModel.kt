package com.messmate.ai.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.messmate.ai.data.auth.AuthRepository
import com.messmate.ai.util.OfflineNoticeBus
import com.messmate.ai.util.NetworkUtils
import com.messmate.ai.data.auth.AuthSessionState
import com.messmate.ai.data.local.SettingsDataStore
import com.messmate.ai.data.local.dao.MealRequestDao
import com.messmate.ai.data.local.dao.MessagingDao
import com.messmate.ai.data.local.entity.ChatMessageEntity
import com.messmate.ai.data.remote.MessRealtimeSyncManager
import com.messmate.ai.data.sync.MessBackgroundCheckWorker
import com.messmate.ai.data.repository.MessRepository
import android.content.Context
import com.messmate.ai.BuildConfig
import com.google.firebase.messaging.FirebaseMessaging
import com.messmate.ai.data.remote.SupabaseDataSource
import com.messmate.ai.data.sync.MessLiveNotificationService
import com.messmate.ai.data.sync.SyncManager
import com.messmate.ai.data.update.AppUpdateInfo
import com.messmate.ai.data.update.AppUpdateManager
import com.messmate.ai.data.update.UpdateCheckResult
import com.messmate.ai.data.update.UpdateDownloadState
import com.messmate.ai.ui.components.clampToCurrentMonth
import com.messmate.ai.ui.components.realCurrentMonthKey
import dagger.hilt.android.qualifiers.ApplicationContext
import com.messmate.ai.data.sync.SyncStatusSummary
import com.messmate.ai.domain.engine.RoleManager
import com.messmate.ai.domain.model.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed interface AppEntryDestination {
    data object Splash : AppEntryDestination
    data object Auth : AppEntryDestination
    data object ProfileCompletion : AppEntryDestination
    data object WorkspaceSetup : AppEntryDestination
    data object Home : AppEntryDestination
}

data class SessionUiState(
    val entryDestination: AppEntryDestination = AppEntryDestination.Splash,
    val uid: String? = null,
    val userProfile: UserProfile? = null,
    val activeMess: Mess? = null,
    val currentMember: Member? = null,
    val isCurrentUserAdmin: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val syncStatus: SyncStatusSummary = SyncStatusSummary(),
    val showMonthEndHandoverReminder: Boolean = false,
    val pendingRequestsCount: Int = 0,
    val unreadMessagesCount: Int = 0
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val authRepository: AuthRepository,
    private val messRepository: MessRepository,
    private val settingsDataStore: SettingsDataStore,
    private val syncManager: SyncManager,
    private val appUpdateManager: AppUpdateManager,
    private val realtimeSyncManager: MessRealtimeSyncManager,
    private val roleManager: RoleManager,
    private val supabaseDataSource: SupabaseDataSource,
    private val mealRequestDao: MealRequestDao,
    private val messagingDao: MessagingDao,
    private val notificationHelper: com.messmate.ai.util.NotificationHelper
) : ViewModel() {

    private var lastLiveServiceKey: String? = null
    private val _isHydratingSession = MutableStateFlow(true)
    private val _isSettlingUserData = MutableStateFlow(true)
    @Volatile private var hasReachedHomeOnce = false
    private var lastAutoCheckMs = 0L

    private val _pendingUpdate = MutableStateFlow<AppUpdateInfo?>(null)
    val pendingUpdate: StateFlow<AppUpdateInfo?> = _pendingUpdate.asStateFlow()
    val updateDownloadState: StateFlow<UpdateDownloadState> = appUpdateManager.downloadState

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _updateCheckMessage = MutableStateFlow<String?>(null)
    val updateCheckMessage: StateFlow<String?> = _updateCheckMessage.asStateFlow()

    private val effectiveUidFlow: Flow<Pair<Boolean, String?>> = combine(
        authRepository.observeAuthSessionState(),
        settingsDataStore.lastSignedInUidFlow
    ) { authState, cachedUid ->
        when (authState) {
            is AuthSessionState.Initializing -> true to cachedUid
            is AuthSessionState.Authenticated -> false to authState.uid
            is AuthSessionState.Unauthenticated -> {
                if (!authState.isExplicitSignOut && !cachedUid.isNullOrBlank() && !NetworkUtils.isOnline(appContext)) {
                    false to cachedUid
                } else {
                    false to null
                }
            }
        }
    }.distinctUntilChanged()

    private val profileFlow: Flow<UserProfile?> = effectiveUidFlow.flatMapLatest { (_, uid) ->
        if (uid == null) flowOf(null) else authRepository.observeUserProfile(uid)
    }

    private val messFlow: Flow<Mess?> = profileFlow.flatMapLatest { profile ->
        val messId = profile?.activeMessId
        if (messId.isNullOrBlank()) {
            realtimeSyncManager.stopSync()
            flowOf(null)
        } else {
            realtimeSyncManager.startSync(messId)
            messRepository.observeMess(messId)
        }
    }

    private val pendingReqCountFlow: Flow<Int> = profileFlow.flatMapLatest { profile ->
        val messId = profile?.activeMessId
        if (messId.isNullOrBlank()) flowOf(0) else mealRequestDao.observePendingRequestCount(messId)
    }

    private val unreadMsgsFlow: Flow<List<ChatMessageEntity>> = profileFlow.flatMapLatest { profile ->
        val messId = profile?.activeMessId
        if (profile == null || messId.isNullOrBlank()) flowOf(emptyList())
        else messagingDao.observeUnreadIncomingMessages(messId, profile.uid)
    }

    private val memberFlow: Flow<Member?> = profileFlow.flatMapLatest { profile ->
        val messId = profile?.activeMessId
        if (profile == null || messId.isNullOrBlank()) flowOf(null)
        else messRepository.observeMember(messId, profile.uid)
    }

    val sessionState: StateFlow<SessionUiState> = combine(
        effectiveUidFlow,
        profileFlow,
        messFlow,
        memberFlow,
        settingsDataStore.settingsFlow,
        syncManager.syncStatus,
        pendingReqCountFlow,
        unreadMsgsFlow,
        _isHydratingSession,
        _isSettlingUserData
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val uidPair = values[0] as Pair<Boolean, String?>
        val authInitializing = uidPair.first
        val uid = uidPair.second
        val profile = values[1] as UserProfile?
        val mess = values[2] as Mess?
        val member = values[3] as Member?
        val settings = values[4] as AppSettings
        val syncStatus = values[5] as SyncStatusSummary
        val pendingReqCount = values[6] as Int
        @Suppress("UNCHECKED_CAST")
        val unreadMsgs = values[7] as List<ChatMessageEntity>
        val hydrating = values[8] as Boolean
        val settlingUserData = values[9] as Boolean

        OfflineNoticeBus.isBangla = (settings.language == AppLanguage.BANGLA)

        val waitingForCachedRoomData = uid != null && settlingUserData &&
            (profile == null || (!profile.activeMessId.isNullOrBlank() && mess == null))

        val destination = when {
            (hydrating || authInitializing || waitingForCachedRoomData) && !hasReachedHomeOnce -> AppEntryDestination.Splash
            uid == null -> {
                hasReachedHomeOnce = false
                AppEntryDestination.Auth
            }
            profile == null || !profile.profileCompleted -> {
                hasReachedHomeOnce = false
                AppEntryDestination.ProfileCompletion
            }
            profile.activeMessId.isNullOrBlank() || mess == null -> {
                hasReachedHomeOnce = false
                AppEntryDestination.WorkspaceSetup
            }
            else -> {
                hasReachedHomeOnce = true
                AppEntryDestination.Home
            }
        }
        realtimeSyncManager.updateUserContext(uid, mess?.currentAdminUid, settings.notificationsEnabled)
        val serviceKey = if (mess != null && uid != null && settings.notificationsEnabled) {
            "${mess.id}|$uid|${mess.currentAdminUid}"
        } else null
        if (serviceKey != lastLiveServiceKey) {
            lastLiveServiceKey = serviceKey
            if (serviceKey != null && mess != null && uid != null) {
                MessLiveNotificationService.start(appContext, mess.id, uid, mess.currentAdminUid)
                FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        viewModelScope.launch {
                            supabaseDataSource.registerFcmToken(uid, mess.id, token)
                        }
                    }
                }
            } else {
                MessLiveNotificationService.stop(appContext)
            }
        }
        val isAdmin = roleManager.isCurrentAdmin(mess, uid)
        val today = LocalDate.now()
        val handoverReminder = roleManager.shouldShowMonthEndAdminHandoverReminder(
            dayOfMonth = today.dayOfMonth,
            daysInMonth = today.lengthOfMonth(),
            isCurrentUserAdmin = isAdmin
        )

        SessionUiState(
            entryDestination = destination,
            uid = uid,
            userProfile = profile,
            activeMess = mess,
            currentMember = member,
            isCurrentUserAdmin = isAdmin,
            settings = settings,
            syncStatus = syncStatus,
            showMonthEndHandoverReminder = handoverReminder,
            pendingRequestsCount = if (isAdmin) pendingReqCount else 0,
            unreadMessagesCount = if (uid != null && mess != null) {
                unreadMsgs.count { isAdmin || it.conversationId == "${mess.id}_$uid" }
            } else 0
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SessionUiState()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
    }

    fun setRefreshTheme(mode: RefreshThemeMode) {
        viewModelScope.launch { settingsDataStore.setRefreshTheme(mode) }
    }

    fun setNavbarTheme(mode: NavbarThemeMode) {
        viewModelScope.launch { settingsDataStore.setNavbarTheme(mode) }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { settingsDataStore.setLanguage(language) }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setReducedMotion(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { settingsDataStore.setNotificationsEnabled(enabled) }
    }

    fun setMealCutoffHour(hour: Int) {
        viewModelScope.launch { settingsDataStore.setMealCutoffHour(hour) }
    }

    fun setMealCutoffs(breakfastMin: Int, lunchMin: Int, dinnerMin: Int) {
        viewModelScope.launch { settingsDataStore.setMealCutoffs(breakfastMin, lunchMin, dinnerMin) }
    }

    fun markAiSwipeHintSeen() {
        viewModelScope.launch { settingsDataStore.setHasSeenAiSwipeHint(true) }
    }

    fun setAdminPaymentNumber(number: String) {
        viewModelScope.launch { settingsDataStore.setAdminPaymentNumber(number) }
    }

    init {
        OfflineNoticeBus.init(appContext)
        syncManager.scheduleUpdateChecks()
        MessBackgroundCheckWorker.schedule(appContext)
        checkAppUpdate()
        viewModelScope.launch {
            kotlinx.coroutines.delay(650)
            _isHydratingSession.value = false
        }
        viewModelScope.launch {
            effectiveUidFlow.map { it.second }.distinctUntilChanged().collect { uid ->
                if (uid != null) {
                    _isSettlingUserData.value = true
                    launch {
                        kotlinx.coroutines.delay(1100)
                        _isSettlingUserData.value = false
                    }
                    settingsDataStore.setLastSignedInUid(uid)
                    authRepository.refreshLinkedProviders(uid)
                } else {
                    _isSettlingUserData.value = false
                }
            }
        }
        viewModelScope.launch {
            settingsDataStore.settingsFlow.first().let { s ->
                val clamped = clampToCurrentMonth(s.activeMonthKey)
                if (clamped != s.activeMonthKey) {
                    settingsDataStore.setActiveMonthKey(clamped)
                }
            }
        }
    }

    fun checkAppUpdate(manual: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!manual && now - lastAutoCheckMs < 15_000L) return
        lastAutoCheckMs = now
        viewModelScope.launch {
            val isBangla = sessionState.value.settings.language == AppLanguage.BANGLA
            when (val res = appUpdateManager.checkForUpdateResult()) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _pendingUpdate.value = res.info
                    if (sessionState.value.settings.notificationsEnabled) {
                        notificationHelper.showNotificationOnce(
                            "upd_" + res.info.latestVersion,
                            title = if (isBangla) "নতুন আপডেট পাওয়া গেছে (v${res.info.latestVersion})" else "New Update Available (v${res.info.latestVersion})",
                            body = if (isBangla) "নতুন ভার্সন available, অ্যাপ continue করতে latest ভার্সনটা আপডেট করুন।" else "A new version is available. Please update to the latest version to continue."
                        )
                    }
                }
                UpdateCheckResult.UpToDate -> {
                    _pendingUpdate.value = null
                    if (manual) {
                        _updateCheckMessage.value = if (isBangla) {
                            "আপনি সর্বশেষ ভার্সন (v${BuildConfig.VERSION_NAME}) ব্যবহার করছেন"
                        } else {
                            "You're on the latest version (v${BuildConfig.VERSION_NAME})"
                        }
                    }
                }
                is UpdateCheckResult.Failed -> {
                    if (manual) {
                        _updateCheckMessage.value = if (isBangla) {
                            "আপডেট চেক করা যায়নি — ইন্টারনেট পরীক্ষা করে আবার চেষ্টা করুন।"
                        } else {
                            "Could not check for updates — check your connection and try again."
                        }
                    }
                }
            }
        }
    }

    fun showBannerToast(msg: String) {
        _updateCheckMessage.value = msg
    }

    fun clearUpdateCheckMessage() {
        _updateCheckMessage.value = null
    }

    fun startMandatoryUpdate() {
        val update = _pendingUpdate.value ?: return
        viewModelScope.launch {
            appUpdateManager.downloadAndInstall(update)
        }
    }

    fun markAppTourSeen(seen: Boolean = true) {
        viewModelScope.launch { settingsDataStore.setHasSeenAppTour(seen) }
    }

    fun setActiveMonthKey(monthKey: String) {
        val safeMonth = clampToCurrentMonth(monthKey)
        viewModelScope.launch { settingsDataStore.setActiveMonthKey(safeMonth) }
    }

    fun triggerManualSync() {
        syncManager.scheduleSync()
    }

    fun triggerManualRefresh() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                checkAppUpdate(manual = false)
                syncManager.flushPendingNow()
                realtimeSyncManager.refreshNow()
            } finally {
                _isRefreshing.value = false
            }
        }
    }


    fun observeAllMesses(): Flow<List<Mess>> = messRepository.observeAllMesses()

    fun switchMess(messId: String) {
        val uid = sessionState.value.uid ?: return
        viewModelScope.launch { messRepository.switchActiveMess(uid, messId) }
    }

    fun renameMess(newName: String) {
        val s = sessionState.value
        val messId = s.activeMess?.id ?: return
        val uid = s.uid ?: return
        val name = s.userProfile?.fullName ?: "Admin"
        viewModelScope.launch { messRepository.renameMess(messId, uid, name, newName) }
    }

    fun leaveCurrentMess() {
        val s = sessionState.value
        val messId = s.activeMess?.id ?: return
        val uid = s.uid ?: return
        viewModelScope.launch { messRepository.leaveMess(messId, uid) }
    }

    fun deleteCurrentMess() {
        val s = sessionState.value
        val messId = s.activeMess?.id ?: return
        val uid = s.uid ?: return
        viewModelScope.launch { messRepository.deleteMessWorkspace(messId, uid) }
    }

    fun signOut() {
        realtimeSyncManager.stopSync()
        viewModelScope.launch {
            settingsDataStore.setLastSignedInUid(null)
            authRepository.signOut()
        }
    }

    override fun onCleared() {
        super.onCleared()
        realtimeSyncManager.stopSync()
    }
}
