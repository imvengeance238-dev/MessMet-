package com.messmate.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.model.*
import com.messmate.ai.ui.components.EmptyStateGlass
import com.messmate.ai.ui.components.GlassModalDialog
import com.messmate.ai.ui.components.GlassPillButton
import com.messmate.ai.ui.components.LiquidGlassCard
import com.messmate.ai.ui.components.ReadOnlyArchiveBanner
import com.messmate.ai.ui.components.isCurrentMonth
import java.time.YearMonth
import com.messmate.ai.ui.theme.LocalGlassPalette
import com.messmate.ai.ui.theme.LocalStrings
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun AttendanceScreen(
    selectedDateIso: String,
    members: List<Member>,
    dateAttendance: List<AttendanceRecord>,
    requests: List<MealCancellationRequest>,
    isAdmin: Boolean,
    currentUserUid: String,
    feedback: String?,
    onDateChange: (String) -> Unit,
    onSetAttendance: (String, String, MealPeriod, AttendanceStatus) -> Unit,
    onCopyYesterday: () -> Unit = {},
    onSubmitCancellationRequest: (String, MealPeriod, String) -> Unit,
    onReviewRequest: (MealCancellationRequest, CancellationRequestStatus) -> Unit,
    onDismissFeedback: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCancelDialog by remember { mutableStateOf(false) }
    val glass = LocalGlassPalette.current
    val s = LocalStrings.current
    val selectedMonthKey = runCatching { YearMonth.from(LocalDate.parse(selectedDateIso)).toString() }.getOrDefault("")
    val canEditSelectedDate = isCurrentMonth(selectedMonthKey)
    val canGoNextDay = runCatching {
        !YearMonth.from(LocalDate.parse(selectedDateIso).plusDays(1)).isAfter(YearMonth.now())
    }.getOrDefault(false)

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        if (feedback != null) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(feedback, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismissFeedback) { Text("OK") }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text(s.navMeals) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = {
                val pending = requests.count { it.status == CancellationRequestStatus.PENDING }
                Text(if (pending > 0) "Requests ($pending)" else "Requests")
            })
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (selectedTab == 0) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        val prev = LocalDate.parse(selectedDateIso).minusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
                        onDateChange(prev)
                    }) { Icon(Icons.Outlined.ChevronLeft, "Previous day") }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(selectedDateIso, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("0.5 / 1.0 / 0.5", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(
                        enabled = canGoNextDay,
                        onClick = {
                            val next = LocalDate.parse(selectedDateIso).plusDays(1).format(DateTimeFormatter.ISO_LOCAL_DATE)
                            onDateChange(next)
                        }
                    ) {
                        Icon(
                            Icons.Outlined.ChevronRight,
                            "Next day",
                            tint = if (canGoNextDay) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.25f)
                        )
                    }
                }
                if (!canEditSelectedDate) {
                    Spacer(modifier = Modifier.height(8.dp))
                    ReadOnlyArchiveBanner(selectedMonthKey)
                }
                if (isAdmin && canEditSelectedDate && members.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                members.forEach { m ->
                                    MealPeriod.entries.forEach { p ->
                                        onSetAttendance(m.uid, m.fullName, p, AttendanceStatus.PRESENT)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.DoneAll, null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.markAllPresent, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        }
                        GlassPillButton(
                            text = "গতকাল কপি",
                            onClick = onCopyYesterday,
                            primary = false
                        )
                    }
                } else if (!isAdmin && canEditSelectedDate) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(onClick = { showCancelDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.EventBusy, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Request Meal Off")
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (members.isEmpty()) {
                EmptyStateGlass(Icons.Outlined.PeopleOutline, "No active members", "Add members first to record attendance.")
            } else {
                val recordMap = remember(dateAttendance) {
                    dateAttendance.associateBy { "${it.memberUid}_${it.mealPeriod.name}" }
                }
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(members, key = { it.uid }) { member ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(member.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(modifier = Modifier.height(6.dp))
                            MealPeriod.entries.forEach { period ->
                                val status = recordMap["${member.uid}_${period.name}"]?.status ?: AttendanceStatus.NOT_RECORDED
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${period.displayName} (${period.weight})", style = MaterialTheme.typography.bodyMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        AttendanceStatus.entries.forEach { option ->
                                            val label = when (option) {
                                                AttendanceStatus.PRESENT -> s.mealOn
                                                AttendanceStatus.ABSENT -> s.mealOff
                                                AttendanceStatus.NOT_RECORDED -> "—"
                                            }
                                            val selected = status == option
                                            FilterChip(
                                                selected = selected,
                                                onClick = {
                                                    if (isAdmin) {
                                                        onSetAttendance(member.uid, member.fullName, period, option)
                                                    }
                                                },
                                                enabled = isAdmin && canEditSelectedDate || selected,
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val visibleRequests = if (isAdmin) requests else requests.filter { it.memberUid == currentUserUid }
            if (!isAdmin) {
                Button(onClick = { showCancelDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("New Cancellation Request")
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            if (visibleRequests.isEmpty()) {
                EmptyStateGlass(Icons.Outlined.Inbox, "No meal requests", "Cancellation requests appear here.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visibleRequests, key = { it.id }) { req ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(req.memberName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    req.status.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = when (req.status) {
                                        CancellationRequestStatus.APPROVED -> glass.positive
                                        CancellationRequestStatus.REJECTED -> glass.negative
                                        CancellationRequestStatus.PENDING -> glass.warning
                                        CancellationRequestStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                            Text("${req.dateIso} • ${req.mealPeriod.displayName}", style = MaterialTheme.typography.bodyMedium)
                            Text("Reason: ${req.reason}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

                            if (isAdmin && req.status == CancellationRequestStatus.PENDING) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onReviewRequest(req, CancellationRequestStatus.APPROVED) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Approve") }
                                    OutlinedButton(
                                        onClick = { onReviewRequest(req, CancellationRequestStatus.REJECTED) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Reject") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCancelDialog) {
        var period by remember { mutableStateOf(MealPeriod.LUNCH) }
        var reason by remember { mutableStateOf("") }
        GlassModalDialog(onDismissRequest = { showCancelDialog = false }) {
            Text("Meal Off ($selectedDateIso)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MealPeriod.entries.forEach { p ->
                    FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p.displayName, maxLines = 1) })
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(value = reason, onValueChange = { reason = it }, label = { Text("Reason") }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showCancelDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(text = "Submit", primary = true, onClick = { onSubmitCancellationRequest(selectedDateIso, period, reason); showCancelDialog = false }, modifier = Modifier.weight(1f))
            }
        }
    }
}
