package com.messmate.ai.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.model.Mess
import com.messmate.ai.ui.components.*
import com.messmate.ai.ui.theme.LocalGlassPalette
import com.messmate.ai.ui.theme.LocalStrings
import com.messmate.ai.ui.viewmodel.DashboardUiState

@Composable
fun DashboardScreen(
    mess: Mess,
    isAdmin: Boolean,
    dashboard: DashboardUiState,
    showHandoverReminder: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onNavigateRoute: (String) -> Unit,
    onRegisterTourTarget: (String, Rect) -> Unit = { _, _ -> }
) {
    val glass = LocalGlassPalette.current
    val s = LocalStrings.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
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
                                        Toast.makeText(context, s.copiedToast, Toast.LENGTH_SHORT).show()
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
                            Text("Month-end handover reminder", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        }

        item(key = "month_selector") {
            Box(modifier = Modifier.onGloballyPositioned { onRegisterTourTarget("tour_month", it.boundsInRoot()) }) {
                MonthSelectorBar(
                monthKey = dashboard.monthKey,
                isClosed = dashboard.isClosed,
                onPreviousMonth = onPreviousMonth,
                onNextMonth = onNextMonth
                )
            }
        }

        item(key = "quick_actions") {
            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Text(s.quickActions, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(s.navMeals, Icons.Outlined.Restaurant, Modifier.weight(1f)) { onNavigateRoute("attendance") }
                    QuickActionTile(s.navMarket, Icons.Outlined.ShoppingBasket, Modifier.weight(1f)) { onNavigateRoute("market") }
                    QuickActionTile(s.payments, Icons.Outlined.Payments, Modifier.weight(1f)) { onNavigateRoute("payments") }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickActionTile(s.members, Icons.Outlined.Groups, Modifier.weight(1f)) { onNavigateRoute("members") }
                    QuickActionTile(s.expenses, Icons.Outlined.ReceiptLong, Modifier.weight(1f).onGloballyPositioned { onRegisterTourTarget("qa_expenses", it.boundsInRoot()) }) { onNavigateRoute("expenses") }
                    if (isAdmin) {
                        QuickActionTile(s.offlineAi, Icons.Outlined.AutoAwesome, Modifier.weight(1f)) { onNavigateRoute("ai_parser") }
                    } else {
                        QuickActionTile(s.reports, Icons.Outlined.Assessment, Modifier.weight(1f)) { onNavigateRoute("reports") }
                    }
                }
            }
        }

        if (isAdmin) {
            item(key = "admin_row_1") {
                Row(modifier = Modifier.fillMaxWidth().onGloballyPositioned { onRegisterTourTarget("home_metrics", it.boundsInRoot()) }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(
                        title = s.totalMembers,
                        value = "${dashboard.totalMembers}",
                        icon = Icons.Outlined.Groups,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = s.todaysMeals,
                        value = "${dashboard.todayPresentMeals}",
                        subtitle = "∑ ${dashboard.totalWeightedMeals}",
                        icon = Icons.Outlined.Restaurant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item(key = "admin_row_2") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(
                        title = s.mealRate,
                        value = if (dashboard.isClosed) formatTaka(dashboard.currentMealRate) else "Month-End",
                        subtitle = formatTaka(dashboard.marketExpense),
                        icon = Icons.Outlined.Calculate,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = s.otherExpenses,
                        value = formatTaka(dashboard.totalOtherExpenses),
                        icon = Icons.Outlined.ReceiptLong,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            item(key = "admin_row_3") {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(
                        title = s.payments,
                        value = formatTaka(dashboard.totalPayments),
                        icon = Icons.Outlined.Payments,
                        accentColor = glass.positive,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = s.outstanding,
                        value = formatTaka(dashboard.totalOutstanding),
                        subtitle = if (dashboard.pendingRequestsCount > 0) "${dashboard.pendingRequestsCount} req" else null,
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accentColor = if (dashboard.totalOutstanding > 0) glass.warning else glass.positive,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            val myBill = dashboard.myBill
            item(key = "member_row_1") {
                Row(modifier = Modifier.fillMaxWidth().onGloballyPositioned { onRegisterTourTarget("home_metrics", it.boundsInRoot()) }, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MetricTile(
                        title = s.myMeals,
                        value = "${dashboard.myWeightedMeals}",
                        subtitle = formatTaka(dashboard.currentMealRate),
                        icon = Icons.Outlined.Restaurant,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = s.monthlyBill,
                        value = formatTaka(myBill?.netPayable ?: 0.0),
                        icon = Icons.Outlined.Receipt,
                        modifier = Modifier.weight(1f)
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
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = s.remainingDue,
                        value = formatTaka(myBill?.remainingBalance ?: 0.0),
                        icon = Icons.Outlined.AccountBalanceWallet,
                        accentColor = if ((myBill?.remainingBalance ?: 0.0) > 0) glass.warning else glass.positive,
                        modifier = Modifier.weight(1f)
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
                                dashboard.recentAdminMessage ?: "Tap to message Admin",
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
}

@Composable
private fun QuickActionTile(
    label: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.height(68.dp),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}
