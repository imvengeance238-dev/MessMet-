package com.messmate.ai.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.model.AppSettings
import com.messmate.ai.domain.model.cutoffMinutesFor
import com.messmate.ai.domain.model.formatCutoffTime
import com.messmate.ai.domain.model.isMealCutoffPassed
import com.messmate.ai.domain.model.AttendanceStatus
import com.messmate.ai.domain.model.CancellationRequestStatus
import com.messmate.ai.domain.model.MealCancellationRequest
import com.messmate.ai.domain.model.MealPeriod
import com.messmate.ai.domain.model.Mess
import com.messmate.ai.ui.components.*
import com.messmate.ai.ui.theme.LocalGlassPalette
import com.messmate.ai.ui.theme.LocalStrings
import com.messmate.ai.ui.viewmodel.DashboardUiState
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun DashboardScreen(
    mess: Mess,
    isAdmin: Boolean,
    currentUserUid: String = "",
    dashboard: DashboardUiState,
    showHandoverReminder: Boolean,
    mealCutoffHour: Int = 10,
    appSettings: AppSettings = AppSettings(),
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    onSubmitMealRequest: (String, MealPeriod, String) -> Unit = { _, _, _ -> },
    onReviewMealRequest: (MealCancellationRequest, CancellationRequestStatus) -> Unit = { _, _ -> },
    onSendBazarReminder: (String, String) -> Unit = { _, _ -> },
    onShowToast: (String) -> Unit = {},
    tourActiveTargetKey: String? = null,
    onRegisterTourTarget: (String, Rect) -> Unit = { _, _ -> },
    onOpenAiWithExpand: (Rect?) -> Unit = { onNavigateRoute("ai_parser") },
    onOpenCutoffSettings: () -> Unit = {}
) {
    val glass = LocalGlassPalette.current
    val s = LocalStrings.current
    val isBangla = s.navHome == "হোম"
    val clipboard = LocalClipboardManager.current
    val listState = rememberLazyListState()
    var showQuickRequestDialog by remember { mutableStateOf(false) }
    var cutoffBlockedMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(tourActiveTargetKey, showHandoverReminder) {
        val offset = if (showHandoverReminder) 1 else 0
        val idx = when (tourActiveTargetKey) {
            "tour_month", "tour_live_balance", "tour_bazar_roster", "tour_settings" -> 0
            "metric_members", "metric_today_meals", "metric_meal_rate", "metric_other_expenses",
            "metric_payments", "metric_outstanding", "metric_my_meals", "metric_my_bill" -> 2 + offset
            "metric_my_payments", "metric_my_due" -> 3 + offset
            else -> null
        }
        if (idx != null) {
            listState.animateScrollToItem(idx)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "home_unified_hero") {
            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                // 1. Mess Header & Role
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(mess.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (isAdmin) "${s.adminWorkspace} • ${s.inviteLabel}: ${mess.inviteCode}" else s.memberWorkspace,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isAdmin) {
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(mess.inviteCode))
                                        onShowToast(s.copiedToast)
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy invite code", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                    AssistChip(
                        onClick = { onNavigateRoute("settings") },
                        label = { Text(if (isAdmin) s.adminWorkspace else s.memberWorkspace) },
                        leadingIcon = {
                            Icon(
                                if (isAdmin) Icons.Outlined.AdminPanelSettings else Icons.Outlined.Person,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 2. Month Selector
                Box(modifier = Modifier.onGloballyPositioned { onRegisterTourTarget("tour_month", it.boundsInRoot()) }) {
                    MonthSelectorBar(
                        monthKey = dashboard.monthKey,
                        isClosed = dashboard.isClosed,
                        onPreviousMonth = onPreviousMonth,
                        onNextMonth = onNextMonth
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // 3. Clean Meal Cutoff Times Pill
                Surface(
                    onClick = onOpenCutoffSettings,
                    shape = RoundedCornerShape(14.dp),
                    color = glass.glassSurface.copy(alpha = 0.50f),
                    border = BorderStroke(1.dp, glass.glassBorderTop.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isBangla) {
                                "কাট-অফ: সকাল ${formatCutoffTime(appSettings.breakfastCutoffMinutes)} • দুপুর ${formatCutoffTime(appSettings.lunchCutoffMinutes)} • রাত ${formatCutoffTime(appSettings.dinnerCutoffMinutes)}"
                            } else {
                                "Cutoff: B ${formatCutoffTime(appSettings.breakfastCutoffMinutes)} • L ${formatCutoffTime(appSettings.lunchCutoffMinutes)} • D ${formatCutoffTime(appSettings.dinnerCutoffMinutes)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isAdmin) {
                            Icon(
                                Icons.Outlined.Edit,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                // 4. Live Balance Summary
                dashboard.myBill?.let { myBill ->
                    val totalCredit = myBill.paymentsTotal + myBill.marketPayerCredit
                    val netDiff = totalCredit - myBill.totalCharges
                    val isPositive = netDiff >= 0.0
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.25f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .onGloballyPositioned { onRegisterTourTarget("tour_live_balance", it.boundsInRoot()) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                if (isBangla) "আমার চলতি ব্যালেন্স" else "My Live Balance",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = (if (isPositive) glass.positive else glass.warning).copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = (if (isPositive) "+" else "-") + formatTaka(kotlin.math.abs(netDiff)),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isPositive) glass.positive else glass.warning
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(if (isBangla) "মোট জমা" else "Paid + Credit", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatTaka(totalCredit), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = glass.positive)
                                if (myBill.marketPayerCredit > 0.0) {
                                    Text(
                                        if (isBangla) "(বাজার ${formatTaka(myBill.marketPayerCredit)})" else "(Mkt ${formatTaka(myBill.marketPayerCredit)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(if (isBangla) "আমার মিল" else "My Meals", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("${dashboard.myWeightedMeals}", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(if (isBangla) "সম্ভাব্য বিল" else "Est. Bill", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(formatTaka(myBill.totalCharges), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // 5. Bazar Duty Roster
                if (!dashboard.bazarDutyTodayMember.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.25f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(
                                if (tourActiveTargetKey != null) {
                                    Modifier.onGloballyPositioned { onRegisterTourTarget("tour_bazar_roster", it.boundsInRoot()) }
                                } else Modifier
                            )
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.ShoppingBag, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp))
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (isBangla) "আজকের বাজারের পালা: ${dashboard.bazarDutyTodayMember}" else "Today's Bazar Duty: ${dashboard.bazarDutyTodayMember}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (!dashboard.bazarDutyTomorrowMember.isNullOrBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        if (isBangla) "আগামীকাল: ${dashboard.bazarDutyTomorrowMember}" else "Tomorrow: ${dashboard.bazarDutyTomorrowMember}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        val bazarUid = dashboard.bazarDutyTodayUid
                        if (!bazarUid.isNullOrBlank() && bazarUid != currentUserUid) {
                            val isAfternoon = java.time.LocalTime.now().hour >= 14
                            val alreadySent = if (isAfternoon) dashboard.bazarAfternoonSent else dashboard.bazarMorningSent
                            val btnText = if (alreadySent) {
                                if (isAfternoon) (if (isBangla) "আজকের রিমাইন্ডার পাঠানো হয়েছে" else "Sent Today")
                                else (if (isBangla) "সকালের রিমাইন্ডার পাঠানো হয়েছে" else "Sent (AM)")
                            } else {
                                if (isBangla) "রিমাইন্ডার পাঠান" else "Send Reminder"
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            GlassPillButton(
                                text = btnText,
                                primary = !alreadySent,
                                enabled = !alreadySent,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = {
                                    onSendBazarReminder(bazarUid, dashboard.bazarDutyTodayMember ?: "")
                                }
                            )
                        }
                    }
                }
            }
        }

        if (showHandoverReminder) {
            item(key = "handover_reminder") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateRoute("settings") }
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, null, tint = glass.warning)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.adminHandover, style = MaterialTheme.typography.titleMedium, color = glass.warning)
                            Text(
                                if (isBangla) "মাস শেষে এডমিন হ্যান্ডওভার রিমাইন্ডার" else "Month-end handover reminder",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        // Admin-Only Smart Meal UX:
        // Admin sees Pending Meal Requests with 1-tap Approve/Reject; Member sees Today's Meal status + 1-tap Request
        if (isAdmin && dashboard.pendingRequests.isNotEmpty()) {
            item(key = "admin_pending_requests") {
                LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isBangla) "পেন্ডিং মিল রিকোয়েস্ট (${dashboard.pendingRequests.size})" else "Pending Meal Requests (${dashboard.pendingRequests.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = glass.warning
                        )
                        TextButton(onClick = { onNavigateRoute("attendance") }, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                            Text(if (isBangla) "সব দেখুন" else "View All", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    dashboard.pendingRequests.take(2).forEach { req ->
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${req.memberName} • ${periodLabel(req.mealPeriod, isBangla)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${req.dateIso}${if (req.reason.isNotBlank()) " — ${req.reason}" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onReviewMealRequest(req, CancellationRequestStatus.REJECTED) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(if (isBangla) "বাতিল" else "Reject", style = MaterialTheme.typography.labelSmall)
                                }
                                Button(
                                    onClick = { onReviewMealRequest(req, CancellationRequestStatus.APPROVED) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(if (isBangla) "অনুমোদন" else "Approve", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        } else if (!isAdmin) {
            item(key = "member_today_meals_request") {
                val recMap = dashboard.myTodayRecords.associateBy { it.mealPeriod }
                LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            if (isBangla) "আমার আজকের মিল" else "My Today's Meals",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isBangla) "কাট-অফ: স ${formatCutoffTime(appSettings.breakfastCutoffMinutes)} • দু ${formatCutoffTime(appSettings.lunchCutoffMinutes)} • রা ${formatCutoffTime(appSettings.dinnerCutoffMinutes)}" else "Cutoff: B ${formatCutoffTime(appSettings.breakfastCutoffMinutes)} • L ${formatCutoffTime(appSettings.lunchCutoffMinutes)} • D ${formatCutoffTime(appSettings.dinnerCutoffMinutes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MealPeriod.entries.forEach { period ->
                            val st = recMap[period]?.status ?: AttendanceStatus.NOT_RECORDED
                            val stText = when (st) {
                                AttendanceStatus.PRESENT -> s.mealOn
                                AttendanceStatus.ABSENT -> s.mealOff
                                AttendanceStatus.NOT_RECORDED -> "—"
                            }
                            val stColor = when (st) {
                                AttendanceStatus.PRESENT -> glass.positive
                                AttendanceStatus.ABSENT -> glass.negative
                                AttendanceStatus.NOT_RECORDED -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = stColor.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, stColor.copy(alpha = 0.3f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(periodLabel(period, isBangla), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(stText, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = stColor)
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassPillButton(
                        text = if (isBangla) "এডমিনকে মিল রিকোয়েস্ট পাঠান" else "Request Meal Change",
                        onClick = { showQuickRequestDialog = true },
                        primary = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Sleek Bangla AI Assistant Banner (uses standard app navigation transition)
        item(key = "bangla_ai_hero") {
            LiquidGlassCard(
                elevated = true,
                elasticTouch = false,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onOpenAiWithExpand(null) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.40f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.AutoAwesome, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                if (isBangla) "বাংলা AI সহকারী" else "Bangla AI Assistant",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(shape = RoundedCornerShape(50), color = glass.positive.copy(alpha = 0.16f)) {
                                Text("LIVE", modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp), style = MaterialTheme.typography.labelSmall, color = glass.positive, fontWeight = FontWeight.Bold)
                            }
                        }
                        Text(
                            if (isBangla) "বাজার, মিল, হিসাব বা ফাইল বিশ্লেষণ বাংলায় বলুন" else "Ask or manage meals, market & files in Bangla",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }


        if (isAdmin) {
            item(key = "admin_overview_unified") {
                LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Analytics, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                if (isBangla) "মেস ওভারভিউ" else "Mess Overview",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (dashboard.pendingRequestsCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = glass.warning.copy(alpha = 0.16f),
                                onClick = { onNavigateRoute("attendance") }
                            ) {
                                Text(
                                    text = if (isBangla) "${dashboard.pendingRequestsCount} রিকোয়েস্ট" else "${dashboard.pendingRequestsCount} req",
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = glass.warning
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Clean 2x2 unified stat grid
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(glass.glassSurface.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .onGloballyPositioned { onRegisterTourTarget("metric_members", it.boundsInRoot()) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Groups, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                Text(s.totalMembers, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("${dashboard.totalMembers}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(glass.glassSurface.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .onGloballyPositioned { onRegisterTourTarget("metric_today_meals", it.boundsInRoot()) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Restaurant, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                Text(s.todaysMeals, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("${dashboard.todayPresentMeals}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("∑ ${dashboard.totalWeightedMeals}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(glass.glassSurface.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .onGloballyPositioned { onRegisterTourTarget("metric_meal_rate", it.boundsInRoot()) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Calculate, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                Text(s.mealRate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                if (dashboard.isClosed) formatTaka(dashboard.currentMealRate) else if (isBangla) "মাস শেষে" else "Month-End",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                (if (isBangla) "বাজার " else "Market ") + formatTaka(dashboard.marketExpense),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .background(glass.glassSurface.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .onGloballyPositioned { onRegisterTourTarget("metric_other_expenses", it.boundsInRoot()) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.ReceiptLong, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                                Text(s.otherExpenses, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(formatTaka(dashboard.totalOtherExpenses), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = glass.glassBorderBottom.copy(alpha = 0.25f))
                    Spacer(modifier = Modifier.height(10.dp))

                    // Unified Collection vs Outstanding Strip
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.onGloballyPositioned { onRegisterTourTarget("metric_payments", it.boundsInRoot()) }) {
                            Text(s.payments, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatTaka(dashboard.totalPayments), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = glass.positive)
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.onGloballyPositioned { onRegisterTourTarget("metric_outstanding", it.boundsInRoot()) }
                        ) {
                            Text(s.outstanding, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatTaka(dashboard.totalOutstanding),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (dashboard.totalOutstanding > 0) glass.warning else glass.positive
                            )
                        }
                    }
                    val totalBillPool = (dashboard.totalPayments + dashboard.totalOutstanding).coerceAtLeast(1.0)
                    val collectedRatio = (dashboard.totalPayments / totalBillPool).toFloat().coerceIn(0f, 1f)
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { collectedRatio },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                        color = glass.positive,
                        trackColor = glass.glassSurface.copy(alpha = 0.55f)
                    )
                }
            }
        } else {
            val myBill = dashboard.myBill
            item(key = "member_row_1") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(
                        title = s.myMeals,
                        value = "${dashboard.myWeightedMeals}",
                        subtitle = if (dashboard.isClosed) formatTaka(dashboard.currentMealRate) else if (isBangla) "মাস শেষে" else "Month-End",
                        icon = Icons.Outlined.Restaurant,
                        modifier = Modifier.weight(1f).onGloballyPositioned { onRegisterTourTarget("metric_my_meals", it.boundsInRoot()) }
                    )
                    MetricTile(
                        title = s.monthlyBill,
                        value = formatTaka(myBill?.netPayable ?: 0.0),
                        icon = Icons.Outlined.Receipt,
                        modifier = Modifier.weight(1f).onGloballyPositioned { onRegisterTourTarget("metric_my_bill", it.boundsInRoot()) }
                    )
                }
            }
            item(key = "member_row_2") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(
                        title = s.myPayments,
                        value = formatTaka(myBill?.paymentsTotal ?: 0.0),
                        icon = Icons.Outlined.Payments,
                        accentColor = glass.positive,
                        modifier = Modifier.weight(1f).onGloballyPositioned { onRegisterTourTarget("metric_my_payments", it.boundsInRoot()) }
                    )
                    MetricTile(
                        title = s.remainingDue,
                        value = formatTaka(myBill?.remainingBalance ?: 0.0),
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accentColor = if ((myBill?.remainingBalance ?: 0.0) > 0) glass.warning else glass.positive,
                        modifier = Modifier.weight(1f).onGloballyPositioned { onRegisterTourTarget("metric_my_due", it.boundsInRoot()) }
                    )
                }
            }
            item(key = "member_messages_preview") {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateRoute("messages") }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.adminMessages, style = MaterialTheme.typography.titleMedium)
                            Text(
                                dashboard.recentAdminMessage ?: if (isBangla) "এডমিনকে মেসেজ করতে ট্যাপ করুন" else "Tap to message Admin",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (dashboard.myUnreadMessagesCount > 0) {
                            Badge { Text("${dashboard.myUnreadMessagesCount}") }
                        }
                    }
                }
            }
        }
    }

    if (showQuickRequestDialog) {
        val todayIso = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
        val tomorrowIso = remember { LocalDate.now().plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE) }
        var reqDateIso by remember { mutableStateOf(todayIso) }
        var period by remember { mutableStateOf(MealPeriod.LUNCH) }
        var reason by remember { mutableStateOf("") }
        val cutoffTimeText = formatCutoffTime(appSettings.cutoffMinutesFor(period))
        val isCutoffPassed = isMealCutoffPassed(reqDateIso, period, appSettings)
        GlassModalDialog(onDismissRequest = { showQuickRequestDialog = false }) {
            Text(
                if (isBangla) "মিল পরিবর্তনের অনুরোধ" else "Meal Request",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = reqDateIso == todayIso,
                    onClick = { reqDateIso = todayIso },
                    label = { Text(if (isBangla) "আজ ($todayIso)" else "Today") }
                )
                FilterChip(
                    selected = reqDateIso == tomorrowIso,
                    onClick = { reqDateIso = tomorrowIso },
                    label = { Text(if (isBangla) "কাল ($tomorrowIso)" else "Tomorrow") }
                )
            }
            if (isCutoffPassed) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    if (isBangla) "এই বেলার কাট-অফ সময় ($cutoffTimeText) পার হয়ে গেছে — আজকের জন্য রিকোয়েস্ট পাঠানো যাবে না।"
                    else "Cutoff ($cutoffTimeText) has passed for this meal today.",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.negative
                )
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    if (isBangla) "কাট-অফ সময়: $cutoffTimeText" else "Cutoff: $cutoffTimeText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MealPeriod.entries.forEach { p ->
                    FilterChip(selected = period == p, onClick = { period = p }, label = { Text(periodLabel(p, isBangla), maxLines = 1) })
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text(if (isBangla) "কারণ (যেমন: বাইরে খাবো)" else "Reason") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = if (isBangla) "বাতিল" else "Cancel", primary = false, onClick = { showQuickRequestDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(
                    text = if (isBangla) "পাঠান" else "Submit",
                    primary = true,
                    onClick = {
                        if (isCutoffPassed) {
                            showQuickRequestDialog = false
                            cutoffBlockedMessage = if (isBangla) {
                                "আজকের ${periodLabel(period, true)} মিল বন্ধের কাট-অফ সময় ($cutoffTimeText) পার হয়ে গেছে। তাই অ্যাডমিনের কাছে রিকোয়েস্ট পাঠানো যাবে না; তবে আপনি আগামীকালের মিলের জন্য রিকোয়েস্ট পাঠাতে পারবেন।"
                            } else {
                                "The cutoff time ($cutoffTimeText) for ${period.displayName} has already passed today. You can still request for tomorrow."
                            }
                        } else {
                            onSubmitMealRequest(reqDateIso, period, reason.trim())
                            showQuickRequestDialog = false
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (cutoffBlockedMessage != null) {
        GlassModalDialog(onDismissRequest = { cutoffBlockedMessage = null }) {
            Text(
                if (isBangla) "মিল কাট-অফ সময় পার হয়েছে" else "Meal Cutoff Passed",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = glass.negative
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(cutoffBlockedMessage!!, style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(14.dp))
            GlassPillButton(
                text = if (isBangla) "বুঝেছি" else "OK",
                primary = true,
                onClick = { cutoffBlockedMessage = null },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun periodLabel(period: MealPeriod, isBangla: Boolean): String = if (isBangla) {
    when (period) {
        MealPeriod.BREAKFAST -> "সকাল"
        MealPeriod.LUNCH -> "দুপুর"
        MealPeriod.DINNER -> "রাত"
    }
} else {
    period.displayName
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 540f),
        label = "qaGlassPress"
    )
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(16.dp),
        color = glass.glassSurfaceElevated.copy(alpha = if (isPressed) 0.96f else 0.72f),
        border = BorderStroke(
            1.dp,
            if (isPressed) MaterialTheme.colorScheme.primary.copy(alpha = 0.75f) else glass.glassBorderTop
        ),
        modifier = modifier
            .elasticLiquidTouch(maxDragDp = 12f)
            .height(68.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
