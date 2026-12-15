package com.messmate.ai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import com.messmate.ai.BuildConfig
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import android.Manifest
import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.messmate.ai.data.remote.AiAttachmentDto
import com.messmate.ai.data.remote.AiSessionSummaryDto
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import com.messmate.ai.ui.viewmodel.BanglaAiUiState
import com.messmate.ai.ui.components.EmptyStateGlass
import com.messmate.ai.ui.components.GlassModalDialog
import com.messmate.ai.ui.components.GlassPillButton
import com.messmate.ai.ui.components.ErrorBannerGlass
import com.messmate.ai.ui.components.LiquidGlassCard
import com.messmate.ai.ui.components.MonthSelectorBar
import com.messmate.ai.ui.components.ProfileAvatar
import com.messmate.ai.ui.components.SettingsRowItem
import com.messmate.ai.ui.components.formatTaka
import com.messmate.ai.ui.theme.LocalGlassPalette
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
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 116.dp),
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

@OptIn(ExperimentalFoundationApi::class)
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
    var actionSheetMsg by remember { mutableStateOf<ChatMessage?>(null) }
    val clipboard = LocalClipboardManager.current
    val chatHaptic = LocalHapticFeedback.current
    val glass = LocalGlassPalette.current
    val activeThreadMemberUid = if (isAdmin) selectedMemberUid else currentUserUid

    if (isAdmin && activeThreadMemberUid == null) {
        val convMap = remember(conversations) { conversations.associateBy { it.memberUid } }
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("Messages", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                "Tap any member to open your private conversation",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            val memberList = members.filter { it.uid != currentUserUid }
            if (memberList.isEmpty()) {
                EmptyStateGlass(Icons.Outlined.Forum, "No member conversations", "Members will appear here once they join the mess.")
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 104.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(memberList, key = { it.uid }) { member ->
                        val conv = convMap[member.uid]
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSelectConversation(member.uid) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ProfileAvatar(name = member.fullName, photoUrl = member.photoUrl, size = 44.dp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        member.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        conv?.lastMessageText?.takeIf { it.isNotBlank() } ?: "Tap to start chatting",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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
        val targetMember = members.firstOrNull { it.uid == activeThreadMemberUid }
        val targetMemberName = targetMember?.fullName ?: currentUserName
        var draft by remember { mutableStateOf("") }
        val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
        val listState = rememberLazyListState()

        LaunchedEffect(messages.size) {
            if (messages.isNotEmpty()) {
                listState.animateScrollToItem(messages.lastIndex)
            }
        }

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp)) {
            // WhatsApp/Messenger style chat header
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isAdmin) {
                        IconButton(onClick = onClearSelection, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Outlined.ArrowBack, "Inbox")
                        }
                    }
                    ProfileAvatar(
                        name = if (isAdmin) targetMemberName else "Admin",
                        photoUrl = if (isAdmin) targetMember?.photoUrl else null,
                        size = 38.dp
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAdmin) targetMemberName else "Mess Admin",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Private chat • Long-press message for options",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderUid == currentUserUid
                    val bubbleShape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (isMine) 18.dp else 4.dp,
                        bottomEnd = if (isMine) 4.dp else 18.dp
                    )
                    val bubbleBg = if (isMine) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    } else {
                        glass.glassSurfaceElevated
                    }
                    val bubbleBorder = if (isMine) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)
                    } else {
                        glass.glassBorderTop
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = bubbleShape,
                            color = bubbleBg,
                            border = BorderStroke(1.dp, bubbleBorder),
                            modifier = Modifier
                                .widthIn(min = 84.dp, max = 285.dp)
                                .combinedClickable(
                                    onClick = {},
                                    onLongClick = {
                                        chatHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        actionSheetMsg = msg
                                    }
                                )
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    modifier = Modifier.align(Alignment.End),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = timeFmt.format(Date(msg.sentAt)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isMine) {
                                        Icon(
                                            imageVector = if (msg.isRead) Icons.Outlined.DoneAll else Icons.Outlined.Done,
                                            contentDescription = if (msg.isRead) "Read" else "Sent",
                                            tint = if (msg.isRead) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Sleek pill input bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = glass.glassSurfaceElevated,
                    border = BorderStroke(1.dp, glass.glassBorderTop),
                    modifier = Modifier.weight(1f)
                ) {
                    TextField(
                        value = draft,
                        onValueChange = { draft = it },
                        placeholder = { Text("Message...") },
                        maxLines = 4,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                FilledIconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendMessage(activeThreadMemberUid, targetMemberName, draft)
                            draft = ""
                        }
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Outlined.Send, "Send")
                }
            }
            val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            if (!imeVisible) {
                Spacer(modifier = Modifier.navigationBarsPadding().height(76.dp))
            }
        }
    }

    if (actionSheetMsg != null) {
        val targetMsg = actionSheetMsg!!
        val canModify = targetMsg.senderUid == currentUserUid || isAdmin
        GlassModalDialog(onDismissRequest = { actionSheetMsg = null }) {
            Text("Message Options", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            GlassPillButton(text = "Copy", primary = false, onClick = { clipboard.setText(AnnotatedString(targetMsg.text)); actionSheetMsg = null }, modifier = Modifier.fillMaxWidth())
            if (canModify) {
                Spacer(modifier = Modifier.height(8.dp))
                GlassPillButton(text = "Edit", primary = true, onClick = { editingMsg = targetMsg; actionSheetMsg = null }, modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                GlassPillButton(text = "Delete", primary = false, onClick = { onDeleteMessage(targetMsg.id); actionSheetMsg = null }, modifier = Modifier.fillMaxWidth())
            }
        }
    }

    if (editingMsg != null) {
        var editedText by remember(editingMsg) { mutableStateOf(editingMsg?.text.orEmpty()) }
        GlassModalDialog(onDismissRequest = { editingMsg = null }) {
            Text("Edit Message", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = editedText, onValueChange = { editedText = it }, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { editingMsg = null }, modifier = Modifier.weight(1f))
                GlassPillButton(text = "Save", primary = true, enabled = editedText.isNotBlank(), onClick = { editingMsg?.let { onEditMessage(it, editedText) }; editingMsg = null }, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun AiCommandParserScreen(
    isAdmin: Boolean,
    currentUserUid: String,
    uiState: BanglaAiUiState,
    onSendMessage: (String) -> Unit,
    onConfirmTool: () -> Unit,
    onCancelTool: () -> Unit,
    onNewChat: () -> Unit,
    onOpenSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onAttachFile: (String, String, ByteArray) -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onOpenAttachment: (AiAttachmentDto, (java.io.File, String) -> Unit) -> Unit,
    onTranscribeVoice: (ByteArray, String, (String) -> Unit) -> Unit = { _, _, _ -> },
    onDismissError: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var showHistoryModal by remember { mutableStateOf(false) }
    var sessionPendingDelete by remember { mutableStateOf<AiSessionSummaryDto?>(null) }
    val listState = rememberLazyListState()
    val glass = LocalGlassPalette.current
    val context = LocalContext.current

    var isRecordingVoice by remember { mutableStateOf(false) }
    var activeRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var activeAudioFile by remember { mutableStateOf<java.io.File?>(null) }

    val startVoiceCapture: () -> Unit = {
        runCatching {
            val outFile = java.io.File(context.cacheDir, "ai_voice_${System.currentTimeMillis()}.m4a")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setAudioSamplingRate(16000)
            rec.setAudioEncodingBitRate(64000)
            rec.setOutputFile(outFile.absolutePath)
            rec.prepare()
            rec.start()
            activeRecorder = rec
            activeAudioFile = outFile
            isRecordingVoice = true
        }.onFailure {
            Toast.makeText(context, "মাইক্রোফোন চালু করা যায়নি", Toast.LENGTH_SHORT).show()
        }
    }

    val stopVoiceCapture: () -> Unit = {
        val rec = activeRecorder
        val file = activeAudioFile
        activeRecorder = null
        isRecordingVoice = false
        runCatching { rec?.stop() }
        runCatching { rec?.release() }
        if (file != null && file.exists() && file.length() > 256L) {
            val bytes = file.readBytes()
            runCatching { file.delete() }
            onTranscribeVoice(bytes, "audio/mp4") { transcribed ->
                inputText = if (inputText.isBlank()) transcribed else "$inputText $transcribed"
            }
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startVoiceCapture()
        else Toast.makeText(context, "ভয়েস ইনপুটের জন্য মাইক্রোফোন অনুমতি দিন", Toast.LENGTH_SHORT).show()
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecorder?.stop() }
            runCatching { activeRecorder?.release() }
        }
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val cr = context.contentResolver
                val mime = cr.getType(uri) ?: "application/octet-stream"
                var name = "attachment"
                cr.query(uri, null, null, null, null)?.use { cursor ->
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0 && cursor.moveToFirst()) {
                        name = cursor.getString(idx) ?: name
                    }
                }
                val bytes = cr.openInputStream(uri)?.use { it.readBytes() }
                if (bytes != null && bytes.isNotEmpty()) {
                    onAttachFile(name, mime, bytes)
                }
            }
        }
    }

    LaunchedEffect(uiState.messages.size, uiState.pendingToolCall, uiState.isLoading) {
        val totalItems = uiState.messages.size + if (uiState.pendingToolCall != null) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Sleek chat header matching PrivateMessagesScreen
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "বাংলা এআই",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = glass.positive.copy(alpha = 0.16f)
                        ) {
                            Text(
                                "DUAL AI",
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = glass.positive
                            )
                        }
                    }
                    Text(
                        if (isAdmin) "বাজার, মিল, জমা ও হিসাব বাংলায় বলুন"
                        else "মিল রিকোয়েস্ট, হিসাব ও সেটিংস বাংলায় বলুন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = { showHistoryModal = true },
                    shape = RoundedCornerShape(50),
                    color = glass.glassSurfaceElevated,
                    border = BorderStroke(1.dp, glass.glassBorderTop)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.History, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("হিস্ট্রি", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    onClick = onNewChat,
                    shape = RoundedCornerShape(50),
                    color = glass.glassSurfaceElevated,
                    border = BorderStroke(1.dp, glass.glassBorderTop)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.Add, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("নতুন", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (uiState.errorMessage != null) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        uiState.errorMessage,
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                    TextButton(onClick = onDismissError) { Text("ঠিক আছে") }
                }
            }
        }

        val suggestions = remember(isAdmin) {
            if (isAdmin) {
                listOf(
                    "আজকে ১ কেজি আলু ৬০ টাকায় কিনছি আমার নামে",
                    "এই মাসে আমার কয়টা মিল হয়েছে?",
                    "আজ দুপুরের আমার মিল বন্ধ করো",
                    "ডার্ক থিম চালু করো"
                )
            } else {
                listOf(
                    "এই মাসে আমার কয়টা মিল হয়েছে?",
                    "কাল দুপুরের মিল বন্ধের রিকোয়েস্ট পাঠাও",
                    "আজকের বাজার মোট কত হয়েছে?",
                    "ডার্ক থিম চালু করো"
                )
            }
        }

        if (uiState.messages.isEmpty()) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                item {
                    Text(
                        "কথা শুরু করতে নিচের যেকোনো একটিতে ট্যাপ করুন:",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                    )
                }
                items(suggestions) { sample ->
                    Surface(
                        onClick = { if (!uiState.isLoading && uiState.pendingToolCall == null) onSendMessage(sample) },
                        shape = RoundedCornerShape(16.dp),
                        color = glass.glassSurfaceElevated,
                        border = BorderStroke(1.dp, glass.glassBorderTop),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                sample,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(uiState.messages, key = { it.id }) { msg ->
                    val bubbleShape = RoundedCornerShape(
                        topStart = 18.dp,
                        topEnd = 18.dp,
                        bottomStart = if (msg.isUser) 18.dp else 4.dp,
                        bottomEnd = if (msg.isUser) 4.dp else 18.dp
                    )
                    val bubbleBg = if (msg.isUser) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                    } else {
                        glass.glassSurfaceElevated
                    }
                    val bubbleBorder = if (msg.isUser) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
                    } else {
                        glass.glassBorderTop
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = bubbleShape,
                            color = bubbleBg,
                            border = BorderStroke(1.dp, bubbleBorder),
                            modifier = Modifier.widthIn(min = 72.dp, max = 300.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                                if (!msg.isUser) {
                                    Text(
                                        "বাংলা এআই",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                }
                                if (msg.attachments.isNotEmpty()) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    ) {
                                        msg.attachments.forEach { att ->
                                            Surface(
                                                onClick = {
                                                    onOpenAttachment(att) { file, mime ->
                                                        runCatching {
                                                            val contentUri = FileProvider.getUriForFile(
                                                                context,
                                                                "${context.packageName}.fileprovider",
                                                                file
                                                            )
                                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                                setDataAndType(contentUri, mime)
                                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                            }
                                                            context.startActivity(Intent.createChooser(intent, att.name))
                                                        }
                                                    }
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f),
                                                border = BorderStroke(1.dp, glass.glassBorderTop)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Icon(Icons.Outlined.Description, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                                                    Text(att.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                if (uiState.pendingToolCall != null) {
                    item(key = "pending_confirm") {
                        LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "কাজটি নিশ্চিত করুন",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                uiState.pendingToolCall.confirmText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = onCancelTool,
                                    modifier = Modifier.weight(1f),
                                    enabled = !uiState.isLoading
                                ) {
                                    Text("বাতিল")
                                }
                                Button(
                                    onClick = onConfirmTool,
                                    modifier = Modifier.weight(1f),
                                    enabled = !uiState.isLoading
                                ) {
                                    Text("হ্যাঁ, নিশ্চিত করুন")
                                }
                            }
                        }
                    }
                }
            }
        }

        if (uiState.isLoading || uiState.isUploadingFile || uiState.isTranscribing || isRecordingVoice) {
            val statusTxt = when {
                isRecordingVoice -> "ভয়েস শোনা হচ্ছে... থামাতে আবার ট্যাপ করুন"
                uiState.isTranscribing -> "Whisper ভয়েস AI বাংলায় লিখছে..."
                uiState.isUploadingFile -> "ফাইল ক্লাউডে আপলোড হচ্ছে..."
                else -> "ডুয়াল বাংলা এআই চিন্তা করছে..."
            }
            ThinkingOrb3D(label = statusTxt, isRecording = isRecordingVoice)
        }

        if (uiState.pendingAttachments.isNotEmpty()) {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(uiState.pendingAttachments, key = { it.id }) { att ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = glass.glassSurfaceElevated,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Outlined.AttachFile, null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.primary)
                            Text(att.name, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 140.dp))
                            Icon(
                                Icons.Outlined.Close,
                                contentDescription = "Remove",
                                modifier = Modifier.size(14.dp).clickable { onRemoveAttachment(att.id) }
                            )
                        }
                    }
                }
            }
        }

        // Sleek pill input bar matching PrivateMessagesScreen + Attach button
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = glass.glassSurfaceElevated,
                border = BorderStroke(1.dp, glass.glassBorderTop),
                modifier = Modifier.weight(1f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { filePicker.launch(arrayOf("*/*")) },
                        enabled = !uiState.isLoading && !uiState.isUploadingFile && uiState.pendingToolCall == null
                    ) {
                        Icon(Icons.Outlined.AttachFile, contentDescription = "Attach File", tint = MaterialTheme.colorScheme.primary)
                    }
                    TextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("বাংলায় লিখুন...") },
                        maxLines = 4,
                        enabled = !uiState.isLoading && uiState.pendingToolCall == null,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            FilledTonalIconButton(
                onClick = {
                    if (isRecordingVoice) {
                        stopVoiceCapture()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) startVoiceCapture()
                        else micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                },
                enabled = !uiState.isLoading && !uiState.isUploadingFile && !uiState.isTranscribing && uiState.pendingToolCall == null,
                modifier = Modifier.size(46.dp)
            ) {
                Icon(
                    if (isRecordingVoice) Icons.Outlined.Stop else Icons.Outlined.Mic,
                    contentDescription = "Voice Input",
                    tint = if (isRecordingVoice) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
            FilledIconButton(
                onClick = {
                    val toSend = inputText.trim()
                    if (toSend.isNotEmpty() || uiState.pendingAttachments.isNotEmpty()) {
                        inputText = ""
                        onSendMessage(toSend)
                    }
                },
                enabled = (inputText.isNotBlank() || uiState.pendingAttachments.isNotEmpty()) && !uiState.isLoading && !uiState.isUploadingFile && uiState.pendingToolCall == null,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Outlined.Send, contentDescription = "Send")
            }
        }
        val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        if (!imeVisible) {
            Spacer(modifier = Modifier.navigationBarsPadding().height(76.dp))
        }
    }

    if (showHistoryModal) {
        val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
        GlassModalDialog(onDismissRequest = { showHistoryModal = false }) {
            Text("ক্লাউড চ্যাট হিস্ট্রি", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "আপনার সব চ্যাট ও ফাইল ক্লাউডফ্লেয়ারে সুরক্ষিত আছে",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (uiState.isLoadingHistory) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text("হিস্ট্রি লোড হচ্ছে...", style = MaterialTheme.typography.bodySmall)
                }
                Spacer(modifier = Modifier.height(10.dp))
            } else if (uiState.sessions.isEmpty()) {
                Text("এখনো কোনো সেভ করা চ্যাট নেই।", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uiState.sessions, key = { it.id }) { sess ->
                        Surface(
                            onClick = {
                                showHistoryModal = false
                                onOpenSession(sess.id)
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = if (sess.id == uiState.sessionId) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else glass.glassSurfaceElevated,
                            border = BorderStroke(1.dp, glass.glassBorderTop),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(sess.title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${sess.messageCount} মেসেজ • ${if (sess.updatedAt > 0L) dateFmt.format(Date(sess.updatedAt)) else ""}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { sessionPendingDelete = sess },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
            GlassPillButton(text = "বন্ধ করুন", primary = false, onClick = { showHistoryModal = false }, modifier = Modifier.fillMaxWidth())
        }
    }

    if (sessionPendingDelete != null) {
        val targetSess = sessionPendingDelete!!
        GlassModalDialog(onDismissRequest = { sessionPendingDelete = null }) {
            Text("চ্যাট ডিলিট করবেন?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "\"${targetSess.title}\" চ্যাটটি এবং এর সাথে সংযুক্ত ফাইলগুলো ক্লাউড থেকে স্থায়ীভাবে মুছে যাবে।",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(
                    text = "বাতিল",
                    primary = false,
                    onClick = { sessionPendingDelete = null },
                    modifier = Modifier.weight(1f)
                )
                GlassPillButton(
                    text = "ডিলিট",
                    primary = true,
                    onClick = {
                        onDeleteSession(targetSess.id)
                        sessionPendingDelete = null
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}


@Composable
fun ThinkingOrb3D(
    label: String,
    isRecording: Boolean = false
) {
    val inf = rememberInfiniteTransition(label = "orb3d")
    val spinA by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "spinA"
    )
    val spinB by inf.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(3100, easing = LinearEasing), RepeatMode.Restart),
        label = "spinB"
    )
    val pulse by inf.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "pulse3d"
    )
    val primary = if (isRecording) Color(0xFFF43F5E) else MaterialTheme.colorScheme.primary
    val accent = if (isRecording) Color(0xFFFB7185) else Color(0xFF38BDF8)
    val density = LocalDensity.current.density

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        cameraDistance = 12f * density
                        rotationY = spinA
                        rotationX = 58f
                    }
                    .border(1.6.dp, primary.copy(alpha = 0.85f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .graphicsLayer {
                        cameraDistance = 12f * density
                        rotationX = spinB
                        rotationY = 58f
                    }
                    .border(1.4.dp, accent.copy(alpha = 0.72f), CircleShape)
            )
            Canvas(
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer {
                        scaleX = pulse
                        scaleY = pulse
                    }
            ) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = 0.95f), primary, primary.copy(alpha = 0.25f)),
                        center = Offset(size.width * 0.35f, size.height * 0.35f),
                        radius = size.minDimension * 0.65f
                    )
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = if (isRecording) primary else MaterialTheme.colorScheme.onSurfaceVariant
        )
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
    onReplayAppTour: () -> Unit,
    onCheckForUpdates: () -> Unit = {},
    onSwitchMess: (String) -> Unit,
    onRenameMess: (String) -> Unit,
    onLeaveMess: () -> Unit,
    onDeleteMess: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onRefreshThemeChange: (RefreshThemeMode) -> Unit = {},
    onNavbarThemeChange: (NavbarThemeMode) -> Unit = {},
    onLanguageChange: (AppLanguage) -> Unit,
    onReducedMotionChange: (Boolean) -> Unit,
    onNotificationsChange: (Boolean) -> Unit,
    onMealCutoffHourChange: (Int) -> Unit = {},
    onAdminPaymentNumberChange: (String) -> Unit = {},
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
    var showRefreshThemeDialog by remember { mutableStateOf(false) }
    var showNavbarThemeDialog by remember { mutableStateOf(false) }
    var showCutoffDialog by remember { mutableStateOf(false) }
    var showPaymentNumDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 116.dp),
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
                    icon = Icons.Outlined.Explore,
                    title = "App Tour & Guide",
                    subtitle = "Step-by-step walkthrough of MessMate AI",
                    onClick = onReplayAppTour
                )
                HorizontalDivider()

                SettingsRowItem(
                    icon = Icons.Outlined.Waves,
                    title = "Pull to Refresh Theme",
                    subtitle = if (settings.language == AppLanguage.BANGLA) settings.refreshTheme.titleBn else settings.refreshTheme.titleEn,
                    onClick = { showRefreshThemeDialog = true }
                )
                HorizontalDivider()
                SettingsRowItem(
                    icon = Icons.Outlined.AutoAwesome,
                    title = if (settings.language == AppLanguage.BANGLA) "ন্যাভবার অ্যানিমেশন স্টাইল" else "Navbar Animation Style",
                    subtitle = if (settings.language == AppLanguage.BANGLA) settings.navbarTheme.titleBn else settings.navbarTheme.titleEn,
                    onClick = { showNavbarThemeDialog = true }
                )
                if (isAdmin) {
                    HorizontalDivider()
                    SettingsRowItem(
                        icon = Icons.Outlined.Schedule,
                        title = if (settings.language == AppLanguage.BANGLA) "মিল রিকোয়েস্ট কাট-অফ সময়" else "Meal Request Cutoff Hour",
                        subtitle = "${settings.mealCutoffHour}:00",
                        onClick = { showCutoffDialog = true }
                    )
                    HorizontalDivider()
                    SettingsRowItem(
                        icon = Icons.Outlined.AccountBalanceWallet,
                        title = if (settings.language == AppLanguage.BANGLA) "এডমিন bKash / Nagad নম্বর" else "Admin bKash / Nagad Number",
                        subtitle = settings.adminPaymentNumber.ifBlank { if (settings.language == AppLanguage.BANGLA) "সেট করা নেই" else "Not set" },
                        onClick = { showPaymentNumDialog = true }
                    )
                }
                HorizontalDivider()

                SettingsRowItem(
                    icon = Icons.Outlined.SystemUpdate,
                    title = "অ্যাপ আপডেট (v${BuildConfig.VERSION_NAME})",
                    subtitle = "নতুন ভার্সন চেক করুন",
                    onClick = onCheckForUpdates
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
                val providers = userProfile?.linkedProviders.orEmpty()
                val isGoogleConnected = providers.any { it.contains("google", ignoreCase = true) }
                val isEmailConnected = providers.any { it.equals("email", ignoreCase = true) }
                SettingsRowItem(
                    icon = if (isGoogleConnected) Icons.Outlined.VerifiedUser else Icons.Outlined.AccountCircle,
                    title = s.linkGoogle,
                    subtitle = if (isGoogleConnected) "Connected ✓ (Locked)" else "Not connected • Tap to connect Google",
                    onClick = if (isGoogleConnected) ({}) else onLinkGoogle
                )
                HorizontalDivider()
                SettingsRowItem(
                    icon = if (isEmailConnected) Icons.Outlined.VerifiedUser else Icons.Outlined.Key,
                    title = if (isEmailConnected) "Email + Password Login" else "Set / Link Password Login",
                    subtitle = if (isEmailConnected) "Connected ✓ (${userProfile?.email.orEmpty()})" else "Not connected • Tap to set Email + Password",
                    onClick = if (isEmailConnected) ({}) else ({ showLinkEmailDialog = true })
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
        GlassModalDialog(onDismissRequest = { showLinkEmailDialog = false }) {
            Text("Set Password", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("Password (6+ chars)") }, visualTransformation = PasswordVisualTransformation(),
                singleLine = true, modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showLinkEmailDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(text = "Save", primary = true, enabled = password.length >= 6, onClick = { onSetLinkedPassword(password); showLinkEmailDialog = false }, modifier = Modifier.weight(1f))
            }
        }
    }

    if (transferTargetUid != null) {
        val targetName = members.firstOrNull { it.uid == transferTargetUid }?.fullName ?: "selected member"
        GlassModalDialog(onDismissRequest = { transferTargetUid = null }) {
            Text("Admin Handover", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Make $targetName the new Admin?", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { transferTargetUid = null }, modifier = Modifier.weight(1f))
                GlassPillButton(text = "Confirm", primary = true, onClick = { transferTargetUid?.let(onTransferAdmin); transferTargetUid = null }, modifier = Modifier.weight(1f))
            }
        }
    }

    if (showRenameMessDialog && mess != null) {
        var newMessName by remember(mess) { mutableStateOf(mess.name) }
        GlassModalDialog(onDismissRequest = { showRenameMessDialog = false }) {
            Text("Rename Mess", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(value = newMessName, onValueChange = { newMessName = it }, label = { Text("Mess Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showRenameMessDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(text = "Save", primary = true, enabled = newMessName.isNotBlank(), onClick = { onRenameMess(newMessName); showRenameMessDialog = false }, modifier = Modifier.weight(1f))
            }
        }
    }

    if (showNavbarThemeDialog) {
        val isBn = settings.language == AppLanguage.BANGLA
        GlassModalDialog(onDismissRequest = { showNavbarThemeDialog = false }) {
            Text(
                if (isBn) "ন্যাভবার অ্যানিমেশন স্টাইল" else "Navbar Animation Style",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            NavbarThemeMode.entries.forEach { mode ->
                val selected = settings.navbarTheme == mode
                Surface(
                    onClick = {
                        onNavbarThemeChange(mode)
                        showNavbarThemeDialog = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isBn) mode.titleBn else mode.titleEn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                mode.descBn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            GlassPillButton(
                text = if (isBn) "বন্ধ করুন" else "Close",
                onClick = { showNavbarThemeDialog = false },
                primary = false,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showRefreshThemeDialog) {
        val isBn = settings.language == AppLanguage.BANGLA
        GlassModalDialog(onDismissRequest = { showRefreshThemeDialog = false }) {
            Text(
                "Pull to Refresh Theme",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            RefreshThemeMode.entries.forEach { mode ->
                val selected = settings.refreshTheme == mode
                Surface(
                    onClick = {
                        onRefreshThemeChange(mode)
                        showRefreshThemeDialog = false
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                    border = BorderStroke(
                        1.dp,
                        if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f)
                    ),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isBn) mode.titleBn else mode.titleEn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                mode.descBn,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            GlassPillButton(
                text = if (isBn) "বন্ধ করুন" else "Close",
                onClick = { showRefreshThemeDialog = false },
                primary = false,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showDeleteMessConfirm && mess != null) {
        GlassModalDialog(onDismissRequest = { showDeleteMessConfirm = false }) {
            Text("Delete '${mess.name}'?", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Permanently deletes this workspace.", style = MaterialTheme.typography.bodyMedium)
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = "Cancel", primary = false, onClick = { showDeleteMessConfirm = false }, modifier = Modifier.weight(1f))
                GlassPillButton(text = "Delete", primary = true, onClick = { showDeleteMessConfirm = false; onDeleteMess() }, modifier = Modifier.weight(1f))
            }
        }
    }

    if (showCutoffDialog) {
        val isBn = settings.language == AppLanguage.BANGLA
        GlassModalDialog(onDismissRequest = { showCutoffDialog = false }) {
            Text(
                if (isBn) "মিল রিকোয়েস্ট কাট-অফ সময়" else "Meal Request Cutoff Hour",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            listOf(8, 9, 10, 11, 12, 16, 18).forEach { hr ->
                val selected = settings.mealCutoffHour == hr
                Surface(
                    onClick = {
                        onMealCutoffHourChange(hr)
                        showCutoffDialog = false
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else Color.Transparent,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
                ) {
                    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = selected, onClick = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("$hr:00")
                    }
                }
            }
        }
    }

    if (showPaymentNumDialog) {
        val isBn = settings.language == AppLanguage.BANGLA
        var num by remember(settings.adminPaymentNumber) { mutableStateOf(settings.adminPaymentNumber) }
        GlassModalDialog(onDismissRequest = { showPaymentNumDialog = false }) {
            Text(
                if (isBn) "এডমিন bKash / Nagad নম্বর" else "Admin bKash / Nagad Number",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = num,
                onValueChange = { num = it },
                label = { Text(if (isBn) "নম্বর (যেমন: 017XXXXXXXX)" else "Number (e.g. 017XXXXXXXX)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = if (isBn) "বাতিল" else "Cancel", primary = false, onClick = { showPaymentNumDialog = false }, modifier = Modifier.weight(1f))
                GlassPillButton(
                    text = if (isBn) "সেভ" else "Save",
                    primary = true,
                    onClick = { onAdminPaymentNumberChange(num); showPaymentNumDialog = false },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

}
