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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.WindowInsets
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
import com.messmate.ai.ui.components.LocalAnimatedCardKeys
import com.messmate.ai.ui.components.elasticLiquidTouch
import com.messmate.ai.ui.components.LiquidGlassIndication
import com.messmate.ai.ui.components.LiquidGlassPullIndicator
import com.messmate.ai.ui.components.LiquidGlassToastBanner
import com.messmate.ai.ui.components.MandatoryUpdateOverlay
import com.messmate.ai.ui.components.SpotlightAppTourOverlay
import com.messmate.ai.ui.components.ProfileAvatar
import com.messmate.ai.ui.components.SyncStatusBadge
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
    val navPrefs = remember { context.getSharedPreferences("messmate_nav_state", Context.MODE_PRIVATE) }
    val savedStartRoute = remember {
        navPrefs.getString("last_route", "dashboard")
            ?.takeIf { it in setOf("dashboard", "attendance", "market", "bills", "messages") }
            ?: "dashboard"
    }

    LaunchedEffect(Unit) {
        if (savedStartRoute != "dashboard") {
            navController.navigate(savedStartRoute) {
                popUpTo("dashboard") { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute in setOf("dashboard", "attendance", "market", "bills", "messages")) {
            navPrefs.edit().putString("last_route", currentRoute).apply()
        }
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
    val hotMarketPurchases by remember(messId, monthKey) {
        sharedMarketVm.observePurchases(messId, monthKey)
    }.collectAsStateWithLifecycle(emptyList())
    val hotAllMembers by remember(messId) {
        sharedMarketVm.observeMembers(messId)
    }.collectAsStateWithLifecycle(emptyList())
    val hotBillsSummary by remember(messId, monthKey) {
        sharedBillsVm.observeCalculation(messId, monthKey)
    }.collectAsStateWithLifecycle(MonthlyCalculationSummary(monthKey, 0.0, 0.0, 0.0, 500.0, 0.0, 0.0, emptyList()))
    val hotBillsSnapshot by remember(messId, monthKey) {
        sharedBillsVm.observeSnapshot(messId, monthKey)
    }.collectAsStateWithLifecycle(null)
    val hotAdminInbox by remember(messId) {
        sharedMsgVm.observeAdminInbox(messId)
    }.collectAsStateWithLifecycle(emptyList())
    val hotAllRequests by remember(messId) {
        sharedAttVm.observeAllRequests(messId)
    }.collectAsStateWithLifecycle(emptyList())
    val hotMemberRequests by remember(messId, userUid) {
        sharedAttVm.observeMemberRequests(messId, userUid)
    }.collectAsStateWithLifecycle(emptyList())

    var showQuickMenu by remember { mutableStateOf(false) }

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
        currentRoute == "ai_parser" -> s.offlineAi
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

    CompositionLocalProvider(LocalIndication provides LiquidGlassIndication) {
    LiquidGlassBackdrop {
        Scaffold(
            containerColor = androidx.compose.ui.graphics.Color.Transparent,
            topBar = {
                TopAppBar(
                    title = { Text(screenTitle) },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = androidx.compose.ui.graphics.Color.Transparent
                    ),
                    navigationIcon = {
                        if (!isTopLevel) {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                            }
                        }
                    },
                    actions = {
                        SyncStatusBadge(
                            syncStatus = session.syncStatus,
                            isMorphingRefreshing = (session.settings.refreshTheme == RefreshThemeMode.HEADER_MORPH) &&
                                (isRefreshing || ptrState.distanceFraction > 0.1f),
                            onSyncClick = mainViewModel::triggerManualSync
                        )
                        if (currentRoute != "reports") {
                            IconButton(onClick = { navController.navigate("reports") { launchSingleTop = true } }) {
                                Icon(Icons.Outlined.Assessment, contentDescription = s.reports)
                            }
                        }
                        if (currentRoute != "settings") {
                            IconButton(onClick = { navController.navigate("settings") { launchSingleTop = true } }, modifier = Modifier.onGloballyPositioned { if (showManualAppTour) { val b = it.boundsInRoot(); if (tourTargets["tour_settings"] != b) tourTargets["tour_settings"] = b } }) {
                                Icon(Icons.Outlined.Settings, contentDescription = s.settingsTitle)
                            }
                        }
                        if (currentRoute != "profile") {
                            Spacer(modifier = Modifier.width(4.dp))
                            ProfileAvatar(
                                name = userName,
                                photoUrl = session.userProfile?.photoUrl,
                                size = 32.dp,
                                onClick = { navController.navigate("profile") { launchSingleTop = true } }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                    }
                )
            },
            bottomBar = {
                val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
                if (!imeVisible) {
                val glass = LocalGlassPalette.current
                val navHaptic = LocalHapticFeedback.current
                var barWidthPx by remember { mutableIntStateOf(1) }
                var dragOffsetPx by remember { mutableFloatStateOf(0f) }
                var isDraggingBar by remember { mutableStateOf(false) }
                var lastDragIdx by remember { mutableIntStateOf(-1) }
                val activeIdx = bottomItems.indexOfFirst { it.first == currentRoute }.coerceAtLeast(0)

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

                val highlightedIdx = if (isDraggingBar) {
                    (dragOffsetPx / (barWidthPx / bottomItems.size.toFloat())).toInt().coerceIn(0, bottomItems.lastIndex)
                } else activeIdx
                val animIdx by animateFloatAsState(
                    targetValue = highlightedIdx.toFloat(),
                    animationSpec = if (isDraggingBar) spring(dampingRatio = 0.92f, stiffness = 2200f)
                    else spring(dampingRatio = 0.78f, stiffness = 780f),
                    label = "nav_anim_idx"
                )
                val navTheme = session.settings.navbarTheme
                val primaryCol = MaterialTheme.colorScheme.primary

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .padding(top = if (navTheme == NavbarThemeMode.FLOATING_ORB || navTheme == NavbarThemeMode.LIQUID_HILL) 14.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
                            .pointerInput(bottomItems, activeIdx) {
                                detectHorizontalDragGestures(
                                    onDragStart = { startOffset ->
                                        isDraggingBar = true
                                        dragOffsetPx = startOffset.x
                                        lastDragIdx = activeIdx
                                    },
                                    onDragEnd = {
                                        isDraggingBar = false
                                        val tabW = barWidthPx / bottomItems.size.toFloat()
                                        val targetIdx = (dragOffsetPx / tabW).toInt().coerceIn(0, bottomItems.lastIndex)
                                        val targetRoute = bottomItems[targetIdx].first
                                        if (targetRoute != currentRoute) {
                                            navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            navigateToTab(targetRoute)
                                        }
                                    },
                                    onDragCancel = { isDraggingBar = false },
                                    onHorizontalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetPx = (dragOffsetPx + dragAmount).coerceIn(0f, barWidthPx.toFloat())
                                        val tabW = barWidthPx / bottomItems.size.toFloat()
                                        val hoverIdx = (dragOffsetPx / tabW).toInt().coerceIn(0, bottomItems.lastIndex)
                                        if (hoverIdx != lastDragIdx) {
                                            lastDragIdx = hoverIdx
                                            navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    }
                                )
                            }
                            .drawBehind {
                                val w = size.width
                                val h = size.height
                                val tabW = w / bottomItems.size.toFloat()
                                val cx = (animIdx + 0.5f) * tabW
                                val r = 30.dp.toPx()
                                val travel = kotlin.math.abs(animIdx - highlightedIdx.toFloat()).coerceIn(0f, 1.4f)

                                when (navTheme) {
                                    NavbarThemeMode.SPOTLIGHT_PILL -> {
                                        // Base frosted glass pill
                                        drawRoundRect(
                                            color = glass.glassSurfaceElevated.copy(alpha = 0.78f),
                                            cornerRadius = CornerRadius(r, r)
                                        )
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                listOf(Color.White.copy(alpha = 0.34f), primaryCol.copy(alpha = 0.18f), Color.White.copy(alpha = 0.10f))
                                            ),
                                            cornerRadius = CornerRadius(r, r),
                                            style = Stroke(width = 1.1.dp.toPx())
                                        )
                                        // Liquid water-drop bubble that lifts, stretches mid-flight, and squishes into target tab
                                        val lift = kotlin.math.sin(kotlin.math.min(1f, travel) * kotlin.math.PI).toFloat() * 9.dp.toPx()
                                        val pillW = (tabW * (0.76f + travel * 0.24f)).coerceAtLeast(52.dp.toPx())
                                        val pillH = (h - 10.dp.toPx()) * (1f - kotlin.math.min(1f, travel) * 0.14f)
                                        val left = (cx - pillW / 2f).coerceIn(4.dp.toPx(), (w - pillW - 4.dp.toPx()).coerceAtLeast(4.dp.toPx()))
                                        val top = ((h - pillH) / 2f - lift)
                                        val br = CornerRadius(pillH / 2f, pillH / 2f)

                                        // Soft outer glow
                                        drawRoundRect(
                                            brush = Brush.radialGradient(
                                                colors = listOf(primaryCol.copy(alpha = 0.36f), Color.Transparent),
                                                center = Offset(cx, top + pillH / 2f),
                                                radius = pillW * 0.85f
                                            ),
                                            topLeft = Offset(left - 6.dp.toPx(), top - 6.dp.toPx()),
                                            size = androidx.compose.ui.geometry.Size(pillW + 12.dp.toPx(), pillH + 12.dp.toPx()),
                                            cornerRadius = CornerRadius(pillH, pillH)
                                        )
                                        // Liquid bubble body
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    primaryCol.copy(alpha = 0.32f),
                                                    primaryCol.copy(alpha = 0.18f)
                                                ),
                                                startY = top,
                                                endY = top + pillH
                                            ),
                                            topLeft = Offset(left, top),
                                            size = androidx.compose.ui.geometry.Size(pillW, pillH),
                                            cornerRadius = br
                                        )
                                        // Specular water-drop rim
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(Color.White.copy(alpha = 0.58f), primaryCol.copy(alpha = 0.40f))
                                            ),
                                            topLeft = Offset(left, top),
                                            size = androidx.compose.ui.geometry.Size(pillW, pillH),
                                            cornerRadius = br,
                                            style = Stroke(width = 1.2.dp.toPx())
                                        )
                                    }
                                    NavbarThemeMode.BEAM_CONE -> {
                                        drawRoundRect(
                                            color = glass.glassSurfaceElevated.copy(alpha = 0.78f),
                                            cornerRadius = CornerRadius(r, r)
                                        )
                                        val beamPath = Path().apply {
                                            moveTo(cx - 15.dp.toPx(), 2.dp.toPx())
                                            lineTo(cx + 15.dp.toPx(), 2.dp.toPx())
                                            lineTo(cx + 38.dp.toPx(), h - 2.dp.toPx())
                                            lineTo(cx - 38.dp.toPx(), h - 2.dp.toPx())
                                            close()
                                        }
                                        drawPath(
                                            path = beamPath,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    Color(0xFF5EEAD4).copy(alpha = 0.48f),
                                                    primaryCol.copy(alpha = 0.16f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                listOf(Color.White.copy(alpha = 0.32f), primaryCol.copy(alpha = 0.18f), Color.White.copy(alpha = 0.10f))
                                            ),
                                            cornerRadius = CornerRadius(r, r),
                                            style = Stroke(width = 1.1.dp.toPx())
                                        )
                                        // Glowing cyan emitter bar at top
                                        drawLine(
                                            color = Color(0xFF5EEAD4).copy(alpha = 0.45f),
                                            start = Offset(cx - 18.dp.toPx(), 2.dp.toPx()),
                                            end = Offset(cx + 18.dp.toPx(), 2.dp.toPx()),
                                            strokeWidth = 6.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                        drawLine(
                                            color = Color(0xFFCCFBF1),
                                            start = Offset(cx - 14.dp.toPx(), 2.dp.toPx()),
                                            end = Offset(cx + 14.dp.toPx(), 2.dp.toPx()),
                                            strokeWidth = 2.8.dp.toPx(),
                                            cap = StrokeCap.Round
                                        )
                                    }
                                    NavbarThemeMode.FLOATING_ORB -> {
                                        val dipW = 34.dp.toPx()
                                        val dipD = 22.dp.toPx()
                                        val cornerSafe = 16.dp.toPx()
                                        val leftStart = (cx - dipW).coerceAtLeast(cornerSafe)
                                        val rightEnd = (cx + dipW).coerceAtMost(w - cornerSafe)
                                        val path = Path().apply {
                                            moveTo(r, 0f)
                                            if (leftStart > r) lineTo(leftStart, 0f)
                                            cubicTo(cx - dipW * 0.52f, 0f, cx - dipW * 0.44f, dipD, cx, dipD)
                                            cubicTo(cx + dipW * 0.44f, dipD, cx + dipW * 0.52f, 0f, rightEnd, 0f)
                                            if (rightEnd < w - r) lineTo(w - r, 0f)
                                            quadraticTo(w, 0f, w, r)
                                            lineTo(w, h - r)
                                            quadraticTo(w, h, w - r, h)
                                            lineTo(r, h)
                                            quadraticTo(0f, h, 0f, h - r)
                                            lineTo(0f, r)
                                            quadraticTo(0f, 0f, r, 0f)
                                            close()
                                        }
                                        drawPath(path, color = glass.glassSurfaceElevated.copy(alpha = 0.80f))
                                        drawPath(
                                            path,
                                            brush = Brush.verticalGradient(
                                                listOf(Color.White.copy(alpha = 0.36f), primaryCol.copy(alpha = 0.22f), Color.White.copy(alpha = 0.12f))
                                            ),
                                            style = Stroke(width = 1.2.dp.toPx())
                                        )
                                        val orbR = 20.dp.toPx()
                                        val orbCenter = Offset(cx, -2.dp.toPx())
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(primaryCol.copy(alpha = 0.38f), Color.Transparent),
                                                center = orbCenter,
                                                radius = orbR * 1.45f
                                            ),
                                            radius = orbR * 1.45f,
                                            center = orbCenter
                                        )
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(primaryCol.copy(alpha = 0.58f), glass.glassSurfaceElevated.copy(alpha = 0.94f)),
                                                center = orbCenter,
                                                radius = orbR
                                            ),
                                            radius = orbR,
                                            center = orbCenter
                                        )
                                        drawCircle(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(Color.White.copy(alpha = 0.72f), Color(0xFF5EEAD4).copy(alpha = 0.45f))
                                            ),
                                            radius = orbR,
                                            center = orbCenter,
                                            style = Stroke(width = 1.4.dp.toPx())
                                        )
                                    }
                                    NavbarThemeMode.LIQUID_HILL -> {
                                        // Base clean glass pill
                                        drawRoundRect(
                                            color = glass.glassSurfaceElevated.copy(alpha = 0.78f),
                                            cornerRadius = CornerRadius(r, r)
                                        )
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.10f))
                                            ),
                                            cornerRadius = CornerRadius(r, r),
                                            style = Stroke(width = 1.1.dp.toPx())
                                        )
                                        // Glowing bottom light ribbon curving UPWARD into a dome around active tab
                                        val domeW = 42.dp.toPx()
                                        val baseY = h - 2.dp.toPx()
                                        val peakY = 5.dp.toPx()
                                        val leftStart = (cx - domeW).coerceAtLeast(r * 0.5f)
                                        val rightEnd = (cx + domeW).coerceAtMost(w - r * 0.5f)
                                        val ribbonPath = Path().apply {
                                            moveTo(r * 0.65f, baseY)
                                            lineTo(leftStart, baseY)
                                            cubicTo(cx - domeW * 0.48f, baseY, cx - domeW * 0.42f, peakY, cx, peakY)
                                            cubicTo(cx + domeW * 0.42f, peakY, cx + domeW * 0.48f, baseY, rightEnd, baseY)
                                            lineTo(w - r * 0.65f, baseY)
                                        }
                                        val fillPath = Path().apply {
                                            addPath(ribbonPath)
                                            lineTo(w - r * 0.65f, h)
                                            lineTo(r * 0.65f, h)
                                            close()
                                        }
                                        drawPath(
                                            path = fillPath,
                                            brush = Brush.radialGradient(
                                                colors = listOf(Color(0xFF5EEAD4).copy(alpha = 0.32f), Color.Transparent),
                                                center = Offset(cx, h * 0.65f),
                                                radius = domeW * 1.15f
                                            )
                                        )
                                        drawPath(
                                            path = ribbonPath,
                                            color = Color(0xFF2DD4BF).copy(alpha = 0.35f),
                                            style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                        drawPath(
                                            path = ribbonPath,
                                            brush = Brush.horizontalGradient(
                                                colors = listOf(Color(0xFF2DD4BF), Color(0xFF99F6E4), Color(0xFF2DD4BF)),
                                                startX = cx - domeW,
                                                endX = cx + domeW
                                            ),
                                            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            bottomItems.forEachIndexed { idx, (route, label, icon) ->
                                val selected = idx == highlightedIdx
                                val badgeCount = when (route) {
                                    "attendance" -> session.pendingRequestsCount
                                    "messages" -> session.unreadMessagesCount
                                    else -> 0
                                }
                                val itemColor = if (selected) {
                                    if (navTheme == NavbarThemeMode.FLOATING_ORB || navTheme == NavbarThemeMode.BEAM_CONE) Color.White else primaryCol
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                val liftPx by animateFloatAsState(
                                    targetValue = when {
                                        selected && navTheme == NavbarThemeMode.FLOATING_ORB -> -11f
                                        selected && navTheme == NavbarThemeMode.LIQUID_HILL -> -5f
                                        else -> 0f
                                    },
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 360f),
                                    label = "nav_lift"
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .onGloballyPositioned { if (showManualAppTour) { val b = it.boundsInRoot(); if (tourTargets["nav_$route"] != b) tourTargets["nav_$route"] = b } }
                                        .clip(RoundedCornerShape(22.dp))

                                        .clickable {
                                            navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            navigateToTab(route)
                                        }
                                        .padding(vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(modifier = Modifier.graphicsLayer { translationY = liftPx * density }) {
                                        if (badgeCount > 0) {
                                            BadgedBox(badge = { Badge { Text(if (badgeCount > 99) "99+" else "$badgeCount") } }) {
                                                Icon(icon, contentDescription = label, tint = itemColor)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = label, tint = itemColor)
                                        }
                                    }
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) primaryCol else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    val plusRotation by animateFloatAsState(
                        targetValue = if (showQuickMenu) 45f else 0f,
                        animationSpec = spring(dampingRatio = 0.68f, stiffness = 520f),
                        label = "quick_fab_rot"
                    )
                    Surface(
                        onClick = {
                            navHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showQuickMenu = !showQuickMenu
                        },
                        shape = CircleShape,
                        color = if (showQuickMenu) primaryCol.copy(alpha = 0.24f) else glass.glassSurfaceElevated.copy(alpha = 0.86f),
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(
                                    Color.White.copy(alpha = 0.42f),
                                    primaryCol.copy(alpha = if (showQuickMenu) 0.55f else 0.20f)
                                )
                            )
                        ),
                        modifier = Modifier
                            .size(54.dp)
                            .elasticLiquidTouch(maxDragDp = 10f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = s.quickActions,
                                tint = if (showQuickMenu) primaryCol else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .size(26.dp)
                                    .graphicsLayer { rotationZ = plusRotation }
                            )
                        }
                    }
                }
                }
            }
        ) { innerPadding ->


            PullToRefreshBox(
                isRefreshing = isRefreshing,
                onRefresh = mainViewModel::triggerManualRefresh,
                state = ptrState,
                modifier = Modifier.padding(top = innerPadding.calculateTopPadding()).imePadding(),
                indicator = {
                    LiquidGlassPullIndicator(
                        theme = session.settings.refreshTheme,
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
                NavHost(
                    navController = navController,
                    startDestination = "dashboard",
                    modifier = Modifier
                        .fillMaxSize()
                        .nestedScroll(blockFlingRefreshConnection)
                        .graphicsLayer {
                            translationY = rubberStretch * 22f
                        },
                enterTransition = {
                    fadeIn(animationSpec = tween(140, delayMillis = 45)) +
                        slideInHorizontally(animationSpec = tween(180, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))) { fullWidth -> fullWidth / 22 }
                },
                exitTransition = {
                    fadeOut(animationSpec = tween(65))
                },
                popEnterTransition = {
                    fadeIn(animationSpec = tween(140, delayMillis = 45)) +
                        slideInHorizontally(animationSpec = tween(180, easing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f))) { fullWidth -> -fullWidth / 22 }
                },
                popExitTransition = {
                    fadeOut(animationSpec = tween(65))
                }
            ) {
                composable("dashboard") {
                    val cardKeys = remember { HashSet<Int>() }
                    CompositionLocalProvider(LocalAnimatedCardKeys provides cardKeys) {
                    val dashState = hotDashState
                    val dashAttVm = sharedAttVm
                    val dashMsgVm = sharedMsgVm
                    DashboardScreen(
                        mess = session.activeMess!!,
                        isAdmin = isAdmin,
                        currentUserUid = userUid,
                        dashboard = dashState,
                        showHandoverReminder = session.showMonthEndHandoverReminder,
                        mealCutoffHour = session.settings.mealCutoffHour,
                        onPreviousMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, -1)) },
                        onNextMonth = { mainViewModel.setActiveMonthKey(shiftMonthKey(monthKey, 1)) },
                        onRegisterTourTarget = { k, r -> if (showManualAppTour && tourTargets[k] != r) tourTargets[k] = r },
                        tourActiveTargetKey = activeTourTargetKey,
                        onSubmitMealRequest = { d, period, reason ->
                            dashAttVm.submitCancellationRequest(messId, userUid, userName, d, period, reason)
                            mainViewModel.showBannerToast(if (session.settings.language == com.messmate.ai.domain.model.AppLanguage.BANGLA) "মিল রিকোয়েস্ট পাঠানো হয়েছে" else "Meal request sent")
                        },
                        onReviewMealRequest = { req, decision ->
                            dashAttVm.reviewRequest(req, userUid, userName, decision)
                        },
                        onSendBazarReminder = { targetUid, targetName ->
                            dashMsgVm.sendMessage(
                                messId = messId,
                                memberUid = targetUid,
                                memberName = targetName,
                                senderUid = userUid,
                                senderName = userName,
                                senderRole = if (isAdmin) MemberRole.ADMIN else MemberRole.MEMBER,
                                text = "আজ আপনার বাজারের পালা 🛒 ($targetName)"
                            )
                            mainViewModel.showBannerToast(if (session.settings.language == com.messmate.ai.domain.model.AppLanguage.BANGLA) "$targetName-কে রিমাইন্ডার পাঠানো হয়েছে" else "Reminder sent to $targetName")
                        },
                        onShowToast = mainViewModel::showBannerToast,
                        onNavigateRoute = { route -> navController.navigate(route) { launchSingleTop = true } }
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

                    MemberDirectoryScreen(
                        pagedMembers = paged,
                        searchQuery = search,
                        statusFilter = statusFilter,
                        sortBy = sortBy,
                        isAdmin = isAdmin,
                        actionMessage = msg,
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
                    val vm: AttendanceAndRequestsViewModel = hiltViewModel()
                    val dateIso by vm.selectedDateIso.collectAsStateWithLifecycle()
                    val members by remember(messId) { vm.observeMembers(messId) }.collectAsStateWithLifecycle(emptyList())
                    val attendance by remember(messId, dateIso) { vm.observeDateAttendance(messId, dateIso) }.collectAsStateWithLifecycle(emptyList())
                    val requests by remember(messId) { vm.observeAllRequests(messId) }.collectAsStateWithLifecycle(emptyList())
                    val feedback by vm.feedback.collectAsStateWithLifecycle()

                    AttendanceScreen(
                        selectedDateIso = dateIso,
                        members = members,
                        dateAttendance = attendance,
                        requests = requests,
                        isAdmin = isAdmin,
                        currentUserUid = userUid,
                        feedback = feedback,
                        mealCutoffHour = session.settings.mealCutoffHour,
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

                    MarketScreen(
                        monthKey = monthKey,
                        purchases = purchases,
                        members = members,
                        isAdmin = isAdmin,
                        feedback = feedback,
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

                    ExpensesScreen(
                        monthKey = monthKey,
                        members = members,
                        gasConfig = gas,
                        rents = rents,
                        otherExpenses = other,
                        isAdmin = isAdmin,
                        feedback = feedback,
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

                    PaymentsScreen(
                        monthKey = monthKey,
                        members = members,
                        payments = payments,
                        marketPurchases = purchases,
                        isAdmin = isAdmin,
                        feedback = feedback,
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

                    MonthlyBillsScreen(
                        monthKey = monthKey,
                        summary = summary,
                        snapshot = snapshot,
                        validationResult = validation,
                        isAdmin = isAdmin,
                        feedback = feedback,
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

                composable("ai_parser") {
                    val vm: AiParserViewModel = hiltViewModel()
                    val membersVm: MembersViewModel = hiltViewModel()
                    val aiUiState by vm.uiState.collectAsStateWithLifecycle()
                    val members by remember(messId) { membersVm.observeAllMembers(messId) }.collectAsStateWithLifecycle(emptyList())

                    AiCommandParserScreen(
                        isAdmin = isAdmin,
                        uiState = aiUiState,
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
                        onDismissError = vm::dismissError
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
        LiquidGlassToastBanner(message = updateCheckMessage)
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
        AnimatedVisibility(
            visible = showQuickMenu,
            enter = fadeIn(tween(200)) + scaleIn(
                initialScale = 0.78f,
                transformOrigin = TransformOrigin(0.92f, 1f),
                animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f)
            ) + slideInVertically(animationSpec = tween(220)) { it / 5 },
            exit = fadeOut(tween(150)) + scaleOut(
                targetScale = 0.84f,
                transformOrigin = TransformOrigin(0.92f, 1f),
                animationSpec = tween(150)
            ),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 16.dp, end = 16.dp, bottom = 84.dp)
        ) {
            val glass = LocalGlassPalette.current
            val quickItems = remember(isAdmin, s) {
                listOf(
                    Triple("attendance", s.navMeals, Icons.Outlined.Restaurant),
                    Triple("market", s.navMarket, Icons.Outlined.ShoppingBasket),
                    Triple("payments", s.payments, Icons.Outlined.Payments),
                    Triple("members", s.members, Icons.Outlined.Groups),
                    Triple("expenses", s.expenses, Icons.Outlined.ReceiptLong),
                    Triple("ai_parser", s.offlineAi, Icons.Outlined.AutoAwesome),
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
                                        navController.navigate(route) { launchSingleTop = true }
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    color = glass.glassSurface.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, glass.glassBorderTop),
                                    modifier = Modifier
                                        .weight(1f)
                                        .elasticLiquidTouch(maxDragDp = 8f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = label,
                                            tint = if (route == "ai_parser") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
