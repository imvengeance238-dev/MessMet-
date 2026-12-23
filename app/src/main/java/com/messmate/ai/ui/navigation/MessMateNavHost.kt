package com.messmate.ai.ui.navigation

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntOffset
import com.messmate.ai.domain.model.NavbarThemeMode
import kotlin.math.roundToInt
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.messmate.ai.util.OfflineNoticeBus
import com.messmate.ai.ui.theme.LocalReducedMotion
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.paging.compose.collectAsLazyPagingItems
import com.messmate.ai.domain.engine.MonthlyCalculationSummary
import com.messmate.ai.domain.model.MemberRole
import com.messmate.ai.domain.model.RefreshThemeMode
import com.messmate.ai.ui.components.LiquidGlassBackdrop
import com.messmate.ai.ui.components.LocalTopBarOverlayHeight
import com.messmate.ai.ui.components.applyGlassLookPreset
import com.messmate.ai.ui.components.GlassLookStore
import com.messmate.ai.ui.components.LocalAnimatedCardKeys
import com.messmate.ai.ui.components.elasticLiquidTouch
import com.messmate.ai.ui.components.LiquidGlassIndication
import com.messmate.ai.ui.components.LiquidGlassPullIndicator
import com.messmate.ai.ui.components.LiquidGlassToastBanner
import com.messmate.ai.ui.components.MandatoryUpdateOverlay
import com.messmate.ai.ui.components.SpotlightAppTourOverlay
import com.messmate.ai.ui.components.ProfileAvatar
import com.messmate.ai.ui.components.shiftMonthKey
import com.messmate.ai.ui.screens.*
import com.messmate.ai.ui.theme.LocalGlassPalette
import com.messmate.ai.ui.theme.LocalStrings
import com.messmate.ai.ui.viewmodel.*

@Composable
fun MessMateAppRoot(
    mainViewModel: MainViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    val pendingUpdate by mainViewModel.pendingUpdate.collectAsStateWithLifecycle()
    val updateDownloadState by mainViewModel.updateDownloadState.collectAsStateWithLifecycle()
    val offlineNotice by OfflineNoticeBus.notice.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reducedMotion = LocalReducedMotion.current

    var wasInBackground by remember { mutableStateOf(false) }
    var resumeRevealTick by remember { mutableIntStateOf(0) }
    val resumeVeilAlpha = remember { Animatable(0f) }
    val resumeContentScale = remember { Animatable(1f) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_STOP -> wasInBackground = true
                Lifecycle.Event.ON_START -> {
                    if (wasInBackground) {
                        wasInBackground = false
                        resumeRevealTick++
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(resumeRevealTick) {
        if (resumeRevealTick > 0 && !reducedMotion && session.entryDestination != AppEntryDestination.Splash) {
            resumeVeilAlpha.snapTo(1f)
            resumeContentScale.snapTo(0.985f)
            coroutineScope {
                launch {
                    resumeVeilAlpha.animateTo(0f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
                }
                launch {
                    resumeContentScale.animateTo(1f, spring(dampingRatio = 0.88f, stiffness = 480f))
                }
            }
        }
    }

    LaunchedEffect(offlineNotice) {
        if (!offlineNotice.isNullOrBlank()) {
            delay(2800)
            OfflineNoticeBus.clear()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = resumeContentScale.value
                    scaleY = resumeContentScale.value
                }
        ) {
        AnimatedContent(
            targetState = session.entryDestination,
            transitionSpec = {
                (fadeIn(tween(340)) + scaleIn(initialScale = 0.96f, animationSpec = tween(360))) togetherWith
                    (fadeOut(tween(220)) + scaleOut(targetScale = 1.04f, animationSpec = tween(220)))
            },
            label = "root_transition"
        ) { dest ->
            when (dest) {
                AppEntryDestination.Splash -> SplashScreen()

                AppEntryDestination.Auth -> AuthScreen(
                    uiState = authUiState,
                    currentLanguage = session.settings.language,
                    onLanguageChange = mainViewModel::setLanguage,
                    onLogin = authViewModel::loginWithEmail,
                    onRegister = authViewModel::registerWithEmail,
                    onGoogleSignIn = { authViewModel.signInWithGoogle(context) },
                    onForgotPassword = authViewModel::sendPasswordReset,
                    onDismissMessage = authViewModel::clearMessages
                )

                AppEntryDestination.ProfileCompletion -> ProfileCompletionScreen(
                    uid = session.uid.orEmpty(),
                    existingProfile = session.userProfile,
                    uiState = authUiState,
                    onSaveProfile = { name, email, phone, photo ->
                        authViewModel.completeProfile(session.uid.orEmpty(), name, email, phone, photo)
                    },
                    onSignOut = mainViewModel::signOut
                )

                AppEntryDestination.WorkspaceSetup -> session.userProfile?.let { profile ->
                    WorkspaceSetupScreen(
                        profile = profile,
                        uiState = authUiState,
                        onCreateMess = { messName -> authViewModel.createMessWorkspace(messName, profile) },
                        onJoinMess = { code -> authViewModel.joinMessByCode(code, profile) },
                        onSignOut = mainViewModel::signOut
                    )
                }

                AppEntryDestination.Home -> {
                    val mess = session.activeMess
                    val profile = session.userProfile
                    if (mess != null && profile != null) {
                        AuthenticatedMainScaffold(
                            session = session,
                            messId = mess.id,
                            userUid = profile.uid,
                            userName = profile.fullName,
                            mainViewModel = mainViewModel,
                            authViewModel = authViewModel
                        )
                    }
                }
            }
        }
        }
        if (resumeVeilAlpha.value > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = resumeVeilAlpha.value }
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF2DD4BF).copy(alpha = 0.24f),
                                Color(0xFF0A1D24).copy(alpha = 0.52f),
                                Color(0xFF061116).copy(alpha = 0.76f)
                            )
                        )
                    )
            )
        }
        LiquidGlassToastBanner(message = offlineNotice)
        pendingUpdate?.let { update ->
            BackHandler(enabled = true) {}
            MandatoryUpdateOverlay(
                update = update,
                downloadState = updateDownloadState,
                language = session.settings.language,
                onUpdateClick = mainViewModel::startMandatoryUpdate
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedMainScaffold(
    session: SessionUiState,
    messId: String,
    userUid: String,
    userName: String,
    mainViewModel: MainViewModel,
    authViewModel: AuthViewModel
) {
    val navController = rememberNavController()
    var showManualAppTour by remember { mutableStateOf(false) }
    var activeTourTargetKey by remember { mutableStateOf<String?>(null) }
    val tourTargets = remember { mutableStateMapOf<String, Rect>() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "dashboard"
    val monthKey = session.settings.activeMonthKey
    val isAdmin = session.isCurrentUserAdmin
    val context = LocalContext.current
    val s = LocalStrings.current
    val isRefreshing by mainViewModel.isRefreshing.collectAsStateWithLifecycle()
    val ptrState = rememberPullToRefreshState()
    val updateCheckMessage by mainViewModel.updateCheckMessage.collectAsStateWithLifecycle()
    // Always start on Home ("dashboard") on a fresh cold launch (when cleared from recents).
    // Warm resumes from the recent-tasks list keep the active in-memory screen automatically.
    val navPrefs = remember { context.getSharedPreferences("messmate_nav_state", Context.MODE_PRIVATE) }
    LaunchedEffect(Unit) {
        navPrefs.edit().remove("last_route").apply()
    }

    LaunchedEffect(updateCheckMessage) {
        if (updateCheckMessage != null) {
            kotlinx.coroutines.delay(2800)
            mainViewModel.clearUpdateCheckMessage()
        }
    }

    val sharedDashVm: DashboardViewModel = hiltViewModel()
    val sharedAttVm: AttendanceAndRequestsViewModel = hiltViewModel()
    val sharedMarketVm: MarketAndExpensesViewModel = hiltViewModel()
    val sharedBillsVm: PaymentsAndBillingViewModel = hiltViewModel()
    val sharedMsgVm: MessagingViewModel = hiltViewModel()

    val hotDashState by remember(messId, userUid, monthKey) {
        sharedDashVm.observeDashboard(messId, userUid, monthKey)
    }.collectAsStateWithLifecycle(initialValue = DashboardUiState(monthKey = monthKey))
    val hotAllMembers by remember(messId) {
        sharedMarketVm.observeMembers(messId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val hotMarketPurchases by remember(messId, monthKey) {
        sharedMarketVm.observePurchases(messId, monthKey)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val hotBillsSummary by remember(messId, monthKey) {
        sharedBillsVm.observeCalculation(messId, monthKey)
    }.collectAsStateWithLifecycle(
        initialValue = MonthlyCalculationSummary(monthKey, 0.0, 0.0, 0.0, 500.0, 0.0, 0.0, emptyList())
    )
    val hotBillsSnapshot by remember(messId, monthKey) {
        sharedBillsVm.observeSnapshot(messId, monthKey)
    }.collectAsStateWithLifecycle(initialValue = null)
    val hotAdminInbox by remember(messId) {
        sharedMsgVm.observeAdminInbox(messId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val hotAttDateIso by sharedAttVm.selectedDateIso.collectAsStateWithLifecycle()
    val hotAttDateAttendance by remember(messId, hotAttDateIso) {
        sharedAttVm.observeDateAttendance(messId, hotAttDateIso)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val hotAllRequests by remember(messId) {
        sharedAttVm.observeAllRequests(messId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())
    val pendingUpdate by mainViewModel.pendingUpdate.collectAsStateWithLifecycle()
    val hotAuditLogs by remember(messId) {
        sharedMsgVm.observeAuditLogs(messId)
    }.collectAsStateWithLifecycle(initialValue = emptyList())

    var showQuickMenu by remember { mutableStateOf(false) }
    var quickMenuRendered by remember { mutableStateOf(false) }
    val quickMenuScale = remember { Animatable(0f) }
    val quickMenuAlpha = remember { Animatable(0f) }
    LaunchedEffect(showQuickMenu) {
        if (showQuickMenu) {
            quickMenuRendered = true
            quickMenuScale.snapTo(0.14f)
            quickMenuAlpha.snapTo(0f)
            coroutineScope {
                launch { quickMenuAlpha.animateTo(1f, tween(180, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f))) }
                launch { quickMenuScale.animateTo(1f, spring(dampingRatio = 0.46f, stiffness = 250f)) }
            }
        } else if (quickMenuRendered) {
            quickMenuScale.animateTo(1.07f, tween(75, easing = FastOutSlowInEasing))
            coroutineScope {
                launch { quickMenuScale.animateTo(0.08f, tween(240, easing = CubicBezierEasing(0.32f, 0f, 0.2f, 1f))) }
                launch { quickMenuAlpha.animateTo(0f, tween(210, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) }
            }
            quickMenuRendered = false
        }
    }


    var showQuickCutoffDialog by remember { mutableStateOf(false) }

    val topLevelRoutes = setOf("dashboard", "attendance", "market", "bills", "messages")
    val isTopLevel = currentRoute in topLevelRoutes

    val screenTitle = when {
        currentRoute == "dashboard" -> s.appName
        currentRoute == "attendance" -> s.navMeals
        currentRoute == "market" -> s.navMarket
        currentRoute == "bills" -> s.navBills
        currentRoute == "messages" -> s.navMessages
        currentRoute == "members" -> s.members
        currentRoute.startsWith("member_details") -> s.members
        currentRoute == "expenses" -> s.expenses
        currentRoute == "payments" -> s.payments
        currentRoute == "reports" -> s.reports
        currentRoute == "notifications" -> if (session.settings.language == com.messmate.ai.domain.model.AppLanguage.BANGLA) "নোটিফিকেশন" else "Notifications"
        currentRoute == "ai_parser" -> "AI Mate" 
        currentRoute == "settings" -> s.settingsTitle
        currentRoute == "profile" -> s.profileTitle
        else -> s.appName
    }

    val bottomItems = listOf(
        Triple("dashboard", s.navHome, Icons.Outlined.Dashboard),
        Triple("attendance", s.navMeals, Icons.Outlined.Restaurant),
        Triple("market", s.navMarket, Icons.Outlined.ShoppingBasket),
        Triple("bills", s.navBills, Icons.Outlined.Receipt),
        Triple("messages", s.navMessages, Icons.Outlined.Forum)
    )

    LaunchedEffect(session.settings.hasSeenAppTour) {
        if (!session.settings.hasSeenAppTour) {
            showManualAppTour = true
            mainViewModel.markAppTourSeen(true)
        }
    }

    LaunchedEffect(context) {
        GlassLookStore.load(context)
    }
    val effectiveGlass = applyGlassLookPreset(LocalGlassPalette.current, GlassLookStore.currentPreset)

    CompositionLocalProvider(
        LocalGlassPalette provides effectiveGlass,
        LocalIndication provides LiquidGlassIndication
    ) {
    LiquidGlassBackdrop {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {},
            bottomBar = {
                val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                if (!imeVisible && currentRoute != "ai_parser" && currentRoute != "settings") {
                    val glass = LocalGlassPalette.current
                    val primaryCol = MaterialTheme.colorScheme.primary
                    val navigateToTab: (String) -> Unit = { targetRoute ->
                        if (targetRoute == "dashboard") {
                            if (!navController.popBackStack("dashboard", inclusive = false)) {
                                navController.navigate("dashboard") {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        } else {
                            navController.navigate(targetRoute) {
                                popUpTo("dashboard") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        var navWidthPx by remember { mutableIntStateOf(1) }
                        var dragX by remember { mutableFloatStateOf(0f) }
                        var isDraggingNav by remember { mutableStateOf(false) }
                        val navHaptic = LocalHapticFeedback.current
                        val activeNavIdx = bottomItems.indexOfFirst { it.first == currentRoute }.coerceAtLeast(0)
                        val dragTargetIdx = if (isDraggingNav && navWidthPx > 0) {
                            val cellW = navWidthPx.toFloat() / bottomItems.size.coerceAtLeast(1)
                            ((activeNavIdx * cellW + dragX + cellW * 0.5f) / cellW).toInt().coerceIn(0, bottomItems.lastIndex)
                        } else activeNavIdx

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .onSizeChanged { navWidthPx = it.width.coerceAtLeast(1) }
                                .pointerInput(bottomItems, currentRoute) {
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            isDraggingNav = true
                                            dragX = 0f
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            change.consume()
                                            dragX += dragAmount
                                        },
                                        onDragEnd = {
                                            val cellW = navWidthPx.toFloat() / bottomItems.size.coerceAtLeast(1)
                                            val targetIdx = ((activeNavIdx * cellW + dragX + cellW * 0.5f) / cellW).toInt().coerceIn(0, bottomItems.lastIndex)
                                            isDraggingNav = false
                                            dragX = 0f
                                            val targetRoute = bottomItems[targetIdx].first
                                            if (targetRoute != currentRoute) {
                                                navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                navigateToTab(targetRoute)
                                            }
                                        },
                                        onDragCancel = {
                                            isDraggingNav = false
                                            dragX = 0f
                                        }
                                    )
                                },
                            shape = RoundedCornerShape(GlassLookStore.currentPreset.navCornerDp.dp),
                            color = glass.glassSurfaceElevated.copy(alpha = 0.92f),
                            border = BorderStroke(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(glass.glassBorderTop, glass.glassBorderBottom)
                                )
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                bottomItems.forEachIndexed { idx, (route, label, icon) ->
                                    val selected = idx == dragTargetIdx
                                    val badgeCount = when (route) {
                                        "attendance" -> session.pendingRequestsCount
                                        "messages" -> session.unreadMessagesCount
                                        else -> 0
                                    }
                                    val itemColor = if (selected) primaryCol else MaterialTheme.colorScheme.onSurfaceVariant
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .onGloballyPositioned {
                                                if (showManualAppTour) {
                                                    val b = it.boundsInRoot()
                                                    if (tourTargets["nav_$route"] != b) tourTargets["nav_$route"] = b
                                                }
                                            }
                                            .clip(RoundedCornerShape(22.dp))
                                            .background(
                                                if (selected) primaryCol.copy(alpha = 0.18f)
                                                else Color.Transparent
                                            )
                                            .clickable { navigateToTab(route) }
                                            .padding(vertical = 7.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        if (route == "messages" && badgeCount > 0) {
                                            Box {
                                                Icon(icon, contentDescription = label, tint = itemColor)
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.TopEnd)
                                                        .size(9.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF10B981))
                                                )
                                            }
                                        } else if (badgeCount > 0) {
                                            BadgedBox(badge = { Badge { Text(if (badgeCount > 99) "99+" else "$badgeCount") } }) {
                                                Icon(icon, contentDescription = label, tint = itemColor)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = label, tint = itemColor)
                                        }
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = itemColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }

                        val morphProgress by animateFloatAsState(
                            targetValue = if (showQuickMenu) 1f else 0f,
                            animationSpec = spring(dampingRatio = 0.46f, stiffness = 270f),
                            label = "fabMorph"
                        )
                        val bouncePulse = remember { androidx.compose.animation.core.Animatable(1f) }
                        val navFabScope = rememberCoroutineScope()
                        val fabTint = if (showQuickMenu) primaryCol else MaterialTheme.colorScheme.onSurface
                        Surface(
                            onClick = {
                                showQuickMenu = !showQuickMenu
                                navFabScope.launch {
                                    bouncePulse.snapTo(0.84f)
                                    bouncePulse.animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(dampingRatio = 0.42f, stiffness = 280f)
                                    )
                                }
                            },
                            shape = CircleShape,
                            color = if (showQuickMenu) primaryCol.copy(alpha = 0.24f) else glass.glassSurfaceElevated.copy(alpha = 0.90f),
                            border = BorderStroke(
                                1.dp,
                                Brush.verticalGradient(
                                    listOf(glass.glassBorderTop, glass.glassBorderBottom)
                                )
                            ),
                            modifier = Modifier
                                .size(54.dp)
                                .graphicsLayer {
                                    scaleX = bouncePulse.value
                                    scaleY = bouncePulse.value
                                }
                                .elasticLiquidTouch(maxDragDp = 6f, cancelOnScroll = false)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                androidx.compose.foundation.Canvas(modifier = Modifier.size(22.dp)) {
                                    val w = size.width
                                    val h = size.height
                                    val cx = w / 2f
                                    val cy = h / 2f
                                    val p = morphProgress.coerceIn(0f, 1f)
                                    // Mid-transition outward spread peak (0 -> 1 -> 0)
                                    val spread = kotlin.math.sin(p * kotlin.math.PI).toFloat()
                                    val strokeW = 2.4.dp.toPx()
                                    val halfLen = w * 0.40f
                                    val cap = androidx.compose.ui.graphics.StrokeCap.Round

                                    if (p < 0.5f) {
                                        val k = p * 2f
                                        val gap = h * (0.28f + 0.16f * spread)
                                        val sideAlpha = (1f - k).coerceIn(0f, 1f)
                                        // Top line spreads upward & fades
                                        drawLine(
                                            color = fabTint.copy(alpha = sideAlpha),
                                            start = androidx.compose.ui.geometry.Offset(cx - halfLen * (1f + 0.20f * spread), cy - gap),
                                            end = androidx.compose.ui.geometry.Offset(cx + halfLen * (1f + 0.20f * spread), cy - gap),
                                            strokeWidth = strokeW,
                                            cap = cap
                                        )
                                        // Middle line stays centered
                                        drawLine(
                                            color = fabTint,
                                            start = androidx.compose.ui.geometry.Offset(cx - halfLen, cy),
                                            end = androidx.compose.ui.geometry.Offset(cx + halfLen, cy),
                                            strokeWidth = strokeW,
                                            cap = cap
                                        )
                                        // Bottom line spreads downward & fades
                                        drawLine(
                                            color = fabTint.copy(alpha = sideAlpha),
                                            start = androidx.compose.ui.geometry.Offset(cx - halfLen * (1f + 0.20f * spread), cy + gap),
                                            end = androidx.compose.ui.geometry.Offset(cx + halfLen * (1f + 0.20f * spread), cy + gap),
                                            strokeWidth = strokeW,
                                            cap = cap
                                        )
                                    } else {
                                        val k = (p - 0.5f) * 2f
                                        val d = halfLen * (0.86f + 0.24f * spread)
                                        val a = (k * 1.1f).coerceIn(0f, 1f)
                                        val offsetSpread = 3.dp.toPx() * spread
                                        // Diagonal 1 of Cross
                                        drawLine(
                                            color = fabTint.copy(alpha = a),
                                            start = androidx.compose.ui.geometry.Offset(cx - d - offsetSpread, cy - d - offsetSpread),
                                            end = androidx.compose.ui.geometry.Offset(cx + d + offsetSpread, cy + d + offsetSpread),
                                            strokeWidth = strokeW,
                                            cap = cap
                                        )
                                        // Diagonal 2 of Cross
                                        drawLine(
                                            color = fabTint.copy(alpha = a),
                                            start = androidx.compose.ui.geometry.Offset(cx + d + offsetSpread, cy - d - offsetSpread),
                                            end = androidx.compose.ui.geometry.Offset(cx - d - offsetSpread, cy + d + offsetSpread),
                                            strokeWidth = strokeW,
                                            cap = cap
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        ) { _ ->
            val floatingGlass = LocalGlassPalette.current
            Box(modifier = Modifier.fillMaxSize()) {
            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = mainViewModel::triggerManualRefresh,
                state = ptrState,
                modifier = Modifier.fillMaxSize().imePadding(),
                indicator = {
                    LiquidGlassPullIndicator(
                        theme = RefreshThemeMode.AURORA_RIM,
                        isRefreshing = isRefreshing,
                        pullFraction = ptrState.distanceFraction,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            ) {
                val rubberStretch by animateFloatAsState(
                    targetValue = if (isRefreshing) 0.25f else ptrState.distanceFraction.coerceIn(0f, 1.0f),
                    animationSpec = spring(dampingRatio = 0.82f, stiffness = 460f),
                    label = "ptr_rubber_bounce"
                )
                val blockFlingRefreshConnection = remember {
                    object : NestedScrollConnection {
                        private var scrolledContentThisGesture = false

                        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                            if (source == NestedScrollSource.UserInput && available.y < 0f) {
                                scrolledContentThisGesture = false
                            }
                            return Offset.Zero
                        }

                        override fun onPostScroll(
                            consumed: Offset,
                            available: Offset,
                            source: NestedScrollSource
                        ): Offset {
                            // Only guard user fling gestures so Android ScrollCapture / scrolling screenshots never stall
                            if (source != NestedScrollSource.UserInput) return Offset.Zero
                            if (consumed.y != 0f) {
                                scrolledContentThisGesture = true
                            }
                            return if (scrolledContentThisGesture && available.y > 0f) available else Offset.Zero
                        }

                        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                            scrolledContentThisGesture = false
                            return available
                        }
                    }
                }
                val topBarOverlayHeight = if (currentRoute != "ai_parser") {
                    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 58.dp
                } else {
                    0.dp
                }
                CompositionLocalProvider(LocalTopBarOverlayHeight provides 0.dp) {
                NavHost(
                    navController = navController,
                    startDestination = "dashboard",
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = topBarOverlayHeight)
                        .nestedScroll(blockFlingRefreshConnection)
                        .graphicsLayer {
                            translationY = if (rubberStretch > 0.001f) rubberStretch * 20f else 0f
                        },
                enterTransition = {
                    fadeIn(animationSpec = tween(420, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f))) +
                        scaleIn(initialScale = 0.93f, animationSpec = tween(460, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f))) +
                        slideInHorizontally(animationSpec = tween(460, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f))) { fullWidth -> fullWidth / 4 }
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(280, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) +
                        scaleOut(targetScale = 0.94f, animationSpec = tween(320, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) +
                        slideOutHorizontally(animationSpec = tween(320, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) { fullWidth -> -fullWidth / 8 }
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(420, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f))) +
                        scaleIn(initialScale = 0.93f, animationSpec = tween(460, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f))) +
                        slideInHorizontally(animationSpec = tween(460, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f))) { fullWidth -> -fullWidth / 4 }
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(280, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) +
                        scaleOut(targetScale = 0.94f, animationSpec = tween(320, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) +
                        slideOutHorizontally(animationSpec = tween(320, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) { fullWidth -> fullWidth / 8 }
                }
            ) {
                composable("dashboard") {
                    val cardKeys = remember { HashSet<Int>() }
                    CompositionLocalProvider(LocalAnimatedCardKeys provides cardKeys) {
                    val dashState = hotDashState
                    val dashAttVm = sharedAttVm
                    val dashMsgVm = sharedMsgVm
                    val activeMess = session.activeMess
                    if (activeMess != null) DashboardScreen(
                        mess = activeMess,
                        isAdmin = isAdmin,
                        currentUserUid = userUid,
                        dashboard = dashState,
                        showHandoverReminder = session.showMonthEndHandoverReminder,
                        mealCutoffHour = session.settings.mealCutoffHour,
                        appSettings = session.settings,
                        onPreviousMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, -1)) },
                        onNextMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, 1)) },
                        onRegisterTourTarget = { k, r -> if (showManualAppTour && tourTargets[k] != r) tourTargets[k] = r },
                        tourActiveTargetKey = activeTourTargetKey,
                        onSubmitMealRequest = { d, period, reason ->
                            dashAttVm.submitCancellationRequest(messId, userUid, userName, d, period, reason)
                        },
                        onReviewMealRequest = { req, decision ->
                            dashAttVm.reviewRequest(req, userUid, userName, decision)
                        },
                        onSendBazarReminder = { targetUid, targetName ->
                            dashMsgVm.sendBazarReminderNotification(
                                messId = messId,
                                targetUid = targetUid,
                                targetName = targetName,
                                senderUid = userUid,
                                senderName = userName
                            )
                            mainViewModel.showBannerToast(if (session.settings.language == com.messmate.ai.domain.model.AppLanguage.BANGLA) "$targetName-কে নোটিফিকেশন পাঠানো হয়েছে" else "Reminder notification sent to $targetName")
                        },
                        onShowToast = mainViewModel::showBannerToast,
                        onNavigateRoute = { route -> navController.navigate(route) { launchSingleTop = true } },
                        onOpenAiWithExpand = { navController.navigate("ai_parser") { launchSingleTop = true } },
                        onOpenCutoffSettings = { showQuickCutoffDialog = true }
                    )
                    }
                }

                composable("profile") {
                    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
                    session.userProfile?.let { profile ->
                        ProfileScreen(
                            userProfile = profile,
                            mess = session.activeMess,
                            isAdmin = isAdmin,
                            uiState = authUiState,
                            onSaveProfile = { name, email, phone, photo ->
                                authViewModel.completeProfile(profile.uid, name, email, phone, photo)
                            },
                            onOpenSettings = { navController.navigate("settings") { launchSingleTop = true } },
                            onSignOut = mainViewModel::signOut
                        )
                    }
                }

                composable("members") {
                    val vm: MembersViewModel = hiltViewModel()
                    val paged = remember(messId) { vm.pagedMembers(messId) }.collectAsLazyPagingItems()
                    val search by vm.searchQuery.collectAsStateWithLifecycle()
                    val statusFilter by vm.statusFilter.collectAsStateWithLifecycle()
                    val sortBy by vm.sortBy.collectAsStateWithLifecycle()
                    val msg by vm.actionMessage.collectAsStateWithLifecycle()
                    LaunchedEffect(msg) {
                        msg?.takeIf { it.isNotBlank() }?.let {
                            mainViewModel.showBannerToast(it)
                            vm.clearMessage()
                        }
                    }

                    MemberDirectoryScreen(
                        pagedMembers = paged,
                        searchQuery = search,
                        statusFilter = statusFilter,
                        sortBy = sortBy,
                        isAdmin = isAdmin,
                        actionMessage = null,
                        onSearchChange = vm::updateSearch,
                        onStatusFilterChange = vm::updateStatusFilter,
                        onSortChange = vm::updateSortBy,
                        onMemberClick = { uid -> navController.navigate("member_details/$uid") },
                        onAddMember = { n, e, p -> vm.saveMember(messId, userUid, userName, null, n, e, p) },
                        onDismissMessage = vm::clearMessage
                    )
                }

                composable("member_details/{uid}") { entry ->
                    val targetUid = entry.arguments?.getString("uid") ?: return@composable
                    val vm: MembersViewModel = hiltViewModel()
                    val details by remember(messId, targetUid, monthKey) {
                        vm.observeMemberDetails(messId, targetUid, monthKey)
                    }.collectAsStateWithLifecycle(initialValue = Triple(null, null, emptyList()))

                    MemberDetailsScreen(
                        member = details.first,
                        bill = details.second,
                        payments = details.third,
                        isAdmin = isAdmin,
                        onEditMember = { n, e, p -> vm.saveMember(messId, userUid, userName, targetUid, n, e, p) },
                        onToggleStatus = { nextStatus -> vm.toggleStatus(messId, userUid, userName, targetUid, nextStatus) },
                        onRemoveMember = {
                            vm.removeMember(messId, userUid, userName, targetUid)
                            navController.popBackStack()
                        }
                    )
                }

                composable("attendance") {
                    val vm = sharedAttVm
                    val dateIso = hotAttDateIso
                    val members = hotAllMembers
                    val attendance = hotAttDateAttendance
                    val requests = hotAllRequests
                    val feedback by vm.feedback.collectAsStateWithLifecycle()
                    LaunchedEffect(feedback) {
                        feedback?.takeIf { it.isNotBlank() }?.let {
                            mainViewModel.showBannerToast(it)
                            vm.clearFeedback()
                        }
                    }

                    AttendanceScreen(
                        selectedDateIso = dateIso,
                        members = members,
                        dateAttendance = attendance,
                        requests = requests,
                        isAdmin = isAdmin,
                        currentUserUid = userUid,
                        feedback = null,
                        mealCutoffHour = session.settings.mealCutoffHour,
                        appSettings = session.settings,
                        onAddGuestMeal = { targetUid, targetName, period, count ->
                            vm.setGuestMeals(messId, userUid, userName, targetUid, targetName, dateIso, period, count)
                        },
                        onDateChange = vm::setSelectedDate,
                        onSetAttendance = { mUid, mName, period, st ->
                            vm.setAttendance(messId, userUid, userName, mUid, mName, dateIso, period, st)
                        },
                        onCopyYesterday = { vm.copyYesterdayAttendance(messId, userUid, userName, dateIso) },
                        onSubmitCancellationRequest = { d, period, reason ->
                            vm.submitCancellationRequest(messId, userUid, userName, d, period, reason)
                        },
                        onReviewRequest = { req, decision -> vm.reviewRequest(req, userUid, userName, decision) },
                        onDismissFeedback = vm::clearFeedback
                    )
                }

                composable("market") {
                    val cardKeys = remember { HashSet<Int>() }
                    CompositionLocalProvider(LocalAnimatedCardKeys provides cardKeys) {
                    val vm = sharedMarketVm
                    val purchases = hotMarketPurchases
                    val members = hotAllMembers
                    val feedback by vm.feedback.collectAsStateWithLifecycle()
                    LaunchedEffect(feedback) {
                        feedback?.takeIf { it.isNotBlank() }?.let {
                            mainViewModel.showBannerToast(it)
                            vm.clearFeedback()
                        }
                    }

                    MarketScreen(
                        monthKey = monthKey,
                        purchases = purchases,
                        members = members,
                        isAdmin = isAdmin,
                        feedback = null,
                        onPreviousMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, -1)) },
                        onNextMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, 1)) },
                        onSavePurchase = { id, date, item, qty, unit, price, payer, notes ->
                            vm.savePurchase(messId, userUid, userName, id, date, item, qty, unit, price, payer, notes)
                        },
                        onDeletePurchase = { vm.deletePurchase(messId, userUid, userName, it) },
                        onDismissFeedback = vm::clearFeedback
                    )
                    }
                }

                composable("expenses") {
                    val vm: MarketAndExpensesViewModel = hiltViewModel()
                    val members by remember(messId) { vm.observeMembers(messId) }.collectAsStateWithLifecycle(emptyList())
                    val gas by remember(messId, monthKey) { vm.observeGasConfig(messId, monthKey) }.collectAsStateWithLifecycle(null)
                    val rents by remember(messId, monthKey) { vm.observeRents(messId, monthKey) }.collectAsStateWithLifecycle(emptyList())
                    val other by remember(messId, monthKey) { vm.observeOtherExpenses(messId, monthKey) }.collectAsStateWithLifecycle(emptyList())
                    val feedback by vm.feedback.collectAsStateWithLifecycle()
                    LaunchedEffect(feedback) {
                        feedback?.takeIf { it.isNotBlank() }?.let {
                            mainViewModel.showBannerToast(it)
                            vm.clearFeedback()
                        }
                    }

                    ExpensesScreen(
                        monthKey = monthKey,
                        members = members,
                        gasConfig = gas,
                        rents = rents,
                        otherExpenses = other,
                        isAdmin = isAdmin,
                        feedback = null,
                        onPreviousMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, -1)) },
                        onNextMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, 1)) },
                        onUpdateGas = { amt -> vm.updateGasCharge(messId, monthKey, userUid, userName, amt) },
                        onUpdateRent = { mUid, mName, amt, notes ->
                            vm.updateMemberRent(messId, monthKey, mUid, mName, userUid, userName, amt, notes)
                        },
                        onSaveOtherExpense = { name, amt, date, method, assigned, custom, notes ->
                            vm.saveOtherExpense(messId, userUid, userName, null, name, amt, date, method, assigned, custom, notes)
                        },
                        onDismissFeedback = vm::clearFeedback
                    )
                }

                composable("payments") {
                    val vm: PaymentsAndBillingViewModel = hiltViewModel()
                    val members by remember(messId) { vm.observeMembers(messId) }.collectAsStateWithLifecycle(emptyList())
                    val payments by remember(messId, monthKey) { vm.observePayments(messId, monthKey) }.collectAsStateWithLifecycle(emptyList())
                    val purchases by remember(messId, monthKey) { vm.observePurchases(messId, monthKey) }.collectAsStateWithLifecycle(emptyList())
                    val feedback by vm.feedback.collectAsStateWithLifecycle()
                    LaunchedEffect(feedback) {
                        feedback?.takeIf { it.isNotBlank() }?.let {
                            mainViewModel.showBannerToast(it)
                            vm.clearFeedback()
                        }
                    }

                    PaymentsScreen(
                        monthKey = monthKey,
                        members = members,
                        payments = payments,
                        marketPurchases = purchases,
                        isAdmin = isAdmin,
                        feedback = null,
                        onPreviousMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, -1)) },
                        onNextMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, 1)) },
                        onSavePayment = { mUid, mName, amt, date, method, ref, notes ->
                            vm.savePayment(messId, userUid, userName, null, mUid, mName, amt, date, method, ref, notes)
                        },
                        onDismissFeedback = vm::clearFeedback
                    )
                }

                composable("bills") {
                    val cardKeys = remember { HashSet<Int>() }
                    CompositionLocalProvider(LocalAnimatedCardKeys provides cardKeys) {
                    val vm = sharedBillsVm
                    val summary = hotBillsSummary
                    val snapshot = hotBillsSnapshot
                    val validation by vm.closingValidation.collectAsStateWithLifecycle()
                    val feedback by vm.feedback.collectAsStateWithLifecycle()
                    LaunchedEffect(feedback) {
                        feedback?.takeIf { it.isNotBlank() }?.let {
                            mainViewModel.showBannerToast(it)
                            vm.clearFeedback()
                        }
                    }

                    MonthlyBillsScreen(
                        monthKey = monthKey,
                        summary = summary,
                        snapshot = snapshot,
                        validationResult = validation,
                        isAdmin = isAdmin,
                        feedback = null,
                        adminPaymentNumber = session.settings.adminPaymentNumber,
                        onPreviousMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, -1)) },
                        onNextMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, 1)) },
                        onCheckCloseValidation = { vm.checkCloseValidation(messId, monthKey) },
                        onConfirmCloseMonth = { vm.closeMonth(messId, monthKey, userUid, userName) },
                        onReopenMonth = { reason -> vm.reopenMonth(messId, monthKey, userUid, userName, reason) },
                        onDismissValidation = vm::clearValidation,
                        onDismissFeedback = vm::clearFeedback
                    )
                    }
                }

                composable("messages") {
                    val cardKeys = remember { HashSet<Int>() }
                    CompositionLocalProvider(LocalAnimatedCardKeys provides cardKeys) {
                    val vm = sharedMsgVm
                    val members = hotAllMembers
                    val conversations = hotAdminInbox
                    var selectedMemberUid by remember { mutableStateOf<String?>(null) }
                    val threadMemberUid = if (isAdmin) selectedMemberUid else userUid
                    val messages by remember(messId, threadMemberUid) {
                        if (threadMemberUid == null) kotlinx.coroutines.flow.flowOf(emptyList())
                        else vm.observeMessages("${messId}_$threadMemberUid")
                    }.collectAsStateWithLifecycle(emptyList())

                    LaunchedEffect(threadMemberUid, messages.size) {
                        if (threadMemberUid != null) {
                            vm.markRead(messId, threadMemberUid, userUid, if (isAdmin) MemberRole.ADMIN else MemberRole.MEMBER)
                        }
                    }

                    PrivateMessagesScreen(
                        isAdmin = isAdmin,
                        currentUserUid = userUid,
                        currentUserName = userName,
                        members = members,
                        conversations = conversations,
                        selectedMemberUid = selectedMemberUid,
                        messages = messages,
                        onSelectConversation = { selectedMemberUid = it },
                        onClearSelection = { selectedMemberUid = null },
                        onSendMessage = { targetUid, targetName, text ->
                            vm.sendMessage(
                                messId, targetUid, targetName, userUid, userName,
                                if (isAdmin) MemberRole.ADMIN else MemberRole.MEMBER, text
                            )
                        },
                        onEditMessage = { msg, newText -> vm.editMessage(messId, msg, newText) },
                        onDeleteMessage = { msgId -> vm.deleteMessage(messId, msgId) }
                    )
                    }
                }

                composable("reports") {
                    val vm: ReportsViewModel = hiltViewModel()
                    val summary by remember(messId, monthKey) { vm.observeCalculation(messId, monthKey) }
                        .collectAsStateWithLifecycle(MonthlyCalculationSummary(monthKey, 0.0, 0.0, 0.0, 500.0, 0.0, 0.0, emptyList()))
                    val purchases by remember(messId, monthKey) { vm.observePurchases(messId, monthKey) }.collectAsStateWithLifecycle(emptyList())
                    val payments by remember(messId, monthKey) { vm.observePayments(messId, monthKey) }.collectAsStateWithLifecycle(emptyList())
                    val attendance by remember(messId, monthKey) { vm.observeAttendance(messId, monthKey) }.collectAsStateWithLifecycle(emptyList())
                    val other by remember(messId, monthKey) { vm.observeOtherExpenses(messId, monthKey) }.collectAsStateWithLifecycle(emptyList())
                    val snapshots by remember(messId) { vm.observeSnapshots(messId) }.collectAsStateWithLifecycle(emptyList())
                    val members by remember(messId) { vm.observeMembers(messId) }.collectAsStateWithLifecycle(emptyList())
                    val logs by remember(messId) { vm.observeAuditLogs(messId) }.collectAsStateWithLifecycle(emptyList())
                    val exportStatus by vm.exportStatus.collectAsStateWithLifecycle()

                    ReportsScreen(
                        monthKey = monthKey,
                        summary = summary,
                        purchases = purchases,
                        payments = payments,
                        attendance = attendance,
                        otherExpenses = other,
                        snapshots = snapshots,
                        auditLogs = logs,
                        exportStatus = exportStatus,
                        onPreviousMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, -1)) },
                        onNextMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, 1)) },
                        onExportBills = { vm.exportBillsCsv(context, monthKey, summary.bills) },
                        onExportMarket = { vm.exportMarketCsv(context, monthKey, purchases, members) },
                        onExportPayments = { vm.exportPaymentsCsv(context, monthKey, payments, members) },
                        onExportAttendance = { vm.exportAttendanceCsv(context, monthKey, attendance, members) },
                        onDismissExportStatus = vm::clearStatus
                    )
                }

                composable("notifications") {
                    val cardKeys = remember { HashSet<Int>() }
                    CompositionLocalProvider(LocalAnimatedCardKeys provides cardKeys) {
                        NotificationsScreen(
                            isAdmin = isAdmin,
                            currentUserUid = userUid,
                            isBangla = session.settings.language == com.messmate.ai.domain.model.AppLanguage.BANGLA,
                            pendingUpdate = pendingUpdate,
                            requests = hotAllRequests,
                            auditLogs = hotAuditLogs,
                            bazarDutyTodayMember = hotDashState.bazarDutyTodayMember,
                            bazarDutyTodayUid = hotDashState.bazarDutyTodayUid,
                            onStartUpdate = mainViewModel::startMandatoryUpdate,
                            onReviewMealRequest = { req, decision ->
                                sharedAttVm.reviewRequest(req, userUid, userName, decision)
                            },
                            onOpenAttendance = { navController.navigate("attendance") { launchSingleTop = true } }
                        )
                    }
                }

                composable(
                    route = "ai_parser",
                    enterTransition = {
                        slideInVertically(animationSpec = tween(440, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f))) { it / 4 } +
                            scaleIn(initialScale = 0.95f, animationSpec = tween(440, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f))) +
                            fadeIn(animationSpec = tween(360, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f)))
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(260, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(320, easing = CubicBezierEasing(0.19f, 1f, 0.22f, 1f)))
                    },
                    popExitTransition = {
                        slideOutVertically(animationSpec = tween(360, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) { it / 4 } +
                            scaleOut(targetScale = 0.95f, animationSpec = tween(360, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f))) +
                            fadeOut(animationSpec = tween(280, easing = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)))
                    }
                ) {
                    val vm: AiParserViewModel = hiltViewModel()
                    val membersVm: MembersViewModel = hiltViewModel()
                    val aiUiState by vm.uiState.collectAsStateWithLifecycle()
                    val aiSessions by vm.sessions.collectAsStateWithLifecycle()
                    val members by remember(messId) { membersVm.observeAllMembers(messId) }.collectAsStateWithLifecycle(emptyList())

                    AiCommandParserScreen(
                        isAdmin = isAdmin,
                        uiState = aiUiState,
                        sessions = aiSessions,
                        onBack = { navController.popBackStack() },
                        onSendMessage = { msg ->
                            vm.sendMessage(
                                userText = msg,
                                messId = messId,
                                userUid = userUid,
                                userName = userName,
                                isAdmin = isAdmin,
                                activeMonth = monthKey,
                                language = session.settings.language,
                                members = members
                            )
                        },
                        onConfirmTool = {
                            vm.confirmPendingTool(
                                messId = messId,
                                userUid = userUid,
                                userName = userName,
                                isAdmin = isAdmin,
                                members = members
                            )
                        },
                        onCancelTool = vm::cancelPendingTool,
                        onNewChat = vm::startNewChat,
                        onLoadSession = vm::loadSession,
                        onDeleteSession = vm::deleteSession,
                        onDismissError = vm::dismissError,
                        hasSeenAiSwipeHint = session.settings.hasSeenAiSwipeHint,
                        onMarkAiSwipeHintSeen = mainViewModel::markAiSwipeHintSeen,
                        onAddAttachment = { att -> vm.addAttachment(att, userUid) },
                        onAddAttachments = { atts -> vm.addAttachments(atts, userUid) },
                        onRemoveAttachment = vm::removeAttachment,
                        onRetryMessage = vm::retryFailedMessage,
                        onRewriteResponse = vm::rewriteAiResponse,
                        onTranscribeAudio = { bytes -> vm.transcribeVoiceAudio(bytes, session.settings.language) },
                        onConsumeTranscribedText = vm::consumeTranscribedText,
                        onEditAndResend = { bubbleId, newText ->
                            vm.editAndResendMessage(
                                bubbleId = bubbleId,
                                newText = newText,
                                messId = messId,
                                userUid = userUid,
                                userName = userName,
                                isAdmin = isAdmin,
                                activeMonth = monthKey,
                                language = session.settings.language,
                                members = members
                            )
                        },
                        onStopGeneration = vm::stopGeneration,
                        onMarkMessageAnimated = vm::markMessageAnimated
                    )
                }

                composable("settings") {
                    val membersVm: MembersViewModel = hiltViewModel()
                    val members by remember(messId) { membersVm.observeAllMembers(messId) }.collectAsStateWithLifecycle(emptyList())
                    val allMesses by remember { mainViewModel.observeAllMesses() }.collectAsStateWithLifecycle(emptyList())

                    SettingsAndAdminScreen(
                        mess = session.activeMess,
                        allMesses = allMesses,
                        userProfile = session.userProfile,
                        members = members,
                        isAdmin = isAdmin,
                        settings = session.settings,
                        onOpenProfile = { navController.navigate("profile") { launchSingleTop = true } },
                        onReplayAppTour = { navController.popBackStack("dashboard", false); showManualAppTour = true },
                        onCheckForUpdates = { mainViewModel.checkAppUpdate(manual = true) },
                        onSyncAllData = {
                            mainViewModel.triggerManualRefresh()
                            mainViewModel.showBannerToast(
                                if (session.settings.language == com.messmate.ai.domain.model.AppLanguage.BANGLA)
                                    "সব ডেটা সিঙ্ক করা হচ্ছে..."
                                else
                                    "Syncing all data..."
                            )
                        },
                        onOpenReports = { navController.navigate("reports") { launchSingleTop = true } },
                        onSwitchMess = mainViewModel::switchMess,
                        onRenameMess = mainViewModel::renameMess,
                        onLeaveMess = mainViewModel::leaveCurrentMess,
                        onDeleteMess = mainViewModel::deleteCurrentMess,
                        onThemeChange = mainViewModel::setThemeMode,
                        onRefreshThemeChange = mainViewModel::setRefreshTheme,
                        onNavbarThemeChange = mainViewModel::setNavbarTheme,
                        onLanguageChange = mainViewModel::setLanguage,
                        onReducedMotionChange = mainViewModel::setReducedMotion,
                        onNotificationsChange = mainViewModel::setNotificationsEnabled,
                        onMealCutoffHourChange = mainViewModel::setMealCutoffHour,
                        onMealCutoffsChange = mainViewModel::setMealCutoffs,
                        onAdminPaymentNumberChange = mainViewModel::setAdminPaymentNumber,
                        onLinkGoogle = { authViewModel.linkGoogleAccount(context) },
                        onSetLinkedPassword = authViewModel::setOrLinkPassword,
                        onRemoveMember = { targetUid -> membersVm.removeMember(messId, userUid, userName, targetUid) },
                        onTransferAdmin = { targetUid -> membersVm.transferAdmin(messId, userUid, targetUid) },
                        onSignOut = mainViewModel::signOut
                    )
                }
            }
                }
            }

            // Truly floating edge-to-edge top header pills (ALWAYS visible on non-AI screens; never trapped in quick menu!)
            if (currentRoute != "ai_parser") {
                val todayIso = remember { java.time.LocalDate.now().toString() }
                val notifPrefs = remember { context.getSharedPreferences("messmate_notif_state", Context.MODE_PRIVATE) }
                var seenNotifKeys by remember {
                    mutableStateOf(notifPrefs.getStringSet("seen_keys", emptySet())?.toSet() ?: emptySet())
                }
                val currentNotifKeys = remember(pendingUpdate, isAdmin, hotAllRequests, hotAuditLogs, userUid, todayIso) {
                    buildSet {
                        pendingUpdate?.let { add("upd_${it.latestVersion}") }
                        if (isAdmin) {
                            hotAllRequests
                                .filter { it.status == com.messmate.ai.domain.model.CancellationRequestStatus.PENDING }
                                .forEach { add("req_${it.id}") }
                        }
                        hotAuditLogs.filter {
                            it.actionType == "BAZAR_REMINDER" &&
                                it.entityId == userUid &&
                                java.time.Instant.ofEpochMilli(it.timestamp)
                                    .atZone(java.time.ZoneId.systemDefault())
                                    .toLocalDate()
                                    .toString() == todayIso
                        }.forEach { add("bazar_${it.id}") }
                    }
                }
                LaunchedEffect(currentRoute, currentNotifKeys) {
                    if (currentRoute == "notifications" && currentNotifKeys.isNotEmpty()) {
                        val merged = (seenNotifKeys + currentNotifKeys)
                        seenNotifKeys = merged
                        notifPrefs.edit().putStringSet("seen_keys", merged).apply()
                    }
                }
                val notifBadgeCount = currentNotifKeys.count { it !in seenNotifKeys }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isTopLevel) {
                            Surface(
                                onClick = { navController.popBackStack() },
                                shape = CircleShape,
                                color = floatingGlass.glassSurfaceElevated.copy(alpha = 0.64f),
                                border = BorderStroke(1.dp, floatingGlass.glassBorderTop.copy(alpha = 0.78f)),
                                modifier = Modifier.size(40.dp).elasticLiquidTouch(maxDragDp = 6f, cancelOnScroll = false)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = floatingGlass.glassSurfaceElevated.copy(alpha = 0.64f),
                            border = BorderStroke(1.dp, floatingGlass.glassBorderTop.copy(alpha = 0.78f))
                        ) {
                            Text(
                                text = screenTitle,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (currentRoute != "notifications") {
                            Surface(
                                onClick = { navController.navigate("notifications") { launchSingleTop = true } },
                                shape = CircleShape,
                                color = floatingGlass.glassSurfaceElevated.copy(alpha = 0.64f),
                                border = BorderStroke(1.dp, floatingGlass.glassBorderTop.copy(alpha = 0.78f)),
                                modifier = Modifier.size(40.dp).elasticLiquidTouch(maxDragDp = 6f, cancelOnScroll = false)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (notifBadgeCount > 0) {
                                        BadgedBox(badge = { Badge { Text(if (notifBadgeCount > 9) "9+" else "$notifBadgeCount") } }) {
                                            Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", modifier = Modifier.size(20.dp))
                                        }
                                    } else {
                                        Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", modifier = Modifier.size(20.dp))
                                    }
                                }
                            }
                        }
                        if (currentRoute != "settings") {
                            Surface(
                                onClick = { navController.navigate("settings") { launchSingleTop = true } },
                                shape = CircleShape,
                                color = floatingGlass.glassSurfaceElevated.copy(alpha = 0.64f),
                                border = BorderStroke(1.dp, floatingGlass.glassBorderTop.copy(alpha = 0.78f)),
                                modifier = Modifier
                                    .size(40.dp)
                                    .elasticLiquidTouch(maxDragDp = 6f, cancelOnScroll = false)
                                    .onGloballyPositioned {
                                        if (showManualAppTour) {
                                            val b = it.boundsInRoot()
                                            if (tourTargets["tour_settings"] != b) tourTargets["tour_settings"] = b
                                        }
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Settings, contentDescription = s.settingsTitle, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                        if (currentRoute != "profile") {
                            Surface(
                                shape = CircleShape,
                                color = floatingGlass.glassSurfaceElevated.copy(alpha = 0.64f),
                                border = BorderStroke(1.dp, floatingGlass.glassBorderTop.copy(alpha = 0.78f)),
                                modifier = Modifier.elasticLiquidTouch(maxDragDp = 6f, cancelOnScroll = false)
                            ) {
                                ProfileAvatar(
                                    name = userName,
                                    photoUrl = session.userProfile?.photoUrl,
                                    size = 38.dp,
                                    onClick = { navController.navigate("profile") { launchSingleTop = true } }
                                )
                            }
                        }
                    }
                }
            }

            if (currentRoute == "dashboard" && !showQuickMenu) {
                Surface(
                    onClick = { navController.navigate("ai_parser") { launchSingleTop = true } },
                    shape = RoundedCornerShape(50),
                    color = floatingGlass.glassSurfaceElevated.copy(alpha = 0.64f),
                    border = BorderStroke(
                        1.dp,
                        Brush.verticalGradient(
                            listOf(
                                floatingGlass.glassBorderTop.copy(alpha = 0.78f),
                                floatingGlass.glassBorderBottom.copy(alpha = 0.52f)
                            )
                        )
                    ),
                    shadowElevation = 0.dp,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = 92.dp)
                        .elasticLiquidTouch(maxDragDp = 6f, cancelOnScroll = false)
                ) {
                    Box(
                        modifier = Modifier.background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.10f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                                    Color.Transparent
                                )
                            )
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = "AI Mate",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "AI Mate",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            LiquidGlassToastBanner(
                message = updateCheckMessage,
                onDismiss = mainViewModel::clearUpdateCheckMessage
            )
        if (showQuickCutoffDialog) {
            PerMealCutoffDialog(
                settings = session.settings,
                isAdmin = isAdmin,
                onSave = { b, l, d ->
                    mainViewModel.setMealCutoffs(b, l, d)
                    showQuickCutoffDialog = false
                    mainViewModel.showBannerToast(
                        if (session.settings.language == com.messmate.ai.domain.model.AppLanguage.BANGLA)
                            "মিল কাট-অফ টাইম আপডেট হয়েছে"
                        else
                            "Meal cutoff times updated"
                    )
                },
                onDismiss = { showQuickCutoffDialog = false }
            )
        }
        if (showQuickMenu) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.26f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { showQuickMenu = false }
            )
        }
        if (quickMenuRendered) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, bottom = 84.dp)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.92f, 1f)
                        scaleX = quickMenuScale.value
                        scaleY = quickMenuScale.value
                        alpha = quickMenuAlpha.value.coerceIn(0f, 1f)
                    }
            ) {
            val glass = LocalGlassPalette.current
            val quickItems = remember(isAdmin, s) {
                listOf(
                    Triple("attendance", s.navMeals, Icons.Outlined.Restaurant),
                    Triple("market", s.navMarket, Icons.Outlined.ShoppingBasket),
                    Triple("payments", s.payments, Icons.Outlined.Payments),
                    Triple("members", s.members, Icons.Outlined.Groups),
                    Triple("expenses", s.expenses, Icons.Outlined.ReceiptLong),
                    Triple("cutoff_settings", if (session.settings.language == com.messmate.ai.domain.model.AppLanguage.BANGLA) "কাট-অফ টাইম" else "Meal Cutoff", Icons.Outlined.Schedule),
                    Triple("reports", s.reports, Icons.Outlined.Assessment),
                    Triple("settings", s.settingsTitle, Icons.Outlined.Settings),
                    Triple("profile", s.profileTitle, Icons.Outlined.Person)
                )
            }
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = glass.glassSurfaceElevated.copy(alpha = 0.94f),
                border = BorderStroke(
                    1.dp,
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.42f), MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
                    )
                ),
                shadowElevation = 18.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    quickItems.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowItems.forEach { (route, label, icon) ->
                                Surface(
                                    onClick = {
                                        showQuickMenu = false
                                        if (route == "cutoff_settings") {
                                            showQuickCutoffDialog = true
                                        } else {
                                            navController.navigate(route) { launchSingleTop = true }
                                        }
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = glass.glassSurface.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, glass.glassBorderTop),
                                    modifier = Modifier
                                        .weight(1f)
                                        .elasticLiquidTouch(maxDragDp = 5f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = label,
                                            tint = if (route == "cutoff_settings") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }

            }
            }
        }


        if (showManualAppTour) {
            SpotlightAppTourOverlay(
                language = session.settings.language,
                isAdmin = isAdmin,
                targets = tourTargets,
                onStepChanged = { route, targetKey ->
                    activeTourTargetKey = targetKey
                    val current = navController.currentBackStackEntry?.destination?.route
                    if (current != route) {
                        if (route == "dashboard") {
                            navController.popBackStack("dashboard", inclusive = false)
                        } else {
                            navController.navigate(route) { launchSingleTop = true }
                        }
                    }
                },
                onFinish = {
                    activeTourTargetKey = null
                    showManualAppTour = false
                    mainViewModel.markAppTourSeen(true)
                    navController.popBackStack("dashboard", inclusive = false)
                }
            )
        }
    }
    }
}
