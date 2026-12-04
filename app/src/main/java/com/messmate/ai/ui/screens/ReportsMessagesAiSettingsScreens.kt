package com.messmate.ai.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.engine.MonthlyCalculationSummary
import com.messmate.ai.domain.engine.ParsedCommandResult
import com.messmate.ai.domain.model.*
import com.messmate.ai.ui.components.EmptyStateGlass
import com.messmate.ai.ui.components.ErrorBannerGlass
import com.messmate.ai.ui.components.LiquidGlassCard
import com.messmate.ai.ui.components.LocalGlassPalette
import com.messmate.ai.ui.components.MonthSelectorBar
import com.messmate.ai.ui.components.ProfileAvatar
import com.messmate.ai.ui.components.SettingsRowItem
import com.messmate.ai.ui.components.formatTaka
import com.messmate.ai.ui.theme.LocalStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ReportsScreen(
    monthKey: String,
    summary: MonthlyCalculationSummary,
    purchases: List<MarketPurchase>,
    payments: List<Payment>,
    attendance: List<AttendanceRecord>,
    otherExpenses: List<OtherExpense>,
    snapshots: List<MonthlySnapshot>,
    auditLogs: List<AuditLog>,
    exportStatus: String?,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onExportBills: () -> Unit,
    onExportMarket: () -> Unit,
    onExportPayments: () -> Unit,
    onExportAttendance: () -> Unit,
    onDismissExportStatus: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (exportStatus != null) {
            item(key = "export_status") {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(exportStatus, modifier = Modifier.weight(1f))
                        TextButton(onClick = onDismissExportStatus) { Text("OK") }
                    }
                }
            }
        }

        item(key = "month") {
            MonthSelectorBar(monthKey = monthKey, onPreviousMonth = onPreviousMonth, onNextMonth = onNextMonth)
        }

        item(key = "csv_exports") {
            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Text("CSV Exports ($monthKey)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onExportBills, modifier = Modifier.weight(1f)) { Text("Bills CSV") }
                    FilledTonalButton(onClick = onExportMarket, modifier = Modifier.weight(1f)) { Text("Market CSV") }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = onExportPayments, modifier = Modifier.weight(1f)) { Text("Payments CSV") }
                    FilledTonalButton(onClick = onExportAttendance, modifier = Modifier.weight(1f)) { Text("Meals CSV") }
                }
            }
        }

        item(key = "summary") {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Monthly Report Overview", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Market Purchases (${purchases.size}): ${formatTaka(summary.totalMarketExpense)}")
                Text("Total Weighted Meals: ${summary.totalWeightedMeals} (Rate: ${formatTaka(summary.mealRate)})")
                Text("Other Expenses (${otherExpenses.size}): ${formatTaka(summary.totalOtherExpenses)}")
                Text("Payments (${payments.size}): ${formatTaka(summary.totalPayments)}")
                Text("Attendance Records: ${attendance.size}")
            }
        }

        item(key = "snapshots_header") {
            Text("Historical Closed Months (${snapshots.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (snapshots.isEmpty()) {
            item { EmptyStateGlass(Icons.Outlined.History, "No snapshots yet", "Closed months appear here with frozen rates.") }
        } else {
            items(snapshots, key = { it.id }) { snap ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("${snap.monthKey} • ${if (snap.isClosed) "CLOSED" else "REOPENED"}", fontWeight = FontWeight.Bold)
                    Text("Meal Rate: ${formatTaka(snap.appliedMealRate)} • Market: ${formatTaka(snap.totalMarketExpense)}")
                }
            }
        }

        item(key = "audit_header") {
            Text("Recent Audit Trail (${auditLogs.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(auditLogs.take(20), key = { it.id }) { log ->
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("${log.actionType} • ${log.actorName}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                Text(log.summary, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
fun PrivateMessagesScreen(
    isAdmin: Boolean,
    currentUserUid: String,
    currentUserName: String,
    members: List<Member>,
    conversations: List<Conversation>,
    selectedMemberUid: String?,
    messages: List<ChatMessage>,
    onSelectConversation: (String) -> Unit,
    onClearSelection: () -> Unit,
    onSendMessage: (String, String, String) -> Unit,
    onEditMessage: (ChatMessage, String) -> Unit,
    onDeleteMessage: (String) -> Unit
) {
    var editingMsg by remember { mutableStateOf<ChatMessage?>(null) }
    val activeThreadMemberUid = if (isAdmin) selectedMemberUid else currentUserUid

    if (isAdmin && activeThreadMemberUid == null) {
        val convMap = remember(conversations) { conversations.associateBy { it.memberUid } }
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("Admin Private Inbox", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("Threads persist per member across Admin transfers.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(12.dp))

            val memberList = members.filter { it.uid != currentUserUid }
            if (memberList.isEmpty()) {
                EmptyStateGlass(Icons.Outlined.Forum, "No member conversations", "Members will appear here once they join the mess.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(memberList, key = { it.uid }) { member ->
                        val conv = convMap[member.uid]
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSelectConversation(member.uid) }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(member.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        conv?.lastMessageText?.takeIf { it.isNotBlank() } ?: "Tap to start a private conversation",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if ((conv?.unreadByAdminCount ?: 0) > 0) {
                                    Badge { Text("${conv?.unreadByAdminCount}") }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else if (activeThreadMemberUid != null) {
        val targetMemberName = members.firstOrNull { it.uid == activeThreadMemberUid }?.fullName ?: currentUserName
        var draft by remember { mutableStateOf("") }
        val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (isAdmin) {
                    IconButton(onClick = onClearSelection) { Icon(Icons.Outlined.ArrowBack, "Inbox") }
                }
                Column {
                    Text(
                        if (isAdmin) targetMemberName else "Private Chat with Current Admin",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text("Enduring thread • Read receipts enabled", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderUid == currentUserUid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        LiquidGlassCard(
                            elevated = isMine,
                            modifier = Modifier.widthIn(max = 280.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(msg.senderName, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                if (isMine || isAdmin) {
                                    Row {
                                        IconButton(onClick = { editingMsg = msg }, modifier = Modifier.size(22.dp)) {
                                            Icon(Icons.Outlined.Edit, "Edit", modifier = Modifier.size(14.dp))
                                        }
                                        IconButton(onClick = { onDeleteMessage(msg.id) }, modifier = Modifier.size(22.dp)) {
                                            Icon(Icons.Outlined.DeleteOutline, "Delete", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${timeFmt.format(Date(msg.sentAt))} • ${if (msg.isRead) "Read" else "Sent"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    label = { Text("Write a private message...") },
                    modifier = Modifier.weight(1f)
                )
                FilledIconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendMessage(activeThreadMemberUid, targetMemberName, draft)
                            draft = ""
                        }
                    }
                ) { Icon(Icons.Outlined.Send, "Send") }
            }
        }
    }

    if (editingMsg != null) {
        var editedText by remember(editingMsg) { mutableStateOf(editingMsg?.text.orEmpty()) }
        AlertDialog(
            onDismissRequest = { editingMsg = null },
            title = { Text("Edit Message") },
            text = {
                OutlinedTextField(value = editedText, onValueChange = { editedText = it }, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                Button(
                    onClick = {
                        editingMsg?.let { onEditMessage(it, editedText) }
                        editingMsg = null
                    },
                    enabled = editedText.isNotBlank()
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingMsg = null }) { Text("Cancel") } }
        )
    }
}

@Composable
fun AiCommandParserScreen(
    isAdmin: Boolean,
    commandInput: String,
    parsedResult: ParsedCommandResult?,
    feedback: String?,
    onInputChange: (String) -> Unit,
    onParse: () -> Unit,
    onConfirmExecute: () -> Unit,
    onDismissPreview: () -> Unit,
    onDismissFeedback: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!isAdmin) {
            ErrorBannerGlass("Offline AI Command Parser is restricted to the current Admin.")
            return@Column
        }
        if (feedback != null) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(feedback, modifier = Modifier.weight(1f))
                    TextButton(onClick = onDismissFeedback) { Text("OK") }
                }
            }
        }

        LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Offline Bangla AI Parser", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = LocalGlassPalette.current.warning.copy(alpha = 0.16f)
                ) {
                    Text(
                        "BETA",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = LocalGlassPalette.current.warning
                    )
                }
            }
            Text("Works 100% offline. Always asks for Admin confirmation before saving.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = commandInput,
                onValueChange = onInputChange,
                label = { Text("Enter Bangla or English command") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(onClick = { onInputChange("আজ ২ কেজি আলু ৮০ টাকা") }, label = { Text("২ কেজি আলু") })
                AssistChip(onClick = { onInputChange("৫০০ টাকার বাজার যোগ করো") }, label = { Text("৫০০৳ বাজার") })
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(onClick = onParse, enabled = commandInput.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Outlined.AutoAwesome, null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Analyze Command Offline")
            }
        }

        if (parsedResult != null) {
            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Text("Confirmation Preview", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                Text("Type: ${parsedResult.commandType.name}")
                Text("Date: ${parsedResult.dateIso}")
                parsedResult.itemName?.let { Text("Item / Expense: $it") }
                if (parsedResult.quantity != null) Text("Quantity: ${parsedResult.quantity} ${parsedResult.unit ?: ""}")
                parsedResult.totalPrice?.let { Text("Amount: ${formatTaka(it)}", fontWeight = FontWeight.Bold) }
                parsedResult.matchedMemberName?.let { Text("Member: $it") }
                if (parsedResult.confidenceNotes.isNotBlank()) {
                    Text(parsedResult.confidenceNotes, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                if (parsedResult.validationErrors.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    parsedResult.validationErrors.forEach { err ->
                        Text("• $err", color = MaterialTheme.colorScheme.error)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismissPreview, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = onConfirmExecute,
                        enabled = parsedResult.isValid,
                        modifier = Modifier.weight(1f)
                    ) { Text("Confirm & Save") }
                }
            }
        }
    }
}

@Composable
fun SettingsAndAdminScreen(
    mess: Mess?,
    allMesses: List<Mess>,
    userProfile: UserProfile?,
    members: List<Member>,
    isAdmin: Boolean,
    settings: AppSettings,
    onOpenProfile: () -> Unit,
    onSwitchMess: (String) -> Unit,
    onRenameMess: (String) -> Unit,
    onLeaveMess: () -> Unit,
    onDeleteMess: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onLinkGoogle: () -> Unit,
    onSetLinkedPassword: (String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onTransferAdmin: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalStrings.current
    var showLinkEmailDialog by remember { mutableStateOf(false) }
    var transferTargetUid by remember { mutableStateOf<String?>(null) }
    var showRenameMessDialog by remember { mutableStateOf(false) }
    var showDeleteMessConfirm by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Profile Header Card
        item(key = "profile_header") {
            LiquidGlassCard(
                elevated = true,
                modifier = Modifier.fillMaxWidth(),
                onClick = onOpenProfile
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    ProfileAvatar(
                        name = userProfile?.fullName.orEmpty().ifBlank { "M" },
                        photoUrl = userProfile?.photoUrl,
                        size = 56.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            userProfile?.fullName.orEmpty().ifBlank { s.profileTitle },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            userProfile?.email.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            if (isAdmin) "${s.adminWorkspace} • ${mess?.name.orEmpty()}" else "${s.memberWorkspace} • ${mess?.name.orEmpty()}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Icon(Icons.Outlined.ChevronRight, contentDescription = s.editProfile, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Preferences Section
        item(key = "preferences_section") {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.preferencesSection, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))

                SettingsRowItem(
                    icon = Icons.Outlined.Translate,
                    title = s.languageLabel,
                    subtitle = settings.language.label,
                    trailing = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = settings.language == lang,
                                    onClick = { onLanguageChange(lang) },
                                    label = { Text(lang.label) }
                                )
                            }
                        }
                    }
                )
                HorizontalDivider()

                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Icon(Icons.Outlined.Palette, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.appearanceLabel, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            val label = when (mode) {
                                ThemeMode.SYSTEM -> s.themeSystem
                                ThemeMode.LIGHT -> s.themeLight
                                ThemeMode.DARK -> s.themeDark
                            }
                            FilterChip(
                                selected = settings.themeMode == mode,
                                onClick = { onThemeChange(mode) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
                HorizontalDivider()

                SettingsRowItem(
                    icon = Icons.Outlined.Animation,
                    title = s.reducedMotion,
                    trailing = {
                        Switch(checked = settings.reducedMotion, onCheckedChange = onReducedMotionChange)
                    }
                )
                HorizontalDivider()

                SettingsRowItem(
                    icon = Icons.Outlined.Notifications,
                    title = s.notifications,
                    trailing = {
                        Switch(checked = settings.notificationsEnabled, onCheckedChange = onNotificationsChange)
                    }
                )
            }
        }

        // Account & Security Section
        item(key = "account_section") {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.accountSecurity, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(6.dp))
                SettingsRowItem(
                    icon = Icons.Outlined.Person,
                    title = s.editProfile,
                    subtitle = userProfile?.phoneNumber,
                    onClick = onOpenProfile
                )
                HorizontalDivider()
                SettingsRowItem(
                    icon = Icons.Outlined.AccountCircle,
                    title = s.linkGoogle,
                    subtitle = if (userProfile?.linkedProviders?.contains("google.com") == true) "Connected" else "Tap to connect Google",
                    onClick = onLinkGoogle
                )
                HorizontalDivider()
                SettingsRowItem(
                    icon = Icons.Outlined.Key,
                    title = "Set / Link Password Login",
                    subtitle = "Sign in with Email + Password using your same User ID",
                    onClick = { showLinkEmailDialog = true }
                )
            }
        }

        // Admin Management Section
        if (isAdmin && mess != null) {
            item(key = "admin_section") {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(s.adminHandover, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    val eligible = members.filter { it.status == MembershipStatus.ACTIVE && it.uid != mess.currentAdminUid }
                    if (eligible.isEmpty()) {
                        Text("No other active members available.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        eligible.forEachIndexed { idxItem, m ->
                            if (idxItem > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    ProfileAvatar(name = m.fullName, photoUrl = m.photoUrl, size = 40.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = m.fullName,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = m.phoneNumber.ifBlank { m.email },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                                ) {
                                    FilledTonalButton(
                                        onClick = { transferTargetUid = m.uid },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                    ) {
                                        Icon(Icons.Outlined.AdminPanelSettings, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(s.makeAdmin, maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { onRemoveMember(m.uid) },
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Icon(Icons.Outlined.PersonRemove, null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Remove", maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Workspace Management (Switch / Rename / Leave / Delete)
        if (mess != null) {
            item(key = "workspace_section") {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Mess Workspace", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    if (isAdmin) {
                        SettingsRowItem(
                            icon = Icons.Outlined.Edit,
                            title = "Rename Mess",
                            subtitle = mess.name,
                            onClick = { showRenameMessDialog = true }
                        )
                        HorizontalDivider()
                    }
                    if (allMesses.size > 1) {
                        allMesses.filter { it.id != mess.id }.forEach { other ->
                            SettingsRowItem(
                                icon = Icons.Outlined.SwapHoriz,
                                title = "Switch to ${other.name}",
                                subtitle = "Code: ${other.inviteCode}",
                                onClick = { onSwitchMess(other.id) }
                            )
                            HorizontalDivider()
                        }
                    }
                    if (isAdmin) {
                        SettingsRowItem(
                            icon = Icons.Outlined.DeleteForever,
                            title = "Delete Mess Workspace",
                            subtitle = "Deletes this mess and returns to setup",
                            onClick = { showDeleteMessConfirm = true }
                        )
                    } else {
                        SettingsRowItem(
                            icon = Icons.Outlined.ExitToApp,
                            title = "Leave Mess",
                            subtitle = mess.name,
                            onClick = onLeaveMess
                        )
                    }
                }
            }
        }

        // Sign Out
        item(key = "sign_out") {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                SettingsRowItem(
                    icon = Icons.Outlined.Logout,
                    title = s.signOut,
                    subtitle = userProfile?.email,
                    onClick = onSignOut
                )
            }
        }
    }

    if (showLinkEmailDialog) {
        var password by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showLinkEmailDialog = false },
            title = { Text("Set / Link Password") },
            text = {
                OutlinedTextField(
                    value = password, onValueChange = { password = it },
                    label = { Text("New Password (6+ chars)") }, visualTransformation = PasswordVisualTransformation()
                )
            },
            confirmButton = {
                Button(
                    onClick = { onSetLinkedPassword(password); showLinkEmailDialog = false },
                    enabled = password.length >= 6
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showLinkEmailDialog = false }) { Text("Cancel") } }
        )
    }

    if (transferTargetUid != null) {
        val targetName = members.firstOrNull { it.uid == transferTargetUid }?.fullName ?: "selected member"
        AlertDialog(
            onDismissRequest = { transferTargetUid = null },
            title = { Text("Confirm Admin Transfer") },
            text = { Text("Transfer Admin responsibility to $targetName? Your role will become Member immediately.") },
            confirmButton = {
                Button(onClick = {
                    transferTargetUid?.let(onTransferAdmin)
                    transferTargetUid = null
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { transferTargetUid = null }) { Text("Cancel") } }
        )
    }

    if (showRenameMessDialog && mess != null) {
        var newMessName by remember(mess) { mutableStateOf(mess.name) }
        AlertDialog(
            onDismissRequest = { showRenameMessDialog = false },
            title = { Text("Rename Mess") },
            text = { OutlinedTextField(value = newMessName, onValueChange = { newMessName = it }, label = { Text("Mess Name") }) },
            confirmButton = {
                Button(onClick = { onRenameMess(newMessName); showRenameMessDialog = false }, enabled = newMessName.isNotBlank()) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRenameMessDialog = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteMessConfirm && mess != null) {
        AlertDialog(
            onDismissRequest = { showDeleteMessConfirm = false },
            title = { Text("Delete '${mess.name}'?") },
            text = { Text("This deletes the mess workspace and returns you to workspace setup.") },
            confirmButton = {
                Button(
                    onClick = { showDeleteMessConfirm = false; onDeleteMess() },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteMessConfirm = false }) { Text("Cancel") } }
        )
    }
}
