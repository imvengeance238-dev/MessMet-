package com.messmate.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.model.*
import com.messmate.ai.ui.components.EmptyStateGlass
import com.messmate.ai.ui.components.GlassModalDialog
import com.messmate.ai.ui.components.GlassPillButton
import com.messmate.ai.ui.components.LiquidGlassCard
import com.messmate.ai.ui.components.ReadOnlyArchiveBanner
import com.messmate.ai.ui.components.isCurrentMonth
import com.messmate.ai.ui.theme.LocalGlassPalette
import com.messmate.ai.ui.theme.LocalStrings
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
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
    mealCutoffHour: Int = 10,
    appSettings: AppSettings = AppSettings(),
    onDateChange: (String) -> Unit,
    onSetAttendance: (String, String, MealPeriod, AttendanceStatus) -> Unit,
    onCopyYesterday: () -> Unit = {},
    onSubmitCancellationRequest: (String, MealPeriod, String) -> Unit,
    onReviewRequest: (MealCancellationRequest, CancellationRequestStatus) -> Unit,
    onAddGuestMeal: (String, String, MealPeriod, Int) -> Unit = { _, _, _, _ -> },
    onDismissFeedback: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCancelDialog by remember { mutableStateOf(false) }
    var cutoffBlockedMessage by remember { mutableStateOf<String?>(null) }
    var guestTargetMember by remember { mutableStateOf<Member?>(null) }
    val glass = LocalGlassPalette.current
    val s = LocalStrings.current
    val isBangla = s.navHome == "হোম"
    val selectedMonthKey = runCatching { YearMonth.from(LocalDate.parse(selectedDateIso)).toString() }.getOrDefault("")
    val canEditSelectedDate = isCurrentMonth(selectedMonthKey)
    val canGoNextDay = runCatching {
        !YearMonth.from(LocalDate.parse(selectedDateIso).plusDays(1)).isAfter(YearMonth.now())
    }.getOrDefault(false)
    val todayIso = remember { LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE) }
    val isPastCutoffToday = selectedDateIso == todayIso && LocalTime.now().hour >= mealCutoffHour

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
                val base = if (isBangla) "রিকোয়েস্ট" else "Requests"
                Text(if (pending > 0) "$base ($pending)" else base)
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
                        Text(
                            if (isBangla) "০.৫/১.০/০.৫ • স ${formatCutoffTime(appSettings.breakfastCutoffMinutes)} • দু ${formatCutoffTime(appSettings.lunchCutoffMinutes)} • রা ${formatCutoffTime(appSettings.dinnerCutoffMinutes)}" else "0.5/1.0/0.5 • B ${formatCutoffTime(appSettings.breakfastCutoffMinutes)} • L ${formatCutoffTime(appSettings.lunchCutoffMinutes)} • D ${formatCutoffTime(appSettings.dinnerCutoffMinutes)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isPastCutoffToday) glass.warning else MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                        GlassPillButton(
                            text = s.markAllPresent,
                            primary = true,
                            onClick = {
                                members.forEach { m ->
                                    MealPeriod.entries.forEach { p ->
                                        onSetAttendance(m.uid, m.fullName, p, AttendanceStatus.PRESENT)
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                        GlassPillButton(
                            text = if (isBangla) "গতকাল কপি" else "Copy Prev",
                            onClick = onCopyYesterday,
                            primary = false,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else if (!isAdmin && canEditSelectedDate) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FilledTonalButton(onClick = { showCancelDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.EventBusy, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (isBangla) {
                                if (isPastCutoffToday) "মিল রিকোয়েস্ট (Late)" else "মিল পরিবর্তনের রিকোয়েস্ট"
                            } else {
                                if (isPastCutoffToday) "Request Meal Change (Late)" else "Request Meal Off / On"
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            if (members.isEmpty()) {
                EmptyStateGlass(
                    Icons.Outlined.PeopleOutline,
                    if (isBangla) "কোনো সক্রিয় মেম্বার নেই" else "No active members",
                    if (isBangla) "প্রথমে মেম্বার যোগ করুন।" else "Add members first to record attendance."
                )
            } else {
                val recordMap = remember(dateAttendance) {
                    dateAttendance.filter { !it.id.contains("_GUEST_") }.associateBy { "${it.memberUid}_${it.mealPeriod.name}" }
                }
                val guestCountMap = remember(dateAttendance) {
                    dateAttendance
                        .filter { it.id.contains("_GUEST_") && it.status == AttendanceStatus.PRESENT }
                        .groupingBy { "${it.memberUid}_${it.mealPeriod.name}" }
                        .eachCount()
                }
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(members, key = { it.uid }) { member ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(member.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                if (isAdmin && canEditSelectedDate) {
                                    AssistChip(
                                        onClick = { guestTargetMember = member },
                                        label = { Text(if (isBangla) "+ গেস্ট" else "+ Guest", style = MaterialTheme.typography.labelSmall) },
                                        leadingIcon = { Icon(Icons.Outlined.PersonAddAlt, null, modifier = Modifier.size(14.dp)) }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            MealPeriod.entries.forEach { period ->
                                val status = recordMap["${member.uid}_${period.name}"]?.status ?: AttendanceStatus.NOT_RECORDED
                                val pLabel = if (isBangla) {
                                    when (period) {
                                        MealPeriod.BREAKFAST -> "সকাল"
                                        MealPeriod.LUNCH -> "দুপুর"
                                        MealPeriod.DINNER -> "রাত"
                                    }
                                } else period.displayName
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val gCount = guestCountMap["${member.uid}_${period.name}"] ?: 0
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("$pLabel (${period.weight})", style = MaterialTheme.typography.bodyMedium)
                                    if (gCount > 0) {
                                        Text(
                                            if (isBangla) "+$gCount গেস্ট (+${gCount * period.weight} মিল)" else "+$gCount guest (+${gCount * period.weight} meal)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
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
                    Text(if (isBangla) "নতুন মিল রিকোয়েস্ট পাঠান" else "New Cancellation Request")
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            if (visibleRequests.isEmpty()) {
                EmptyStateGlass(
                    Icons.Outlined.Inbox,
                    if (isBangla) "কোনো মিল রিকোয়েস্ট নেই" else "No meal requests",
                    if (isBangla) "মেম্বারদের মিল অনুরোধ এখানে দেখা যাবে।" else "Cancellation requests appear here."
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 116.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(visibleRequests, key = { it.id }) { req ->
                        val pLabel = if (isBangla) {
                            when (req.mealPeriod) {
                                MealPeriod.BREAKFAST -> "সকাল"
                                MealPeriod.LUNCH -> "দুপুর"
                                MealPeriod.DINNER -> "রাত"
                            }
                        } else req.mealPeriod.displayName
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
                            Text("${req.dateIso} • $pLabel", style = MaterialTheme.typography.bodyMedium)
                            Text(
                                "${if (isBangla) "কারণ" else "Reason"}: ${req.reason}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (isAdmin && req.status == CancellationRequestStatus.PENDING) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onReviewRequest(req, CancellationRequestStatus.APPROVED) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(if (isBangla) "অনুমোদন" else "Approve") }
                                    OutlinedButton(
                                        onClick = { onReviewRequest(req, CancellationRequestStatus.REJECTED) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(if (isBangla) "বাতিল" else "Reject") }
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
        val cutoffTimeText = formatCutoffTime(appSettings.cutoffMinutesFor(period))
        val isCutoffPassed = isMealCutoffPassed(selectedDateIso, period, appSettings)
        GlassModalDialog(onDismissRequest = { showCancelDialog = false }) {
            Text(
                if (isBangla) "মিল রিকোয়েস্ট ($selectedDateIso)" else "Meal Request ($selectedDateIso)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            if (isCutoffPassed) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    if (isBangla) "কাট-অফ সময় ($cutoffTimeText) পার হয়ে গেছে — এই বেলার রিকোয়েস্ট পাঠানো যাবে না।" else "Cutoff ($cutoffTimeText) has passed for this meal.",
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
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MealPeriod.entries.forEach { p ->
                    val label = if (isBangla) {
                        when (p) {
                            MealPeriod.BREAKFAST -> "সকাল"
                            MealPeriod.LUNCH -> "দুপুর"
                            MealPeriod.DINNER -> "রাত"
                        }
                    } else p.displayName
                    FilterChip(selected = period == p, onClick = { period = p }, label = { Text(label, maxLines = 1) })
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = reason,
                onValueChange = { reason = it },
                label = { Text(if (isBangla) "কারণ" else "Reason") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = if (isBangla) "বাতিল" else "Cancel", primary = false, onClick = { showCancelDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(
                    text = if (isBangla) "পাঠান" else "Submit",
                    primary = true,
                    onClick = {
                        if (isCutoffPassed) {
                            showCancelDialog = false
                            val pLabel = if (isBangla) when (period) {
                                MealPeriod.BREAKFAST -> "সকালের"
                                MealPeriod.LUNCH -> "দুপুরের"
                                MealPeriod.DINNER -> "রাতের"
                            } else period.displayName
                            cutoffBlockedMessage = if (isBangla) {
                                "$selectedDateIso তারিখের $pLabel মিল বন্ধের কাট-অফ সময় ($cutoffTimeText) পার হয়ে গেছে। তাই রিকোয়েস্ট অ্যাডমিনের কাছে পাঠানো যাবে না; তবে আপনি আগামীকালের মিলের জন্য রিকোয়েস্ট পাঠাতে পারবেন।"
                            } else {
                                "The cutoff time ($cutoffTimeText) for $pLabel on $selectedDateIso has passed. You can request for a future day instead."
                            }
                        } else {
                            onSubmitCancellationRequest(selectedDateIso, period, reason.trim())
                            showCancelDialog = false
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

    guestTargetMember?.let { target ->
        var selectedPeriod by remember { mutableStateOf(MealPeriod.LUNCH) }
        val currentPeriodGuests = dateAttendance.count {
            it.memberUid == target.uid && it.mealPeriod == selectedPeriod && it.id.contains("_GUEST_") && it.status == AttendanceStatus.PRESENT
        }
        var guestCount by remember(target.uid, selectedPeriod) { mutableIntStateOf(if (currentPeriodGuests > 0) currentPeriodGuests else 1) }
        GlassModalDialog(onDismissRequest = { guestTargetMember = null }) {
            Text(
                if (isBangla) "গেস্ট মিল — ${target.fullName}" else "Guest Meal — ${target.fullName}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                if (isBangla) "গেস্ট মিল হোস্টের মোট মিলের সাথে যোগ হবে ও সাধারণ মিল রেটে হিসাব হবে।"
                else "Guest meals add directly to host's total meals at normal meal rate.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MealPeriod.entries.forEach { p ->
                    val label = if (isBangla) {
                        when (p) {
                            MealPeriod.BREAKFAST -> "সকাল (০.৫)"
                            MealPeriod.LUNCH -> "দুপুর (১.০)"
                            MealPeriod.DINNER -> "রাত (০.৫)"
                        }
                    } else "${p.displayName} (${p.weight})"
                    FilterChip(
                        selected = selectedPeriod == p,
                        onClick = { selectedPeriod = p },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(if (isBangla) "গেস্ট সংখ্যা:" else "Guest count:", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalIconButton(onClick = { if (guestCount > 0) guestCount-- }) {
                        Icon(Icons.Outlined.Remove, contentDescription = "Decrease")
                    }
                    Text("$guestCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    FilledTonalIconButton(onClick = { if (guestCount < 10) guestCount++ }) {
                        Icon(Icons.Outlined.Add, contentDescription = "Increase")
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = if (isBangla) "বাতিল" else "Cancel", primary = false, onClick = { guestTargetMember = null }, modifier = Modifier.weight(1f))
                GlassPillButton(
                    text = if (isBangla) "সেভ করুন" else "Save",
                    primary = true,
                    onClick = {
                        onAddGuestMeal(target.uid, target.fullName, selectedPeriod, guestCount)
                        guestTargetMember = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
