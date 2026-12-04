package com.messmate.ai.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.messmate.ai.data.auth.AuthRepository
import com.messmate.ai.data.local.SettingsDataStore
import com.messmate.ai.data.remote.MessRealtimeSyncManager
import com.messmate.ai.data.repository.MessRepository
import android.content.Context
import com.messmate.ai.data.sync.MessLiveNotificationService
import com.messmate.ai.data.sync.SyncManager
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
    val showMonthEndHandoverReminder: Boolean = false
)

@HiltViewModel
@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val authRepository: AuthRepository,
    private val messRepository: MessRepository,
    private val settingsDataStore: SettingsDataStore,
    private val syncManager: SyncManager,
    private val realtimeSyncManager: MessRealtimeSyncManager,
    private val roleManager: RoleManager
) : ViewModel() {

    private var lastLiveServiceKey: String? = null

    private val profileFlow: Flow<UserProfile?> = authRepository.observeAuthUid().flatMapLatest { uid ->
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

    private val memberFlow: Flow<Member?> = profileFlow.flatMapLatest { profile ->
        val messId = profile?.activeMessId
        if (profile == null || messId.isNullOrBlank()) flowOf(null)
        else messRepository.observeMember(messId, profile.uid)
    }

    val sessionState: StateFlow<SessionUiState> = combine(
        authRepository.observeAuthUid(),
        profileFlow,
        messFlow,
        memberFlow,
        settingsDataStore.settingsFlow,
        syncManager.syncStatus
    ) { values ->
        val uid = values[0] as String?
        val profile = values[1] as UserProfile?
        val mess = values[2] as Mess?
        val member = values[3] as Member?
        val settings = values[4] as AppSettings
        val syncStatus = values[5] as SyncStatusSummary

        val destination = when {
            uid == null -> AppEntryDestination.Auth
            profile == null || !profile.profileCompleted -> AppEntryDestination.ProfileCompletion
            profile.activeMessId.isNullOrBlank() || mess == null -> AppEntryDestination.WorkspaceSetup
            else -> AppEntryDestination.Home
        }
        realtimeSyncManager.updateUserContext(uid, mess?.currentAdminUid, settings.notificationsEnabled)
        val serviceKey = if (mess != null && uid != null && settings.notificationsEnabled) {
            "${mess.id}|$uid|${mess.currentAdminUid}"
        } else null
        if (serviceKey != lastLiveServiceKey) {
            lastLiveServiceKey = serviceKey
            if (serviceKey != null && mess != null) {
                MessLiveNotificationService.start(appContext, mess.id, uid, mess.currentAdminUid)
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
            showMonthEndHandoverReminder = handoverReminder
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SessionUiState()
    )

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { settingsDataStore.setThemeMode(mode) }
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

    init {
        viewModelScope.launch {
            settingsDataStore.settingsFlow.first().let { s ->
                val clamped = clampToCurrentMonth(s.activeMonthKey)
                if (clamped != s.activeMonthKey) {
                    settingsDataStore.setActiveMonthKey(clamped)
                }
            }
        }
    }

    fun setActiveMonthKey(monthKey: String) {
        val safeMonth = clampToCurrentMonth(monthKey)
        viewModelScope.launch { settingsDataStore.setActiveMonthKey(safeMonth) }
    }

    fun triggerManualSync() {
        syncManager.scheduleSync()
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
        viewModelScope.launch { authRepository.signOut() }
    }

    override fun onCleared() {
        super.onCleared()
        realtimeSyncManager.stopSync()
    }
}
