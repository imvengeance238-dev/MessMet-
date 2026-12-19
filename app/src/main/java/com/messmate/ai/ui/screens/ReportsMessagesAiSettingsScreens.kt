package com.messmate.ai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import com.messmate.ai.ui.components.LiquidGlassPopupMenu
import com.messmate.ai.ui.components.LiquidGlassMenuRow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.messmate.ai.BuildConfig
import com.messmate.ai.data.stt.OfflineBanglaSttManager
import com.messmate.ai.data.stt.OfflineSttModelState
import com.messmate.ai.data.update.AppUpdateInfo
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream
import java.util.concurrent.atomic.AtomicBoolean
import androidx.core.content.ContextCompat
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.blur
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.core.content.FileProvider
import com.messmate.ai.data.local.entity.AiChatSessionEntity
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

import androidx.compose.ui.platform.LocalContext
import com.messmate.ai.data.remote.AiAttachmentDto
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material.icons.automirrored.rounded.Send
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
import com.messmate.ai.ui.viewmodel.BanglaAiUiState
import com.messmate.ai.ui.viewmodel.AiChatBubble
import com.messmate.ai.ui.components.AiRichContentRenderer
import com.messmate.ai.ui.components.EmptyStateGlass
import com.messmate.ai.ui.components.formatAiInlineBold
import com.messmate.ai.ui.components.GlassModalDialog
import com.messmate.ai.ui.components.GlassPillButton
import com.messmate.ai.ui.components.ErrorBannerGlass
import com.messmate.ai.ui.components.LiquidGlassCard
import com.messmate.ai.ui.components.elasticLiquidTouch
import com.messmate.ai.ui.components.MonthSelectorBar
import com.messmate.ai.ui.components.ProfileAvatar
import com.messmate.ai.ui.components.SettingsRowItem
import com.messmate.ai.ui.components.GlassLookStore
import com.messmate.ai.ui.components.GlassLookPreset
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
        contentPadding = PaddingValues(start = 16.dp, top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp, end = 16.dp, bottom = 116.dp),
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
        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(start = 16.dp, top = 64.dp, end = 16.dp, bottom = 16.dp)) {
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
                        val unreadCount = conv?.unreadByAdminCount ?: 0
                        val timeStr = remember(conv?.lastMessageAt) {
                            conv?.lastMessageAt?.takeIf { it > 0L }?.let {
                                SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(it))
                            }.orEmpty()
                        }
                        LiquidGlassCard(
                            elevated = unreadCount > 0,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSelectConversation(member.uid) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box {
                                    ProfileAvatar(name = member.fullName, photoUrl = member.photoUrl, size = 48.dp)
                                    if (unreadCount > 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF10B981))
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            member.fullName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (timeStr.isNotBlank()) {
                                            Text(
                                                timeStr,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (unreadCount > 0) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (unreadCount > 0) "You got a message from ${member.fullName}" else "Tap to open chat",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (unreadCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (unreadCount > 0) Color(0xFF10B981) else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (unreadCount > 0) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                shape = CircleShape,
                                                color = Color(0xFF10B981)
                                            ) {
                                                Text(
                                                    text = if (unreadCount > 99) "99+" else "$unreadCount",
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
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
    } else if (activeThreadMemberUid != null) {
        val targetMember = members.firstOrNull { it.uid == activeThreadMemberUid }
        val targetMemberName = targetMember?.fullName ?: currentUserName
        var draft by remember { mutableStateOf("") }
        val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
        val listState = rememberLazyListState()
        val visibleMessages = remember(messages) {
            messages.filterNot { it.text.startsWith("আজ আপনার বাজারের পালা") }
        }

        LaunchedEffect(visibleMessages.size) {
            if (visibleMessages.isNotEmpty()) {
                listState.animateScrollToItem(visibleMessages.lastIndex)
            }
        }

        Column(modifier = Modifier.fillMaxSize().statusBarsPadding().padding(start = 14.dp, top = 64.dp, end = 14.dp, bottom = 10.dp)) {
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
                items(visibleMessages, key = { it.id }) { msg ->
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
fun BanglaAiLogo(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        // Subtle outer glow
        drawCircle(
            color = Color(0x4460A5FA),
            radius = w * 0.48f,
            center = Offset(w * 0.48f, h * 0.48f)
        )

        // White speech-bubble silhouette (circular body + rounded bottom-right tail)
        val cx = w * 0.48f
        val cy = h * 0.48f
        val r = w * 0.42f
        drawCircle(
            color = Color.White,
            radius = r,
            center = Offset(cx, cy)
        )
        val tail = Path().apply {
            moveTo(cx + r * 0.45f, cy + r * 0.78f)
            quadraticTo(cx + r * 1.02f, cy + r * 1.04f, cx + r * 1.05f, cy + r * 0.88f)
            quadraticTo(cx + r * 0.96f, cy + r * 0.42f, cx + r * 0.78f, cy + r * 0.45f)
            close()
        }
        drawPath(tail, color = Color.White)

        val ink = Color(0xFF0A122A)

        fun drawFourPointStar(sx: Float, sy: Float, arm: Float) {
            val inner = arm * 0.36f
            val star = Path().apply {
                moveTo(sx, sy - arm)
                quadraticTo(sx + inner, sy - inner, sx + arm, sy)
                quadraticTo(sx + inner, sy + inner, sx, sy + arm)
                quadraticTo(sx - inner, sy + inner, sx - arm, sy)
                quadraticTo(sx - inner, sy - inner, sx, sy - arm)
                close()
            }
            drawPath(star, color = ink)
        }

        // Top row: 4-point sparkle on left + rounded pill bar on right
        drawFourPointStar(w * 0.31f, h * 0.37f, w * 0.085f)
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.43f, h * 0.305f),
            size = androidx.compose.ui.geometry.Size(w * 0.31f, h * 0.13f),
            cornerRadius = CornerRadius(h * 0.065f, h * 0.065f)
        )

        // Bottom row: rounded pill bar on left + 4-point sparkle on right
        drawRoundRect(
            color = ink,
            topLeft = Offset(w * 0.23f, h * 0.515f),
            size = androidx.compose.ui.geometry.Size(w * 0.31f, h * 0.13f),
            cornerRadius = CornerRadius(h * 0.065f, h * 0.065f)
        )
        drawFourPointStar(w * 0.65f, h * 0.58f, w * 0.085f)
    }
}

private data class FileBadgeStyle(
    val label: String,
    val accent: Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

private fun specialistFileStyle(name: String, mime: String): FileBadgeStyle {
    val ext = name.substringAfterLast('.', "").lowercase()
    return when {
        ext == "pdf" || mime.contains("pdf", ignoreCase = true) ->
            FileBadgeStyle("PDF", Color(0xFFEF4444), Icons.Outlined.PictureAsPdf)
        ext == "csv" || mime.contains("csv", ignoreCase = true) ->
            FileBadgeStyle("CSV", Color(0xFF10B981), Icons.Outlined.TableChart)
        ext == "html" || ext == "htm" ->
            FileBadgeStyle("HTML", Color(0xFFF97316), Icons.Outlined.Language)
        ext == "md" || ext == "markdown" ->
            FileBadgeStyle("MD", Color(0xFF8B5CF6), Icons.Outlined.Code)
        ext == "txt" || mime.startsWith("text/plain", ignoreCase = true) ->
            FileBadgeStyle("TXT", Color(0xFF0EA5E9), Icons.Outlined.Article)
        ext == "doc" || ext == "docx" ->
            FileBadgeStyle("DOC", Color(0xFF3B82F6), Icons.Outlined.Description)
        ext == "xls" || ext == "xlsx" ->
            FileBadgeStyle("XLS", Color(0xFF22C55E), Icons.Outlined.GridOn)
        else ->
            FileBadgeStyle(ext.uppercase().ifBlank { "FILE" }.take(4), Color(0xFFF59E0B), Icons.Outlined.InsertDriveFile)
    }
}

@Composable
private fun AiAttachmentCard(
    attachment: AiAttachmentDto,
    showRemove: Boolean = true,
    onPreview: () -> Unit = {},
    onRemove: () -> Unit = {}
) {
    val glass = LocalGlassPalette.current
    var visible by remember(attachment) { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val alphaAnim by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(180),
        label = "attFade"
    )

    val triggerRemove = {
        if (visible) {
            visible = false
            scope.launch {
                delay(180)
                onRemove()
            }
        }
    }

    val cardCtx = LocalContext.current
    val decodedBitmap = remember(attachment.imageBase64, attachment.localUri, attachment.mimeType) {
        val fromB64 = attachment.imageBase64?.let { b64 ->
            runCatching {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
        if (fromB64 != null) fromB64
        else if (attachment.localUri != null && attachment.mimeType.startsWith("image/", ignoreCase = true)) {
            runCatching {
                cardCtx.contentResolver.openInputStream(Uri.parse(attachment.localUri))?.use {
                    BitmapFactory.decodeStream(it)?.asImageBitmap()
                }
            }.getOrNull()
        } else null
    }

    Box(
        modifier = Modifier
            .alpha(alphaAnim)
            .size(width = if (decodedBitmap != null) 86.dp else 112.dp, height = 86.dp)
    ) {
        if (decodedBitmap != null) {
            Surface(
                onClick = onPreview,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, glass.glassBorderTop),
                modifier = Modifier.fillMaxSize()
            ) {
                Image(
                    bitmap = decodedBitmap,
                    contentDescription = attachment.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        } else {
            val badge = remember(attachment.name, attachment.mimeType) {
                specialistFileStyle(attachment.name, attachment.mimeType)
            }
            Surface(
                onClick = onPreview,
                shape = RoundedCornerShape(16.dp),
                color = glass.glassSurfaceElevated,
                border = BorderStroke(1.dp, badge.accent.copy(alpha = 0.42f)),
                modifier = Modifier.fillMaxSize()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 8.dp, end = 22.dp, top = 7.dp, bottom = 7.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = attachment.name,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badge.accent.copy(alpha = 0.18f),
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    badge.icon,
                                    contentDescription = badge.label,
                                    tint = badge.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = badge.accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = badge.label,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = badge.accent
                            )
                        }
                    }
                }
            }
        }

        if (attachment.uploadProgress < 0.99f) {
            val pct = (attachment.uploadProgress * 100).toInt().coerceIn(1, 99)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x88040C10)),
                contentAlignment = Alignment.BottomCenter
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        "$pct%",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    LinearProgressIndicator(
                        progress = { attachment.uploadProgress },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(4.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                }
            }
        }

        if (showRemove) {
            // Corner delete (X) button
            Surface(
                onClick = triggerRemove,
                shape = CircleShape,
                color = Color(0xCC0F172A),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(20.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Close,
                        contentDescription = "Remove",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

private fun readAttachmentFromUri(context: android.content.Context, uri: Uri): AiAttachmentDto? {
    return runCatching {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "application/octet-stream"
        var name = "file"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) name = c.getString(idx) ?: name
            }
        }
        if (mime.startsWith("image/")) {
            val bmp = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return null
            val maxDim = 1024
            val scale = minOf(maxDim.toFloat() / bmp.width, maxDim.toFloat() / bmp.height, 1f)
            val scaled = if (scale < 1f) {
                Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
            } else bmp
            val baos = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, 78, baos)
            val jpegBytes = baos.toByteArray()
            AiAttachmentDto(
                name = name,
                mimeType = "image/jpeg",
                imageBase64 = Base64.encodeToString(jpegBytes, Base64.NO_WRAP),
                localUri = uri.toString(),
                rawBytes = jpegBytes
            )
        } else {
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            val lower = name.lowercase()
            val isTextOrCode = mime.startsWith("text/") ||
                lower.endsWith(".csv") || lower.endsWith(".txt") || lower.endsWith(".md") ||
                lower.endsWith(".json") || lower.endsWith(".html") || lower.endsWith(".htm") ||
                lower.endsWith(".xml") || lower.endsWith(".js") || lower.endsWith(".css") ||
                lower.endsWith(".kt") || lower.endsWith(".py")
            val textContent = if (isTextOrCode) {
                bytes.toString(Charsets.UTF_8).take(24000)
            } else {
                "Attached binary file: $name ($mime, ${bytes.size} bytes)"
            }
            AiAttachmentDto(name = name, mimeType = mime, textContent = textContent, localUri = uri.toString(), rawBytes = bytes)
        }
    }.getOrNull()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThreeDot3DThinkingIndicator(modifier: Modifier = Modifier) {
    val inf = rememberInfiniteTransition(label = "dots3dMulti")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1550, easing = LinearEasing), RepeatMode.Restart),
        label = "dotsPhase"
    )
    val stretchPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "stretchPhase"
    )

    // Periodically switch 3D orientation / motion style so it never feels repetitive
    var animMode by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(3200L)
            animMode = (animMode + 1) % 4
        }
    }

    // Typewriter-animated cycling thought status labels
    val thoughts = remember {
        listOf(
            "চিন্তা করছে",
            "প্রশ্নটা বুঝে নিচ্ছে",
            "তথ্য যাচাই করছে",
            "উত্তর সাজাচ্ছে",
            "প্রায় প্রস্তুত"
        )
    }
    var thoughtIdx by remember { mutableIntStateOf(0) }
    var typedLen by remember { mutableIntStateOf(0) }
    LaunchedEffect(thoughtIdx) {
        val target = thoughts[thoughtIdx]
        typedLen = 0
        for (len in 1..target.length) {
            typedLen = len
            kotlinx.coroutines.delay(48L)
        }
        kotlinx.coroutines.delay(1650L)
        for (len in target.length downTo 1) {
            typedLen = len - 1
            kotlinx.coroutines.delay(22L)
        }
        thoughtIdx = (thoughtIdx + 1) % thoughts.size
    }
    val displayedThought = thoughts[thoughtIdx].take(typedLen)

    val primary = MaterialTheme.colorScheme.primary
    val accentA = Color(0xFF38BDF8)
    val accentB = Color(0xFFA78BFA)
    val dotColors = listOf(primary, accentA, accentB)

    Row(
        modifier = modifier.padding(horizontal = 2.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(62.dp)
                    .height(30.dp),
                contentAlignment = Alignment.Center
            ) {
                for (i in 0..2) {
                    val baseAngle = phase + (i * (2.0 * Math.PI / 3.0)).toFloat()
                    val t = baseAngle.toDouble()
                    val orbitX: Float
                    val bounceY: Float
                    val depthZ: Float
                    val widthFactor: Float
                    val heightFactor: Float
                    val rotZ: Float

                    when (animMode) {
                        0 -> {
                            // Mode 0: 3D diagonal tilted orbit
                            orbitX = kotlin.math.cos(t).toFloat() * 18f
                            depthZ = kotlin.math.sin(t).toFloat()
                            bounceY = kotlin.math.sin(t).toFloat() * 6f + kotlin.math.cos(t * 2.0).toFloat() * 2.5f
                            widthFactor = 1f
                            heightFactor = 1f
                            rotZ = depthZ * 25f
                        }
                        1 -> {
                            // Mode 1: Voice-wave harmonic jump
                            orbitX = (i - 1) * 16f
                            val wave = kotlin.math.sin(phase.toDouble() * 1.4 - i * 0.85).toFloat()
                            bounceY = -kotlin.math.abs(wave) * 10f + 3f
                            depthZ = wave
                            widthFactor = 0.92f + kotlin.math.abs(wave) * 0.14f
                            heightFactor = 1.0f + kotlin.math.abs(wave) * 0.72f
                            rotZ = 0f
                        }
                        2 -> {
                            // Mode 2: Elastic stretch-and-collapse pills
                            val s = kotlin.math.sin(stretchPhase.toDouble() - i * 0.75).toFloat()
                            val stretch = (s + 1f) * 0.5f
                            orbitX = (i - 1) * (13f + stretch * 5f)
                            bounceY = 0f
                            depthZ = s * 0.6f
                            widthFactor = 0.82f + stretch * 0.95f
                            heightFactor = 1.0f - stretch * 0.28f
                            rotZ = 0f
                        }
                        else -> {
                            // Mode 3: 3D Lissajous figure-8 helix
                            orbitX = kotlin.math.sin(t).toFloat() * 19f
                            bounceY = kotlin.math.sin(t * 2.0).toFloat() * 8f
                            depthZ = kotlin.math.cos(t).toFloat()
                            widthFactor = 1f
                            heightFactor = 1f
                            rotZ = orbitX * 1.6f
                        }
                    }

                    val targetScale = 0.80f + (depthZ + 1f) * 0.20f
                    val targetAlpha = (0.55f + (depthZ + 1f) * 0.23f).coerceIn(0.38f, 1f)

                    val animX by animateFloatAsState(orbitX, spring(dampingRatio = 0.72f, stiffness = 340f), label = "mx$i")
                    val animY by animateFloatAsState(bounceY, spring(dampingRatio = 0.72f, stiffness = 340f), label = "my$i")
                    val animW by animateFloatAsState(widthFactor, spring(dampingRatio = 0.65f, stiffness = 320f), label = "mw$i")
                    val animH by animateFloatAsState(heightFactor, spring(dampingRatio = 0.65f, stiffness = 320f), label = "mh$i")

                    Box(
                        modifier = Modifier
                            .graphicsLayer {
                                translationX = animX * density
                                translationY = animY * density
                                scaleX = targetScale * animW
                                scaleY = targetScale * animH
                                rotationX = depthZ * 34f
                                rotationY = animX * 1.8f
                                rotationZ = rotZ
                                cameraDistance = 12f * density
                                this.alpha = targetAlpha
                            }
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color.White.copy(alpha = 0.92f), dotColors[i])
                                )
                            )
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = displayedThought,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                // Mini elastic stretch-and-collapse dots right beside the thought text
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    for (d in 0..2) {
                        val pulse = (kotlin.math.sin(stretchPhase.toDouble() - d * 0.9) + 1.0).toFloat() * 0.5f
                        Box(
                            modifier = Modifier
                                .height(4.dp)
                                .width((4f + pulse * 8f).dp)
                                .clip(CircleShape)
                                .background(dotColors[d].copy(alpha = 0.45f + pulse * 0.55f))
                        )
                    }
                }
            }
        }
}

@Composable
private fun LiquidGlassVoiceIndicator(
    isRecording: Boolean,
    isTranscribing: Boolean,
    audioLevel: Float,
    elapsedSeconds: Int,
    onStop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val glass = LocalGlassPalette.current
    val inf = rememberInfiniteTransition(label = "voicePill")
    val wavePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * Math.PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(950, easing = LinearEasing), RepeatMode.Restart),
        label = "wavePhase"
    )
    val dotPulse by inf.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "dotPulse"
    )
    val smoothLevel by animateFloatAsState(
        targetValue = audioLevel.coerceIn(0.08f, 1f),
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 420f),
        label = "smoothMicLevel"
    )

    val mins = elapsedSeconds / 60
    val secs = elapsedSeconds % 60
    val timerText = String.format(Locale.US, "%d:%02d", mins, secs)
    val primary = MaterialTheme.colorScheme.primary
    val accentCyan = Color(0xFF38BDF8)
    val accentRed = Color(0xFFEF4444)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = glass.glassSurfaceElevated.copy(alpha = 0.58f),
        border = BorderStroke(
            1.dp,
            Brush.linearGradient(
                if (isRecording) listOf(accentRed.copy(alpha = 0.58f), accentCyan.copy(alpha = 0.42f), glass.glassBorderTop)
                else listOf(primary.copy(alpha = 0.52f), accentCyan.copy(alpha = 0.35f), glass.glassBorderTop)
            )
        ),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isRecording) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .graphicsLayer {
                            val s = 0.85f + dotPulse * 0.35f
                            scaleX = s
                            scaleY = s
                            this.alpha = dotPulse
                        }
                        .clip(CircleShape)
                        .background(accentRed)
                )

                // 7 live audio-reactive waveform bars
                Row(
                    modifier = Modifier.weight(1f).height(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                ) {
                    val weights = listOf(0.55f, 0.82f, 1.0f, 0.92f, 1.0f, 0.78f, 0.50f)
                    for (b in 0..6) {
                        val ripple = (kotlin.math.sin(wavePhase.toDouble() + b * 0.75).toFloat() + 1f) * 0.5f
                        val barFraction = (0.20f + smoothLevel * weights[b] * (0.45f + 0.55f * ripple)).coerceIn(0.18f, 1f)
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .fillMaxHeight(barFraction)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(accentCyan, primary, accentRed.copy(alpha = 0.85f))
                                    )
                                )
                        )
                    }
                }

                Text(
                    text = timerText,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    onClick = onStop,
                    shape = CircleShape,
                    color = accentRed.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, accentRed.copy(alpha = 0.58f)),
                    modifier = Modifier.size(30.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(accentRed)
                        )
                    }
                }
            } else if (isTranscribing) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally)
                ) {
                    for (d in 0..2) {
                        val pulse = (kotlin.math.sin(wavePhase.toDouble() - d * 0.9) + 1.0).toFloat() * 0.5f
                        Box(
                            modifier = Modifier
                                .height(5.dp)
                                .width((6f + pulse * 10f).dp)
                                .clip(CircleShape)
                                .background(
                                    if (d == 1) accentCyan.copy(alpha = 0.55f + pulse * 0.45f)
                                    else primary.copy(alpha = 0.45f + pulse * 0.55f)
                                )
                        )
                    }
                    Text(
                        text = "ভয়েস বাংলায় লেখা হচ্ছে...",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun WordRollingRichText(
    text: String,
    animateReveal: Boolean,
    modifier: Modifier = Modifier
) {
    var revealedWordCount by remember(text, animateReveal) {
        mutableIntStateOf(if (animateReveal) 0 else Int.MAX_VALUE)
    }
    val totalWords = remember(text) {
        text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.size
    }

    LaunchedEffect(text, animateReveal) {
        if (animateReveal) {
            val stepDelay = when {
                totalWords > 120 -> 14L
                totalWords > 60 -> 20L
                else -> 28L
            }
            for (w in 1..totalWords) {
                revealedWordCount = w
                delay(stepDelay)
            }
            revealedWordCount = Int.MAX_VALUE
        } else {
            revealedWordCount = Int.MAX_VALUE
        }
    }

    val visibleText = remember(text, revealedWordCount) {
        if (revealedWordCount >= totalWords || revealedWordCount == Int.MAX_VALUE) {
            text
        } else {
            var count = 0
            var cutIdx = text.length
            var inSpace = true
            for (idx in text.indices) {
                val ch = text[idx]
                if (ch.isWhitespace()) {
                    inSpace = true
                } else if (inSpace) {
                    count++
                    inSpace = false
                    if (count > revealedWordCount) {
                        cutIdx = idx
                        break
                    }
                }
            }
            text.substring(0, cutIdx).trimEnd()
        }
    }

    val lines = remember(visibleText) { visibleText.lines() }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(5.dp)) {
        lines.forEach { rawLine ->
            val line = rawLine.trimEnd()
            when {
                Regex("^#{4,6}\\s+").containsMatchIn(line) -> {
                    Text(
                        text = formatInlineBold(line.replaceFirst(Regex("^#{4,6}\\s+"), "").trim()),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                line.startsWith("### ") -> {
                    Text(
                        text = formatInlineBold(line.removePrefix("### ").trim()),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                line.startsWith("## ") -> {
                    Text(
                        text = formatInlineBold(line.removePrefix("## ").trim()),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                line.startsWith("# ") -> {
                    Text(
                        text = formatInlineBold(line.removePrefix("# ").trim()),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("•", style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                        Text(
                            text = formatInlineBold(line.drop(2).trim()),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                line.isBlank() -> {
                    Spacer(modifier = Modifier.height(2.dp))
                }
                else -> {
                    Text(
                        text = formatInlineBold(line),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}

private fun formatInlineBold(input: String): AnnotatedString {
    val parts = input.split("**")
    return buildAnnotatedString {
        parts.forEachIndexed { i, part ->
            if (i % 2 == 1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(part) }
            } else {
                append(part)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AiCommandParserScreen(
    isAdmin: Boolean,
    uiState: BanglaAiUiState,
    sessions: List<AiChatSessionEntity> = emptyList(),
    onBack: () -> Unit = {},
    onSendMessage: (String) -> Unit,
    onConfirmTool: () -> Unit,
    onCancelTool: () -> Unit,
    onNewChat: () -> Unit,
    onLoadSession: (String) -> Unit = {},
    onDeleteSession: (String) -> Unit = {},
    onDismissError: () -> Unit,
    hasSeenAiSwipeHint: Boolean = true,
    onMarkAiSwipeHintSeen: () -> Unit = {},
    onAddAttachment: (AiAttachmentDto) -> Unit = {},
    onAddAttachments: (List<AiAttachmentDto>) -> Unit = { list -> list.forEach(onAddAttachment) },
    onRemoveAttachment: (Int) -> Unit = {},
    onRetryMessage: (String) -> Unit = {},
    onRewriteResponse: (String, String) -> Unit = { _, _ -> },
    onTranscribeAudio: (ByteArray) -> Unit = {},
    onConsumeTranscribedText: () -> Unit = {},
    onEditAndResend: (String, String) -> Unit = { _, _ -> },
    onStopGeneration: () -> Unit = {},
    onMarkMessageAnimated: (String) -> Unit = {}
) {
    var inputText by remember { mutableStateOf(TextFieldValue("")) }
    var editingBubbleId by remember { mutableStateOf<String?>(null) }
    var isInputFocused by remember { mutableStateOf(false) }
    var isCapsuleExpanded by remember { mutableStateOf(false) }
    var showSideButtons by remember { mutableStateOf(false) }
    var collapseTrigger by remember { mutableIntStateOf(0) }
    var expandTrigger by remember { mutableIntStateOf(0) }
    var inputAreaHeightPx by remember { mutableIntStateOf(0) }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    var showAttachMenu by remember { mutableStateOf(false) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var previewAttachment by remember { mutableStateOf<AiAttachmentDto?>(null) }
    var htmlChoiceAttachment by remember { mutableStateOf<AiAttachmentDto?>(null) }
    var selectedUserBubble by remember { mutableStateOf<AiChatBubble?>(null) }
    var selectTextContent by remember { mutableStateOf<String?>(null) }
    var retryMenuBubbleId by remember { mutableStateOf<String?>(null) }
    val localFeedback = remember { mutableStateMapOf<String, String>() }
    val focusRequester = remember { FocusRequester() }
    var showOfflineSttDialog by remember { mutableStateOf(false) }
    val blurRadius by animateDpAsState(
        targetValue = if (previewAttachment != null || htmlChoiceAttachment != null || selectedUserBubble != null || selectTextContent != null || showOfflineSttDialog) 16.dp else 0.dp,
        animationSpec = tween(220),
        label = "previewBlur"
    )
    BackHandler(enabled = previewAttachment != null || htmlChoiceAttachment != null || selectedUserBubble != null || selectTextContent != null || showAttachMenu) {
        previewAttachment = null
        htmlChoiceAttachment = null
        selectedUserBubble = null
        selectTextContent = null
        showAttachMenu = false
    }

    val context = LocalContext.current
    val listState = rememberLazyListState()
    val glass = LocalGlassPalette.current
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val dismissInputAndCollapse: () -> Unit = {
        showAttachMenu = false
        retryMenuBubbleId = null
        focusManager.clearFocus()
        keyboardController?.hide()
        if (isCapsuleExpanded) {
            collapseTrigger++
        } else {
            showSideButtons = false
        }
    }

    var isRecordingVoice by remember { mutableStateOf(false) }
    var voiceInsertRange by remember { mutableStateOf<TextRange?>(null) }
    var voiceAudioLevel by remember { mutableFloatStateOf(0f) }
    var voiceElapsedSec by remember { mutableIntStateOf(0) }
    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            voiceElapsedSec = 0
            while (isRecordingVoice) {
                kotlinx.coroutines.delay(1000L)
                if (isRecordingVoice) voiceElapsedSec++
            }
        } else {
            voiceAudioLevel = 0f
        }
    }
    val offlineSttState by OfflineBanglaSttManager.state.collectAsState()
    LaunchedEffect(Unit) {
        OfflineBanglaSttManager.refreshState(context)
    }
    var audioRecordRef by remember { mutableStateOf<AudioRecord?>(null) }
    val recordingActiveFlag = remember { AtomicBoolean(false) }
    var pcmBufferStream by remember { mutableStateOf<ByteArrayOutputStream?>(null) }
    var recordingThread by remember { mutableStateOf<Thread?>(null) }

    fun buildWavBytes(pcmData: ByteArray, sampleRate: Int = 16000): ByteArray {
        val totalAudioLen = pcmData.size
        val totalDataLen = totalAudioLen + 36
        val byteRate = sampleRate * 2
        val header = ByteArray(44)
        header[0] = 'R'.code.toByte(); header[1] = 'I'.code.toByte(); header[2] = 'F'.code.toByte(); header[3] = 'F'.code.toByte()
        header[4] = (totalDataLen and 0xff).toByte()
        header[5] = ((totalDataLen shr 8) and 0xff).toByte()
        header[6] = ((totalDataLen shr 16) and 0xff).toByte()
        header[7] = ((totalDataLen shr 24) and 0xff).toByte()
        header[8] = 'W'.code.toByte(); header[9] = 'A'.code.toByte(); header[10] = 'V'.code.toByte(); header[11] = 'E'.code.toByte()
        header[12] = 'f'.code.toByte(); header[13] = 'm'.code.toByte(); header[14] = 't'.code.toByte(); header[15] = ' '.code.toByte()
        header[16] = 16; header[17] = 0; header[18] = 0; header[19] = 0
        header[20] = 1; header[21] = 0
        header[22] = 1; header[23] = 0
        header[24] = (sampleRate and 0xff).toByte()
        header[25] = ((sampleRate shr 8) and 0xff).toByte()
        header[26] = ((sampleRate shr 16) and 0xff).toByte()
        header[27] = ((sampleRate shr 24) and 0xff).toByte()
        header[28] = (byteRate and 0xff).toByte()
        header[29] = ((byteRate shr 8) and 0xff).toByte()
        header[30] = ((byteRate shr 16) and 0xff).toByte()
        header[31] = ((byteRate shr 24) and 0xff).toByte()
        header[32] = 2; header[33] = 0
        header[34] = 16; header[35] = 0
        header[36] = 'd'.code.toByte(); header[37] = 'a'.code.toByte(); header[38] = 't'.code.toByte(); header[39] = 'a'.code.toByte()
        header[40] = (totalAudioLen and 0xff).toByte()
        header[41] = ((totalAudioLen shr 8) and 0xff).toByte()
        header[42] = ((totalAudioLen shr 16) and 0xff).toByte()
        header[43] = ((totalAudioLen shr 24) and 0xff).toByte()
        return header + pcmData
    }

    fun stopAndTranscribeVoice() {
        recordingActiveFlag.set(false)
        isRecordingVoice = false
        val rec = audioRecordRef
        val th = recordingThread
        val stream = pcmBufferStream
        audioRecordRef = null
        recordingThread = null
        pcmBufferStream = null
        runCatching { th?.join(400) }
        if (rec != null) {
            runCatching {
                if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    rec.stop()
                }
                rec.release()
            }
        }
        val pcmBytes = runCatching { stream?.toByteArray() }.getOrNull()
        if (pcmBytes != null && pcmBytes.size > 3200) {
            onTranscribeAudio(buildWavBytes(pcmBytes, 16000))
        } else if (pcmBytes != null && pcmBytes.isNotEmpty()) {
            android.widget.Toast.makeText(context, "আরেকটু স্পষ্ট করে কথা বলুন", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    @Suppress("MissingPermission")
    fun startVoiceRecording() {
        if (!OfflineBanglaSttManager.isModelReady(context)) {
            showOfflineSttDialog = true
            return
        }
        runCatching {
            val sampleRate = 16000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)
            var rec = AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
            if (rec.state != AudioRecord.STATE_INITIALIZED) {
                rec.release()
                rec = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf * 2
                )
            }
            check(rec.state == AudioRecord.STATE_INITIALIZED) { "AudioRecord init failed" }
            voiceInsertRange = inputText.selection
            val baos = ByteArrayOutputStream()
            recordingActiveFlag.set(true)
            rec.startRecording()
            val th = Thread {
                val buf = ByteArray(minBuf)
                while (recordingActiveFlag.get()) {
                    val read = rec.read(buf, 0, buf.size)
                    if (read > 0) {
                        baos.write(buf, 0, read)
                        var sumSq = 0.0
                        val samples = read / 2
                        var bi = 0
                        while (bi + 1 < read) {
                            val lo = buf[bi].toInt() and 0xFF
                            val hi = buf[bi + 1].toInt()
                            val s = (hi shl 8) or lo
                            sumSq += (s * s).toDouble()
                            bi += 2
                        }
                        if (samples > 0) {
                            val rms = kotlin.math.sqrt(sumSq / samples).toFloat()
                            val normalized = ((rms - 180f) / 4200f).coerceIn(0f, 1f)
                            voiceAudioLevel = voiceAudioLevel * 0.45f + normalized * 0.55f
                        }
                    }
                }
            }.apply { start() }
            pcmBufferStream = baos
            audioRecordRef = rec
            recordingThread = th
            isRecordingVoice = true
        }.onFailure {
            recordingActiveFlag.set(false)
            isRecordingVoice = false
            audioRecordRef = null
            pcmBufferStream = null
            recordingThread = null
            android.widget.Toast.makeText(context, "মাইক্রোফোন চালু করা যায়নি", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            recordingActiveFlag.set(false)
            runCatching { recordingThread?.join(250) }
            runCatching {
                audioRecordRef?.stop()
                audioRecordRef?.release()
            }
            audioRecordRef = null
            recordingThread = null
            pcmBufferStream = null
        }
    }

    LaunchedEffect(uiState.transcribedTextEvent) {
        val rawTranscript = uiState.transcribedTextEvent
        if (!rawTranscript.isNullOrBlank()) {
            val currentText = inputText.text
            val savedSel = voiceInsertRange ?: inputText.selection
            val start = savedSel.min.coerceIn(0, currentText.length)
            val end = savedSel.max.coerceIn(start, currentText.length)
            val prefix = currentText.substring(0, start)
            val suffix = currentText.substring(end)
            val cleanT = rawTranscript.trim()

            val needsLeadingSpace = prefix.isNotEmpty() &&
                !prefix.last().isWhitespace() &&
                prefix.last() !in listOf('(', '[', '{', '"', '\'')
            val needsTrailingSpace = suffix.isNotEmpty() &&
                !suffix.first().isWhitespace() &&
                suffix.first() !in listOf('।', ',', '?', '!', '.', ':', ';', ')', ']', '}')

            val insertion = (if (needsLeadingSpace) " " else "") + cleanT + (if (needsTrailingSpace) " " else "")
            val updatedText = prefix + insertion + suffix
            val newCursor = (prefix.length + (if (needsLeadingSpace) 1 else 0) + cleanT.length)
                .coerceIn(0, updatedText.length)

            inputText = TextFieldValue(text = updatedText, selection = TextRange(newCursor))
            voiceInsertRange = null
            onConsumeTranscribedText()
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            startVoiceRecording()
        } else {
            android.widget.Toast.makeText(context, "ভয়েস ইনপুটের জন্য মাইক্রোফোন পারমিশন দিন", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) {
            pendingCameraUri?.let { uri ->
                readAttachmentFromUri(context, uri)?.let { onAddAttachments(listOf(it)) }
            }
        }
    }
    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
        if (uris.isNotEmpty()) {
            val list = uris.mapNotNull { readAttachmentFromUri(context, it) }
            if (list.isNotEmpty()) onAddAttachments(list)
        }
    }
    val filePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val list = uris.mapNotNull { readAttachmentFromUri(context, it) }
            if (list.isNotEmpty()) onAddAttachments(list)
        }
    }

    LaunchedEffect(uiState.messages.size, uiState.pendingToolCall, uiState.isLoading) {
        val totalItems = uiState.messages.size +
            (if (uiState.isLoading) 1 else 0) +
            (if (uiState.pendingToolCall != null) 1 else 0)
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }



    Box(modifier = Modifier.fillMaxSize()) {
    val drawerWidthPx = with(LocalDensity.current) { 292.dp.toPx() }
    val drawerProgress = drawerState.currentOffset.let { off ->
        if (off.isNaN()) {
            if (drawerState.targetValue == DrawerValue.Open) 1f else 0f
        } else {
            (1f - (kotlin.math.abs(off) / drawerWidthPx)).coerceIn(0f, 1f)
        }
    }
    ModalNavigationDrawer(
        modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.dp) Modifier.blur(blurRadius) else Modifier,
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            val easedDrawer = FastOutSlowInEasing.transform(drawerProgress)
            ModalDrawerSheet(
                drawerContainerColor = glass.backdropTop.copy(alpha = 0.86f),
                drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                modifier = Modifier
                    .width(292.dp)
                    .graphicsLayer {
                        val s = 0.94f + easedDrawer * 0.06f
                        scaleX = s
                        scaleY = s
                        alpha = 0.35f + easedDrawer * 0.65f
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                translationX = (-26f * (1f - easedDrawer)) * density
                                alpha = easedDrawer.coerceIn(0f, 1f)
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BanglaAiLogo(size = 34.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("চ্যাট হিস্ট্রি", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("লোকাল স্টোরেজে সংরক্ষিত", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    GlassPillButton(
                        text = "+ নতুন চ্যাট শুরু করুন",
                        primary = true,
                        onClick = {
                            onNewChat()
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                val p = ((drawerProgress - 0.12f) / 0.88f).coerceIn(0f, 1f)
                                translationX = (-34f * (1f - p)) * density
                                scaleX = 0.92f + p * 0.08f
                                scaleY = 0.92f + p * 0.08f
                                alpha = p
                            }
                    )

                    if (sessions.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "এখনো কোনো পুরনো চ্যাট নেই",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(sessions, key = { it.id }) { sess ->
                                val isActive = sess.id == uiState.sessionId
                                Surface(
                                    onClick = {
                                        onLoadSession(sess.id)
                                        scope.launch { drawerState.close() }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f) else glass.glassSurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else glass.glassBorderTop
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.ChatBubbleOutline,
                                            contentDescription = null,
                                            tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                sess.title,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                dateFmt.format(Date(sess.updatedAt)),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteSession(sess.id) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.DeleteOutline,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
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
    ) {
        val easedCanvas = FastOutSlowInEasing.transform(drawerProgress)
        val canvasCorner = (easedCanvas * 26f).dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1f - (easedCanvas * 0.06f)
                    scaleX = s
                    scaleY = s
                    translationX = easedCanvas * 42f * density
                    shape = RoundedCornerShape(canvasCorner)
                    clip = easedCanvas > 0.001f
                    shadowElevation = easedCanvas * 16f * density
                }
        ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {


            LaunchedEffect(uiState.errorMessage) {
                if (uiState.errorMessage != null) {
                    kotlinx.coroutines.delay(3800L)
                    onDismissError()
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

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(drawerState.isOpen) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val edgePx = 42.dp.toPx()
                            if (down.position.x > edgePx) return@awaitEachGesture
                            var totalDx = 0f
                            var totalDy = 0f
                            val thresholdPx = 56.dp.toPx()
                            while (true) {
                                val ev = awaitPointerEvent(PointerEventPass.Initial)
                                val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                                if (!ch.pressed) break
                                totalDx += (ch.position.x - ch.previousPosition.x)
                                totalDy += (ch.position.y - ch.previousPosition.y)
                                if (!drawerState.isOpen && totalDx > thresholdPx && kotlin.math.abs(totalDx) > kotlin.math.abs(totalDy) * 1.6f) {
                                    scope.launch { drawerState.open() }
                                    break
                                }
                            }
                        }
                    }
            ) {
            if (uiState.messages.isEmpty() && !uiState.isLoading) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .fillMaxWidth()
                        .pointerInput(Unit) { detectTapGestures(onTap = { dismissInputAndCollapse() }) },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp, bottom = (with(LocalDensity.current) { inputAreaHeightPx.toDp() } + 24.dp).coerceAtLeast(104.dp))
                ) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BanglaAiLogo(size = 62.dp)
                            Text("আমি বাংলা এআই", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text(
                                if (isAdmin) "বাজার, মিল, জমা, ফাইল বা হিসাব—যেকোনো কিছু বলুন"
                                else "মিল রিকোয়েস্ট, হিসাব বিশ্লেষণ ও সেটিংস বাংলায় বলুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    items(suggestions) { sample ->
                        Surface(
                            onClick = {
                                dismissInputAndCollapse()
                                if (!uiState.isLoading && uiState.pendingToolCall == null) onSendMessage(sample)
                            },
                            shape = RoundedCornerShape(18.dp),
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
                                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Text(sample, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) { detectTapGestures(onTap = { dismissInputAndCollapse() }) },
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp, bottom = (with(LocalDensity.current) { inputAreaHeightPx.toDp() } + 24.dp).coerceAtLeast(104.dp))
                ) {
                    items(uiState.messages, key = { it.id }) { msg ->
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = if (msg.isUser) Alignment.End else Alignment.Start
                        ) {
                            if (msg.isUser) {
                                if (msg.attachments.isNotEmpty()) {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                                        contentPadding = PaddingValues(bottom = 6.dp)
                                    ) {
                                        itemsIndexed(msg.attachments, key = { idx, item -> "${msg.id}_att_${idx}_${item.name}" }) { _, att ->
                                            AiAttachmentCard(
                                                attachment = att,
                                                showRemove = false,
                                                onPreview = {
                                                    val lower = att.name.lowercase()
                                                    if (lower.endsWith(".html") || lower.endsWith(".htm") || att.mimeType.contains("html", true)) {
                                                        htmlChoiceAttachment = att
                                                    } else {
                                                        previewAttachment = att
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                                val bubbleShape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = 18.dp,
                                    bottomEnd = 4.dp
                                )
                                val bubbleBg = if (msg.isFailed) {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                }
                                val bubbleBorder = if (msg.isFailed) {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
                                }
                                if (msg.text.isNotBlank() || msg.isFailed) {
                                Surface(
                                    shape = bubbleShape,
                                    color = bubbleBg,
                                    border = BorderStroke(1.dp, bubbleBorder),
                                    modifier = Modifier
                                        .widthIn(min = 72.dp, max = 308.dp)
                                        .combinedClickable(
                                            onClick = { dismissInputAndCollapse() },
                                            onLongClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                selectedUserBubble = msg
                                            }
                                        )
                                ) {
                                    Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)) {
                                        Text(
                                            text = formatInlineBold(msg.text),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (msg.isFailed) {
                                            Spacer(modifier = Modifier.height(3.dp))
                                            Text(
                                                "পাঠানো যায়নি • ধরে রাখুন (Retry)",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                }
                            } else {
                                // Full-width borderless AI response (no reply card)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 2.dp, vertical = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        BanglaAiLogo(size = 18.dp)
                                        Text(
                                            "বাংলা এআই",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    AiRichContentRenderer(
                                        messageId = msg.id,
                                        rawText = msg.text,
                                        animateReveal = msg.animateReveal,
                                        onRevealFinished = { onMarkMessageAnimated(msg.id) },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            // AI answer bottom action row (Like, Dislike, Copy, Retry -> Shorter / Longer / Retry)
                            if (!msg.isUser) {
                                val vote = localFeedback[msg.id]
                                Box {
                                    Row(
                                        modifier = Modifier.padding(start = 4.dp, top = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        IconButton(
                                            onClick = { localFeedback[msg.id] = if (vote == "LIKE") "" else "LIKE" },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                if (vote == "LIKE") Icons.Filled.ThumbUp else Icons.Outlined.ThumbUp,
                                                contentDescription = "Like",
                                                tint = if (vote == "LIKE") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { localFeedback[msg.id] = if (vote == "DISLIKE") "" else "DISLIKE" },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                if (vote == "DISLIKE") Icons.Filled.ThumbDown else Icons.Outlined.ThumbDown,
                                                contentDescription = "Dislike",
                                                tint = if (vote == "DISLIKE") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(msg.text.replace("**", "")))
                                                android.widget.Toast.makeText(context, "উত্তর কপি করা হয়েছে", android.widget.Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.ContentCopy,
                                                contentDescription = "Copy",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { retryMenuBubbleId = msg.id },
                                            enabled = !uiState.isLoading,
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                Icons.Outlined.Refresh,
                                                contentDescription = "Retry",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }

                                    LiquidGlassPopupMenu(
                                        expanded = retryMenuBubbleId == msg.id,
                                        onDismissRequest = { retryMenuBubbleId = null }
                                    ) {
                                        LiquidGlassMenuRow(
                                            text = "সংক্ষিপ্ত (Shorter)",
                                            icon = Icons.Outlined.ShortText,
                                            onClick = {
                                                retryMenuBubbleId = null
                                                onRewriteResponse(msg.id, "SHORTER")
                                            }
                                        )
                                        LiquidGlassMenuRow(
                                            text = "বিস্তারিত (Longer)",
                                            icon = Icons.Outlined.Subject,
                                            onClick = {
                                                retryMenuBubbleId = null
                                                onRewriteResponse(msg.id, "LONGER")
                                            }
                                        )
                                        LiquidGlassMenuRow(
                                            text = "আবার চেষ্টা (Retry)",
                                            icon = Icons.Outlined.Refresh,
                                            onClick = {
                                                retryMenuBubbleId = null
                                                onRewriteResponse(msg.id, "RETRY")
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.isLoading) {
                        item(key = "ai_thinking") {
                            ThreeDot3DThinkingIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }

                    if (uiState.pendingToolCall != null) {
                        item(key = "pending_confirm") {
                            LiquidGlassCard(elevated = true, animateEntrance = false, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "কাজটি নিশ্চিত করুন",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(uiState.pendingToolCall.confirmText, style = MaterialTheme.typography.bodyMedium)
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = onCancelTool, modifier = Modifier.weight(1f), enabled = !uiState.isLoading) { Text("বাতিল") }
                                    Button(onClick = onConfirmTool, modifier = Modifier.weight(1f), enabled = !uiState.isLoading) { Text("হ্যাঁ, নিশ্চিত করুন") }
                                }
                            }
                        }
                    }
                }
            }
            }

            // Attached files & photos preview boxes


            LaunchedEffect(drawerState.isOpen) {
                if (drawerState.isOpen && !hasSeenAiSwipeHint) {
                    onMarkAiSwipeHintSeen()
                }
            }

            if (!hasSeenAiSwipeHint) {
                val hintInf = rememberInfiniteTransition(label = "swipe_hint")
                val slideDp by hintInf.animateFloat(
                    initialValue = 0f,
                    targetValue = 28f,
                    animationSpec = infiniteRepeatable(animation = tween(950, easing = FastOutSlowInEasing), repeatMode = RepeatMode.Reverse),
                    label = "swipe_dx"
                )
                Surface(
                    onClick = { onMarkAiSwipeHintSeen() },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(modifier = Modifier.width(48.dp), contentAlignment = Alignment.CenterStart) {
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.offset(x = slideDp.dp).size(20.dp))
                        }
                        Text("চ্যাট হিস্ট্রি দেখতে বাম থেকে ডানে সোয়াইপ করুন", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                        Text("বুঝেছি", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Bottom Morphing Liquid Capsule -> Bouncy Collapse & Side-Ball Tuck + Dynamic Height Tracking
        }

        // Capsule expansion state & animations scoped to the outer Box so the floating bottom Column can read them
        val isExpanded = isCapsuleExpanded || isInputFocused || showAttachMenu
            val scopeCap = rememberCoroutineScope()
            val widthProgress = remember { Animatable(if (isExpanded) 1f else 0f) }
            val boxScaleX = remember { Animatable(1f) }
            val boxScaleY = remember { Animatable(1f) }
            val textAlpha = remember { Animatable(if (isExpanded) 1f else 0f) }
            val sideBallScale = remember { Animatable(if (isExpanded) 1f else 0f) }
            val sideBallSlide = remember { Animatable(if (isExpanded) 0f else 1f) }
            var animatingCap by remember { mutableStateOf(false) }

            val plusRotation by animateFloatAsState(
                targetValue = if (showAttachMenu) 45f else 0f,
                animationSpec = spring(dampingRatio = 0.70f, stiffness = 480f),
                label = "plusRot"
            )

            fun expandCapsule() {
                if (isCapsuleExpanded || animatingCap) return
                scopeCap.launch {
                    animatingCap = true
                    isCapsuleExpanded = true
                    // Step 1: Prompt box alone expands past its shape, then settles back
                    showSideButtons = false
                    sideBallScale.snapTo(0.15f)
                    sideBallSlide.snapTo(1f)
                    coroutineScope {
                        launch { boxScaleX.animateTo(0.90f, tween(55, easing = FastOutSlowInEasing)) }
                        launch { boxScaleY.animateTo(0.88f, tween(55, easing = FastOutSlowInEasing)) }
                    }
                    coroutineScope {
                        launch { widthProgress.animateTo(1.06f, tween(135, easing = FastOutSlowInEasing)) }
                        launch { boxScaleX.animateTo(1.07f, tween(135, easing = FastOutSlowInEasing)) }
                        launch { boxScaleY.animateTo(1.05f, tween(135, easing = FastOutSlowInEasing)) }
                    }
                    coroutineScope {
                        launch { widthProgress.animateTo(1.0f, spring(dampingRatio = 0.56f, stiffness = 480f)) }
                        launch { boxScaleX.animateTo(1.0f, spring(dampingRatio = 0.56f, stiffness = 480f)) }
                        launch { boxScaleY.animateTo(1.0f, spring(dampingRatio = 0.56f, stiffness = 480f)) }
                    }
                    // Step 2: Release both side buttons outward past resting distance, then bounce back into place
                    showSideButtons = true
                    coroutineScope {
                        launch { sideBallSlide.animateTo(-0.22f, tween(115, easing = FastOutSlowInEasing)) }
                        launch { sideBallScale.animateTo(1.18f, tween(115, easing = FastOutSlowInEasing)) }
                        launch { boxScaleX.animateTo(0.96f, tween(95, easing = FastOutSlowInEasing)) }
                    }
                    coroutineScope {
                        launch { sideBallSlide.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 460f)) }
                        launch { sideBallScale.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 460f)) }
                        launch { boxScaleX.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 480f)) }
                        launch { textAlpha.animateTo(1f, tween(120, easing = FastOutSlowInEasing)) }
                    }
                    animatingCap = false
                    runCatching { focusRequester.requestFocus() }
                }
            }

            fun collapseCapsule() {
                if (!isCapsuleExpanded || animatingCap) return
                scopeCap.launch {
                    animatingCap = true
                    // 1. Fade out text & pop the two side balls outward briefly before tucking into the prompt box
                    coroutineScope {
                        launch { textAlpha.animateTo(0f, tween(80, easing = FastOutSlowInEasing)) }
                        launch { sideBallScale.animateTo(1.18f, tween(75, easing = FastOutSlowInEasing)) }
                    }
                    // 2. Slide both balls inward into the prompt box while the prompt box swells outward to absorb them
                    coroutineScope {
                        launch { sideBallSlide.animateTo(1f, tween(135, easing = FastOutSlowInEasing)) }
                        launch { sideBallScale.animateTo(0.15f, tween(135, easing = FastOutSlowInEasing)) }
                        launch { boxScaleX.animateTo(1.07f, tween(95, easing = FastOutSlowInEasing)) }
                        launch { boxScaleY.animateTo(1.10f, tween(95, easing = FastOutSlowInEasing)) }
                    }
                    showSideButtons = false
                    // 3. Prompt box bounces inward-outward and folds smoothly into the collapsed capsule
                    coroutineScope {
                        launch { widthProgress.animateTo(0f, spring(dampingRatio = 0.70f, stiffness = 420f)) }
                        launch { boxScaleX.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 440f)) }
                        launch { boxScaleY.animateTo(1f, spring(dampingRatio = 0.70f, stiffness = 440f)) }
                    }
                    isCapsuleExpanded = false
                    isInputFocused = false
                    animatingCap = false
                }
            }

            LaunchedEffect(collapseTrigger) {
                if (collapseTrigger > 0 && isCapsuleExpanded) {
                    collapseCapsule()
                }
            }
            LaunchedEffect(expandTrigger) {
                if (expandTrigger > 0 && !isCapsuleExpanded) {
                    expandCapsule()
                }
            }



        // Truly floating Liquid Glass top header (menu, AI title, new chat pill float OVER scrolling messages)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 8.dp)
                .pointerInput(Unit) { detectTapGestures(onTap = { dismissInputAndCollapse() }) },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                onClick = {
                    dismissInputAndCollapse()
                    scope.launch { drawerState.open() }
                },
                shape = CircleShape,
                color = glass.glassSurfaceElevated.copy(alpha = 0.58f),
                border = BorderStroke(1.dp, glass.glassBorderTop.copy(alpha = 0.72f)),
                modifier = Modifier
                    .size(40.dp)
                    .elasticLiquidTouch(maxDragDp = 5f, cancelOnScroll = false)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Menu,
                        contentDescription = "Chat History",
                        modifier = Modifier.size(20.dp).graphicsLayer {
                            rotationZ = drawerProgress * 90f
                            val s = 1f - drawerProgress * 0.08f
                            scaleX = s
                            scaleY = s
                        }
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = glass.glassSurfaceElevated.copy(alpha = 0.58f),
                border = BorderStroke(1.dp, glass.glassBorderTop.copy(alpha = 0.72f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BanglaAiLogo(size = 26.dp)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("বাংলা এআই", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(glass.positive)
                        )
                    }
                }
            }

            Surface(
                onClick = {
                    dismissInputAndCollapse()
                    onNewChat()
                },
                shape = RoundedCornerShape(50),
                color = glass.glassSurfaceElevated.copy(alpha = 0.58f),
                border = BorderStroke(1.dp, glass.glassBorderTop.copy(alpha = 0.72f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Outlined.EditNote, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
                    Text("নতুন", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Gentle floating Liquid Glass warning/info notice pill (never pushes chat down or looks like a scary crash)
        AnimatedVisibility(
            visible = uiState.errorMessage != null,
            enter = fadeIn(tween(180)) + slideInVertically(
                initialOffsetY = { -it / 2 },
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 380f)
            ) + scaleIn(initialScale = 0.92f),
            exit = fadeOut(tween(150)) + slideOutVertically(targetOffsetY = { -it / 2 }),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 62.dp, start = 20.dp, end = 20.dp)
        ) {
            val msgText = uiState.errorMessage.orEmpty()
            val warmAmber = Color(0xFFF59E0B)
            Surface(
                shape = RoundedCornerShape(50),
                color = glass.glassSurfaceElevated.copy(alpha = 0.86f),
                border = BorderStroke(1.dp, warmAmber.copy(alpha = 0.45f)),
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = warmAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = msgText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Dismiss",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { onDismissError() }
                    )
                }
            }
        }

        // Truly floating bottom overlay (edge-to-edge, zero side clipping):
        // Stacks [Uploaded Files] -> [Voice Waveform Pill] -> [Composer Capsule] cleanly with zero overlap
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .onSizeChanged { inputAreaHeightPx = it.height }
                .padding(bottom = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = uiState.attachedFiles.isNotEmpty(),
                enter = fadeIn(tween(180)) + expandVertically(spring(dampingRatio = 0.68f, stiffness = 360f)) + scaleIn(initialScale = 0.94f),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(160)) + scaleOut(targetScale = 0.94f)
            ) {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    itemsIndexed(uiState.attachedFiles, key = { idx, item -> "${idx}_${item.name}" }) { idx, att ->
                        AiAttachmentCard(
                            attachment = att,
                            onPreview = {
                                val lower = att.name.lowercase()
                                if (lower.endsWith(".html") || lower.endsWith(".htm") || att.mimeType.contains("html", true)) {
                                    htmlChoiceAttachment = att
                                } else {
                                    previewAttachment = att
                                }
                            },
                            onRemove = { onRemoveAttachment(idx) }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = isRecordingVoice || uiState.isTranscribingVoice,
                enter = fadeIn(tween(180)) + expandVertically(spring(dampingRatio = 0.65f, stiffness = 360f)) + scaleIn(
                    initialScale = 0.88f,
                    animationSpec = spring(dampingRatio = 0.60f, stiffness = 380f)
                ),
                exit = fadeOut(tween(140)) + shrinkVertically(tween(160)) + scaleOut(targetScale = 0.92f)
            ) {
                LiquidGlassVoiceIndicator(
                    isRecording = isRecordingVoice,
                    isTranscribing = uiState.isTranscribingVoice,
                    audioLevel = voiceAudioLevel,
                    elapsedSeconds = voiceElapsedSec,
                    onStop = { stopAndTranscribeVoice() },
                    modifier = Modifier.padding(horizontal = 14.dp)
                )
            }

            val imeVisibleCap = WindowInsets.ime.getBottom(LocalDensity.current) > 0
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp)
                    .then(if (!imeVisibleCap) Modifier.navigationBarsPadding() else Modifier)
                    .padding(bottom = 2.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                val fullW = maxWidth
                val btnSize = 46.dp
                val gap = 8.dp
                val collapsedW = 104.dp.coerceAtMost(fullW)
                val expandedFieldW = (fullW - (btnSize * 2) - (gap * 2)).coerceAtLeast(160.dp)
                val currentFieldW = androidx.compose.ui.unit.lerp(collapsedW, expandedFieldW, widthProgress.value.coerceIn(0f, 1.06f))

                if (!isExpanded && widthProgress.value < 0.05f) {
                    Surface(
                        onClick = { expandCapsule() },
                        shape = RoundedCornerShape(50),
                        color = glass.glassSurfaceElevated,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .width(104.dp)
                            .height(36.dp)
                            .elasticLiquidTouch(maxDragDp = 6f, cancelOnScroll = false)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            BanglaAiLogo(size = 18.dp)
                        }
                    }
                } else {
                    val densityCap = LocalDensity.current
                    val slideTravelPx = with(densityCap) { (btnSize + gap).toPx() }
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        if (showSideButtons) {
                            Box(modifier = Modifier.align(Alignment.BottomStart)) {
                                Surface(
                                    onClick = { showAttachMenu = !showAttachMenu },
                                    shape = CircleShape,
                                    color = if (showAttachMenu) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f) else glass.glassSurfaceElevated,
                                    border = BorderStroke(
                                        1.dp,
                                        if (showAttachMenu) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f) else glass.glassBorderTop
                                    ),
                                    modifier = Modifier
                                        .size(btnSize)
                                        .graphicsLayer {
                                            translationX = sideBallSlide.value * slideTravelPx
                                            scaleX = sideBallScale.value
                                            scaleY = sideBallScale.value
                                            alpha = sideBallScale.value.coerceIn(0f, 1f)
                                        }
                                        .elasticLiquidTouch(maxDragDp = 6f, cancelOnScroll = false)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Outlined.Add,
                                            contentDescription = "Attach",
                                            tint = if (showAttachMenu) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.size(22.dp).rotate(plusRotation)
                                        )
                                    }
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = glass.glassSurfaceElevated,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .width(currentFieldW)
                                .graphicsLayer {
                                    scaleX = boxScaleX.value
                                    scaleY = boxScaleY.value
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer { alpha = textAlpha.value }
                            ) {
                                if (textAlpha.value > 0.05f) {
                                    if (editingBubbleId != null) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 4.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                                                .padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "প্রম্পট এডিট হচ্ছে...",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Icon(
                                                Icons.Outlined.Close,
                                                contentDescription = "Cancel edit",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp).clickable {
                                                    editingBubbleId = null
                                                    inputText = TextFieldValue("")
                                                }
                                            )
                                        }
                                    }
                                    TextField(
                                        value = inputText,
                                        onValueChange = { inputText = it },
                                        placeholder = {
                                            Text(
                                                when {
                                                    isRecordingVoice -> "শুনছি... কথা বলুন"
                                                    uiState.isTranscribingVoice -> "ভয়েস লেখা হচ্ছে..."
                                                    else -> "বাংলায় লিখুন..."
                                                },
                                                maxLines = 1
                                            )
                                        },
                                        trailingIcon = if (isRecordingVoice || uiState.isTranscribingVoice) {
                                            null
                                        } else {
                                            {
                                                IconButton(
                                                    onClick = {
                                                        val hasPerm = ContextCompat.checkSelfPermission(
                                                            context,
                                                            Manifest.permission.RECORD_AUDIO
                                                        ) == PackageManager.PERMISSION_GRANTED
                                                        if (hasPerm) {
                                                            startVoiceRecording()
                                                        } else {
                                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                                        }
                                                    },
                                                    modifier = Modifier.size(34.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.Mic,
                                                        contentDescription = "Voice input",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                            }
                                        },
                                        maxLines = 5,
                                        enabled = !uiState.isLoading && uiState.pendingToolCall == null,
                                        colors = TextFieldDefaults.colors(
                                            focusedContainerColor = Color.Transparent,
                                            unfocusedContainerColor = Color.Transparent,
                                            disabledContainerColor = Color.Transparent,
                                            focusedIndicatorColor = Color.Transparent,
                                            unfocusedIndicatorColor = Color.Transparent,
                                            disabledIndicatorColor = Color.Transparent
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .focusRequester(focusRequester)
                                            .onFocusChanged { fs ->
                                                isInputFocused = fs.isFocused
                                            }
                                    )
                                } else {
                                    Spacer(modifier = Modifier.fillMaxWidth().height(48.dp))
                                }
                            }
                        }

                        val isGenerating = uiState.isLoading
                        val canSend = (inputText.text.isNotBlank() || uiState.attachedFiles.isNotEmpty()) && !isGenerating && uiState.pendingToolCall == null
                        val actionEnabled = isGenerating || canSend
                        if (showSideButtons) {
                            Box(modifier = Modifier.align(Alignment.BottomEnd)) {
                                Surface(
                                    onClick = {
                                        if (isGenerating) {
                                            onStopGeneration()
                                        } else if (canSend) {
                                            val toSend = inputText.text.trim()
                                            val editId = editingBubbleId
                                            inputText = TextFieldValue("")
                                            editingBubbleId = null
                                            showAttachMenu = false
                                            if (editId != null) {
                                                onEditAndResend(editId, toSend)
                                            } else {
                                                onSendMessage(toSend)
                                            }
                                        }
                                    },
                                    enabled = actionEnabled,
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.Transparent,
                                    border = BorderStroke(
                                        1.dp,
                                        when {
                                            isGenerating -> Color(0xFF14B8A6).copy(alpha = 0.85f)
                                            canSend -> Color.White.copy(alpha = 0.42f)
                                            else -> glass.glassBorderTop
                                        }
                                    ),
                                    modifier = Modifier
                                        .size(btnSize)
                                        .graphicsLayer {
                                            translationX = -sideBallSlide.value * slideTravelPx
                                            scaleX = sideBallScale.value
                                            scaleY = sideBallScale.value
                                            alpha = sideBallScale.value.coerceIn(0f, 1f)
                                        }
                                        .elasticLiquidTouch(enabled = actionEnabled, maxDragDp = 6f, cancelOnScroll = false)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(
                                            when {
                                                isGenerating -> Brush.linearGradient(listOf(Color(0xFF13262E), Color(0xFF0E1D24)))
                                                canSend -> Brush.linearGradient(listOf(Color(0xFF0D9488), Color(0xFF14B8A6), Color(0xFF38BDF8)))
                                                else -> Brush.linearGradient(listOf(glass.glassSurfaceElevated, glass.glassSurfaceElevated))
                                            }
                                        )
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (isGenerating) {
                                            Box(
                                                modifier = Modifier
                                                    .size(13.dp)
                                                    .clip(RoundedCornerShape(3.5.dp))
                                                    .background(Color.White)
                                            )
                                        } else {
                                            Icon(
                                                Icons.AutoMirrored.Rounded.Send,
                                                contentDescription = "Send",
                                                tint = if (canSend) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                                modifier = Modifier.size(20.dp)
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

        // Narrow Vertical Liquid Glass Pill Frame with 3 Round Liquid Glass Buttons directly above (+)
        var attachMenuRendered by remember { mutableStateOf(false) }
        val attachMenuScale = remember { Animatable(0f) }
        val attachMenuAlpha = remember { Animatable(0f) }
        LaunchedEffect(showAttachMenu) {
            if (showAttachMenu) {
                attachMenuRendered = true
                attachMenuScale.snapTo(0.22f)
                attachMenuAlpha.snapTo(0f)
                coroutineScope {
                    launch { attachMenuAlpha.animateTo(1f, tween(120, easing = FastOutSlowInEasing)) }
                    launch { attachMenuScale.animateTo(1f, spring(dampingRatio = 0.68f, stiffness = 460f)) }
                }
            } else if (attachMenuRendered) {
                // Expand slightly past normal size, then collapse bouncy-smoothly down into the (+) icon
                attachMenuScale.animateTo(1.13f, tween(70, easing = FastOutSlowInEasing))
                coroutineScope {
                    launch { attachMenuScale.animateTo(0.16f, tween(145, easing = FastOutSlowInEasing)) }
                    launch { attachMenuAlpha.animateTo(0f, tween(135, easing = FastOutSlowInEasing)) }
                }
                attachMenuRendered = false
            }
        }

        if (attachMenuRendered) {
            val densityMenu = LocalDensity.current
            val bottomClearDp = with(densityMenu) { inputAreaHeightPx.toDp() } + 14.dp
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 14.dp, bottom = bottomClearDp)
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0.5f, 1f)
                        scaleX = attachMenuScale.value
                        scaleY = attachMenuScale.value
                        alpha = attachMenuAlpha.value.coerceIn(0f, 1f)
                    }
                    .elasticLiquidTouch(maxDragDp = 5.5f, cancelOnScroll = false)
            ) {
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = glass.glassSurfaceElevated.copy(alpha = 0.82f),
                    border = BorderStroke(
                        1.dp,
                        Brush.verticalGradient(listOf(glass.glassBorderTop, glass.glassBorderBottom))
                    ),
                    modifier = Modifier.width(62.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Camera (round Liquid Glass button)
                        Surface(
                            onClick = {
                                showAttachMenu = false
                                runCatching {
                                    val tmp = File(context.cacheDir, "ai_cam_${System.currentTimeMillis()}.jpg")
                                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", tmp)
                                    pendingCameraUri = uri
                                    cameraLauncher.launch(uri)
                                }
                            },
                            shape = CircleShape,
                            color = glass.glassSurfaceElevated,
                            border = BorderStroke(1.dp, glass.glassBorderTop),
                            modifier = Modifier
                                .size(46.dp)
                                .elasticLiquidTouch(maxDragDp = 5.5f, cancelOnScroll = false)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.CameraAlt, contentDescription = "Camera", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                            }
                        }

                        // Photos (round Liquid Glass button)
                        Surface(
                            onClick = {
                                showAttachMenu = false
                                photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = CircleShape,
                            color = glass.glassSurfaceElevated,
                            border = BorderStroke(1.dp, glass.glassBorderTop),
                            modifier = Modifier
                                .size(46.dp)
                                .elasticLiquidTouch(maxDragDp = 5.5f, cancelOnScroll = false)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Photos", tint = Color(0xFF38BDF8), modifier = Modifier.size(21.dp))
                            }
                        }

                        // Files (round Liquid Glass button)
                        Surface(
                            onClick = {
                                showAttachMenu = false
                                filePickerLauncher.launch(arrayOf("*/*"))
                            },
                            shape = CircleShape,
                            color = glass.glassSurfaceElevated,
                            border = BorderStroke(1.dp, glass.glassBorderTop),
                            modifier = Modifier
                                .size(46.dp)
                                .elasticLiquidTouch(maxDragDp = 5.5f, cancelOnScroll = false)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.AttachFile, contentDescription = "Files", tint = Color(0xFFA78BFA), modifier = Modifier.size(21.dp))
                            }
                        }
                    }
                }
            }
        }
        }
    }

    // Long-press User Prompt Action Dialog (Copy, Select Text, Edit, and Retry if failed)
    if (selectedUserBubble != null) {
        val target = selectedUserBubble!!
        val raw = target.rawPrompt.ifBlank { target.text }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x88040C10))
                .clickable(onClick = { selectedUserBubble = null }),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = glass.glassSurfaceElevated,
                border = BorderStroke(1.dp, glass.glassBorderTop),
                modifier = Modifier
                    .fillMaxWidth(0.78f)
                    .clickable(enabled = false, onClick = {})
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("প্রম্পট অপশন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    GlassPillButton(
                        text = "Copy",
                        primary = false,
                        onClick = {
                            clipboard.setText(AnnotatedString(raw))
                            selectedUserBubble = null
                            android.widget.Toast.makeText(context, "কপি করা হয়েছে", android.widget.Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    GlassPillButton(
                        text = "Select Text",
                        primary = false,
                        onClick = {
                            selectedUserBubble = null
                            selectTextContent = raw
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    GlassPillButton(
                        text = "Edit",
                        primary = true,
                        onClick = {
                            selectedUserBubble = null
                            editingBubbleId = target.id
                            val ep = target.rawPrompt.ifBlank { raw }
                            inputText = TextFieldValue(text = ep, selection = TextRange(ep.length))
                            expandTrigger++
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (target.isFailed) {
                        GlassPillButton(
                            text = "Retry",
                            primary = true,
                            onClick = {
                                selectedUserBubble = null
                                onRetryMessage(target.id)
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }

    // Free Select Text Dialog
    if (showOfflineSttDialog) {
        val st = offlineSttState
        val isBusy = st is OfflineSttModelState.Downloading || st is OfflineSttModelState.Extracting
        var cardVisible by remember { mutableStateOf(false) }
        LaunchedEffect(Unit) { cardVisible = true }
        val cardScale by animateFloatAsState(
            targetValue = if (cardVisible) 1f else 0.78f,
            animationSpec = spring(dampingRatio = 0.56f, stiffness = 390f),
            label = "sttGlassScale"
        )
        val cardAlpha by animateFloatAsState(
            targetValue = if (cardVisible) 1f else 0f,
            animationSpec = tween(220),
            label = "sttGlassAlpha"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x88040C10))
                .clickable(enabled = !isBusy) { showOfflineSttDialog = false },
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = glass.glassSurfaceElevated.copy(alpha = 0.62f),
                border = BorderStroke(
                    1.2.dp,
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.36f),
                            glass.glassBorderTop.copy(alpha = 0.75f),
                            glass.glassBorderBottom.copy(alpha = 0.38f)
                        )
                    )
                ),
                shadowElevation = 18.dp,
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = cardAlpha
                    }
                    .clickable(enabled = false, onClick = {})
            ) {
                Box(
                    modifier = Modifier.background(
                        Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.14f),
                                Color(0xFF14B8A6).copy(alpha = 0.08f),
                                Color.Black.copy(alpha = 0.16f)
                            )
                        )
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            Color(0xFF14B8A6).copy(alpha = 0.32f),
                                            Color(0xFF38BDF8).copy(alpha = 0.24f)
                                        )
                                    )
                                )
                                .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (st) {
                                    is OfflineSttModelState.Ready -> Icons.Outlined.CheckCircle
                                    is OfflineSttModelState.Error -> Icons.Outlined.ErrorOutline
                                    else -> Icons.Outlined.Mic
                                },
                                contentDescription = null,
                                tint = when (st) {
                                    is OfflineSttModelState.Ready -> Color(0xFF10B981)
                                    is OfflineSttModelState.Error -> Color(0xFFF87171)
                                    else -> Color.White
                                },
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Text(
                            text = "অফলাইন বাংলা ভয়েস মডেল",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )

                        when (st) {
                            is OfflineSttModelState.Downloading -> {
                                val pct = (st.progress * 100).toInt().coerceIn(0, 100)
                                Text(
                                    "${"%.1f".format(st.downloadedMb)} MB / ${"%.1f".format(st.totalMb)} MB  •  $pct%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White.copy(alpha = 0.14f))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(st.progress.coerceIn(0.02f, 1f))
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.horizontalGradient(
                                                    listOf(Color(0xFF14B8A6), Color(0xFF38BDF8))
                                                )
                                            )
                                    )
                                }
                                Text(
                                    "মাঝপথে নেটওয়ার্ক ড্রপ করলেও অটো-রিজিউম হবে",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.62f)
                                )
                            }
                            OfflineSttModelState.Extracting -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = Color(0xFF14B8A6)
                                    )
                                    Text(
                                        "মডেল সেটআপ করা হচ্ছে...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                }
                            }
                            is OfflineSttModelState.Ready -> {
                                Text(
                                    "প্রস্তুত (${"%.1f".format(st.sizeMb)} MB)। এখন ইন্টারনেট ছাড়াই ফ্রি বাংলা ভয়েস টাইপিং ব্যবহার করতে পারবেন।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF6EE7B7),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                            is OfflineSttModelState.Error -> {
                                Text(
                                    st.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFFCA5A5),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                            OfflineSttModelState.NotDownloaded -> {
                                Text(
                                    "একবার প্রায় ৮৩ MB অফলাইন মডেল ডাউনলোড করলেই আজীবন ১০০% ফ্রি ও ইন্টারনেট ছাড়া বাংলা ভয়েস কাজ করবে। অ্যাপের মূল সাইজ বাড়বে না।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color.White.copy(alpha = 0.84f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!isBusy) {
                                GlassPillButton(
                                    text = if (st is OfflineSttModelState.Ready) "বন্ধ করুন" else "পরে",
                                    primary = false,
                                    onClick = { showOfflineSttDialog = false },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            when (st) {
                                is OfflineSttModelState.Ready -> {
                                    GlassPillButton(
                                        text = "ঠিক আছে",
                                        primary = true,
                                        onClick = { showOfflineSttDialog = false },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                is OfflineSttModelState.Downloading, OfflineSttModelState.Extracting -> Unit
                                else -> {
                                    GlassPillButton(
                                        text = if (st is OfflineSttModelState.Error) "আবার চেষ্টা" else "ডাউনলোড (~83 MB)",
                                        primary = true,
                                        onClick = {
                                            scope.launch {
                                                OfflineBanglaSttManager.downloadAndInstall(context)
                                            }
                                        },
                                        modifier = Modifier.weight(1.3f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (selectTextContent != null) {
        val txt = selectTextContent!!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99040C10))
                .clickable(onClick = { selectTextContent = null }),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = glass.glassSurfaceElevated,
                border = BorderStroke(1.dp, glass.glassBorderTop),
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .clickable(enabled = false, onClick = {})
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("টেক্সট সিলেক্ট করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    SelectionContainer {
                        Text(txt, style = MaterialTheme.typography.bodyLarge)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassPillButton(
                            text = "বন্ধ করুন",
                            primary = false,
                            onClick = { selectTextContent = null },
                            modifier = Modifier.weight(1f)
                        )
                        GlassPillButton(
                            text = "সব কপি",
                            primary = true,
                            onClick = {
                                clipboard.setText(AnnotatedString(txt))
                                selectTextContent = null
                                android.widget.Toast.makeText(context, "কপি করা হয়েছে", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }

    // HTML Open-with-Chrome vs Preview-Code Chooser
    if (htmlChoiceAttachment != null) {
        val target = htmlChoiceAttachment!!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0x99040C10))
                .clickable(onClick = { htmlChoiceAttachment = null }),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = glass.glassSurfaceElevated,
                border = BorderStroke(1.dp, glass.glassBorderTop),
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .clickable(enabled = false, onClick = {})
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        target.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "HTML ফাইলটি কীভাবে দেখতে চান?",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GlassPillButton(
                        text = "Open with Chrome",
                        primary = true,
                        onClick = {
                            htmlChoiceAttachment = null
                            runCatching {
                                val uri = target.localUri?.let { Uri.parse(it) } ?: run {
                                    val f = File(context.cacheDir, target.name.ifBlank { "preview.html" })
                                    f.writeText(target.textContent.orEmpty())
                                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                                }
                                val chromeIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(uri, "text/html")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    setPackage("com.android.chrome")
                                }
                                runCatching { context.startActivity(chromeIntent) }.onFailure {
                                    val fallback = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(uri, "text/html")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(fallback)
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    GlassPillButton(
                        text = "Preview Code",
                        primary = false,
                        onClick = {
                            htmlChoiceAttachment = null
                            previewAttachment = target
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Centered File Preview Popup Window with Blurred Background (matches screenshot)
    if (previewAttachment != null) {
        val att = previewAttachment!!
        val isPdf = att.name.lowercase().endsWith(".pdf") || att.mimeType.contains("pdf", true)
        val isImage = att.imageBase64 != null

        var pdfPages by remember(att) { mutableStateOf<List<androidx.compose.ui.graphics.ImageBitmap>>(emptyList()) }
        var pdfLoading by remember(att) { mutableStateOf(isPdf) }

        LaunchedEffect(att) {
            if (isPdf && att.localUri != null) {
                pdfLoading = true
                pdfPages = withContext(Dispatchers.IO) {
                    val list = mutableListOf<androidx.compose.ui.graphics.ImageBitmap>()
                    runCatching {
                        context.contentResolver.openFileDescriptor(Uri.parse(att.localUri), "r")?.use { pfd ->
                            PdfRenderer(pfd).use { renderer ->
                                val maxPages = minOf(renderer.pageCount, 20)
                                for (i in 0 until maxPages) {
                                    renderer.openPage(i).use { page ->
                                        val scale = 2
                                        val bmp = Bitmap.createBitmap(page.width * scale, page.height * scale, Bitmap.Config.ARGB_8888)
                                        bmp.eraseColor(android.graphics.Color.WHITE)
                                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                        list.add(bmp.asImageBitmap())
                                    }
                                }
                            }
                        }
                    }
                    list
                }
                pdfLoading = false
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xA6040C10))
                .clickable(onClick = { previewAttachment = null }),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF0E1B22),
                border = BorderStroke(1.dp, glass.glassBorderTop),
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .fillMaxHeight(0.76f)
                    .clickable(enabled = false, onClick = {})
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    var showPreviewMenu by remember(att.name) { mutableStateOf(false) }
                    val shareOrCopyText = att.textContent.orEmpty()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF14242D))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { previewAttachment = null },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = att.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                        )
                        Box {
                            IconButton(
                                onClick = { showPreviewMenu = true },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(Icons.Outlined.MoreVert, contentDescription = "Options", tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            LiquidGlassPopupMenu(
                                expanded = showPreviewMenu,
                                onDismissRequest = { showPreviewMenu = false }
                            ) {
                                if (shareOrCopyText.isNotBlank()) {
                                    LiquidGlassMenuRow(
                                        text = "টেক্সট কপি করুন",
                                        icon = Icons.Outlined.ContentCopy,
                                        onClick = {
                                            showPreviewMenu = false
                                            clipboard.setText(AnnotatedString(shareOrCopyText))
                                            android.widget.Toast.makeText(context, "কপি হয়েছে", android.widget.Toast.LENGTH_SHORT).show()
                                        }
                                    )
                                    LiquidGlassMenuRow(
                                        text = "ডাউনলোড (.txt)",
                                        icon = Icons.Outlined.Download,
                                        onClick = {
                                            showPreviewMenu = false
                                            runCatching {
                                                val safeName = att.name.replace(Regex("[^a-zA-Z0-9._ -]"), "_").ifBlank { "pasted_text" }
                                                val outFile = File(context.getExternalFilesDir(android.os.Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir, "$safeName.txt")
                                                outFile.writeText(shareOrCopyText, Charsets.UTF_8)
                                                android.widget.Toast.makeText(context, "সেভ হয়েছে: ${outFile.name}", android.widget.Toast.LENGTH_SHORT).show()
                                            }.onFailure {
                                                android.widget.Toast.makeText(context, "ডাউনলোড করা যায়নি", android.widget.Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                    LiquidGlassMenuRow(
                                        text = "শেয়ার করুন",
                                        icon = Icons.Outlined.Share,
                                        onClick = {
                                            showPreviewMenu = false
                                            runCatching {
                                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_SUBJECT, att.name)
                                                    putExtra(Intent.EXTRA_TEXT, shareOrCopyText)
                                                }
                                                context.startActivity(Intent.createChooser(sendIntent, "শেয়ার করুন"))
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Preview Body
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            isImage -> {
                                val bmp = remember(att.imageBase64) {
                                    att.imageBase64?.let { b64 ->
                                        runCatching {
                                            val b = Base64.decode(b64, Base64.DEFAULT)
                                            BitmapFactory.decodeByteArray(b, 0, b.size)?.asImageBitmap()
                                        }.getOrNull()
                                    }
                                }
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = att.name,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize().padding(12.dp)
                                    )
                                }
                            }
                            isPdf -> {
                                if (pdfLoading) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator()
                                    }
                                } else if (pdfPages.isEmpty()) {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text("PDF প্রিভিউ লোড করা যায়নি", style = MaterialTheme.typography.bodyMedium)
                                    }
                                } else {
                                    LazyColumn(
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        itemsIndexed(pdfPages) { idx, pageBmp ->
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Image(
                                                    bitmap = pageBmp,
                                                    contentDescription = "Page ${idx + 1}",
                                                    contentScale = ContentScale.FillWidth,
                                                    modifier = Modifier.fillMaxWidth()
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            else -> {
                                val scroll = rememberScrollState()
                                val isCode = att.name.lowercase().let {
                                    it.endsWith(".html") || it.endsWith(".htm") || it.endsWith(".json") ||
                                        it.endsWith(".xml") || it.endsWith(".js") || it.endsWith(".css") ||
                                        it.endsWith(".kt") || it.endsWith(".py") || it.endsWith(".csv")
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(scroll)
                                        .padding(14.dp)
                                ) {
                                    Text(
                                        text = att.textContent?.ifBlank { "খালি ফাইল" } ?: "প্রিভিউ পাওয়া যায়নি",
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontFamily = if (isCode) FontFamily.Monospace else FontFamily.Default
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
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
    onSyncAllData: () -> Unit = {},
    onOpenReports: () -> Unit = {},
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
    onMealCutoffsChange: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onAdminPaymentNumberChange: (String) -> Unit = {},
    onLinkGoogle: () -> Unit,
    onSetLinkedPassword: (String) -> Unit,
    onRemoveMember: (String) -> Unit,
    onTransferAdmin: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalStrings.current
    val settingsContext = LocalContext.current
    LaunchedEffect(settingsContext) { GlassLookStore.load(settingsContext) }
    var showGlassLookDialog by remember { mutableStateOf(false) }
    val activeGlassPreset = GlassLookStore.currentPreset
    var showLinkEmailDialog by remember { mutableStateOf(false) }
    var transferTargetUid by remember { mutableStateOf<String?>(null) }
    var showRenameMessDialog by remember { mutableStateOf(false) }
    var showDeleteMessConfirm by remember { mutableStateOf(false) }
    var showNavbarThemeDialog by remember { mutableStateOf(false) }
    var showCutoffDialog by remember { mutableStateOf(false) }
    var showPaymentNumDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp, end = 16.dp, bottom = 56.dp),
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

                SettingsRowItem(
                    icon = Icons.Outlined.AutoAwesome,
                    title = if (settings.language == AppLanguage.BANGLA) "গ্লাস থিম ও ব্যাকগ্রাউন্ড" else "Glass Appearance",
                    subtitle = if (settings.language == AppLanguage.BANGLA) activeGlassPreset.titleBn else activeGlassPreset.titleEn,
                    trailing = {
                        Icon(
                            Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    },
                    onClick = { showGlassLookDialog = true }
                )

                if (showGlassLookDialog) {
                    AlertDialog(
                        onDismissRequest = { showGlassLookDialog = false },
                        title = {
                            Text(
                                if (settings.language == AppLanguage.BANGLA) "গ্লাস থিম নির্বাচন করুন" else "Choose Glass Appearance",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        text = {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                GlassLookPreset.entries.forEach { preset ->
                                    val selected = preset == activeGlassPreset
                                    Surface(
                                        onClick = { GlassLookStore.set(settingsContext, preset) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        border = BorderStroke(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary
                                            else Color.White.copy(alpha = 0.18f)
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(RoundedCornerShape(11.dp))
                                                    .background(preset.swatchBg)
                                                    .border(1.dp, Color.White.copy(alpha = 0.28f), RoundedCornerShape(11.dp)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(width = 22.dp, height = 14.dp)
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(preset.swatchGlass)
                                                        .border(0.8.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                                                )
                                            }
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    if (settings.language == AppLanguage.BANGLA) preset.titleBn else preset.titleEn,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    if (settings.language == AppLanguage.BANGLA) preset.subtitleBn else preset.subtitleEn,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    Icons.Outlined.CheckCircle,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showGlassLookDialog = false }) {
                                Text(if (settings.language == AppLanguage.BANGLA) "হয়েছে" else "Done")
                            }
                        }
                    )
                }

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
                        LiquidAnimatedToggle(checked = settings.reducedMotion, onCheckedChange = onReducedMotionChange, activeIcon = Icons.Outlined.Animation, inactiveIcon = Icons.Outlined.MotionPhotosOff)
                    }
                )
                HorizontalDivider()

                SettingsRowItem(
                    icon = Icons.Outlined.Explore,
                    title = "App Tour & Guide",
                    subtitle = "Step-by-step walkthrough of MessMate AI",
                    onClick = onReplayAppTour
                )

                if (isAdmin) {
                    HorizontalDivider()
                    SettingsRowItem(
                        icon = Icons.Outlined.Schedule,
                        title = if (settings.language == AppLanguage.BANGLA) "মিল রিকোয়েস্ট কাট-অফ সময়" else "Meal Request Cutoff Hour",
                        subtitle = if (settings.language == AppLanguage.BANGLA) "সকাল ${formatCutoffTime(settings.breakfastCutoffMinutes)} • দুপুর ${formatCutoffTime(settings.lunchCutoffMinutes)} • রাত ${formatCutoffTime(settings.dinnerCutoffMinutes)}" else "B ${formatCutoffTime(settings.breakfastCutoffMinutes)} • L ${formatCutoffTime(settings.lunchCutoffMinutes)} • D ${formatCutoffTime(settings.dinnerCutoffMinutes)}",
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
                    icon = Icons.Outlined.CloudSync,
                    title = if (settings.language == AppLanguage.BANGLA) "সব ডেটা সিঙ্ক করুন" else "Sync All Data",
                    subtitle = if (settings.language == AppLanguage.BANGLA) "বাকি থাকা লোকাল ও ক্লাউড ডেটা সিঙ্ক করুন" else "Sync any pending local & cloud data",
                    onClick = onSyncAllData
                )
                HorizontalDivider()

                SettingsRowItem(
                    icon = Icons.Outlined.Assessment,
                    title = if (settings.language == AppLanguage.BANGLA) "রিপোর্ট ও CSV এক্সপোর্ট" else "Reports & CSV Exports",
                    subtitle = if (settings.language == AppLanguage.BANGLA) "মাসিক হিসাব, স্ন্যাপশট ও অডিট লগ" else "Monthly summary, snapshots & audit log",
                    onClick = onOpenReports
                )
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
                        LiquidAnimatedToggle(checked = settings.notificationsEnabled, onCheckedChange = onNotificationsChange, activeIcon = Icons.Outlined.NotificationsActive, inactiveIcon = Icons.Outlined.NotificationsOff)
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
        PerMealCutoffDialog(
            settings = settings,
            isAdmin = isAdmin,
            onSave = { bMin, lMin, dMin ->
                onMealCutoffsChange(bMin, lMin, dMin)
                showCutoffDialog = false
            },
            onDismiss = { showCutoffDialog = false }
        )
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


@Composable
fun PerMealCutoffDialog(
    settings: AppSettings,
    isAdmin: Boolean,
    onSave: (Int, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val isBn = settings.language == AppLanguage.BANGLA
    val glass = LocalGlassPalette.current
    var bMin by remember(settings.breakfastCutoffMinutes) { mutableIntStateOf(settings.breakfastCutoffMinutes) }
    var lMin by remember(settings.lunchCutoffMinutes) { mutableIntStateOf(settings.lunchCutoffMinutes) }
    var dMin by remember(settings.dinnerCutoffMinutes) { mutableIntStateOf(settings.dinnerCutoffMinutes) }

    GlassModalDialog(onDismissRequest = onDismiss) {
        Text(
            if (isBn) "মিল কাট-অফ সময়" else "Meal Cutoff Times",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            if (isBn) {
                if (isAdmin) "প্রতিটি বেলার মিল বন্ধের শেষ সময় নির্ধারণ করুন। এই সময়ের পর ওই দিনের রিকোয়েস্ট ব্লক থাকবে।"
                else "এই সময়ের পর আজকের ওই বেলার মিল অফ রিকোয়েস্ট পাঠানো যাবে না; তবে পরের দিনের জন্য পাঠানো যাবে।"
            } else {
                if (isAdmin) "Set the cutoff time for each meal. Requests after cutoff are blocked for that day."
                else "Requests after a meal's cutoff are blocked for today, but allowed for tomorrow."
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        val rows = listOf(
            Triple(if (isBn) "সকালের মিল (০.৫)" else "Breakfast (0.5)", bMin, { v: Int -> bMin = v }),
            Triple(if (isBn) "দুপুরের মিল (১.০)" else "Lunch (1.0)", lMin, { v: Int -> lMin = v }),
            Triple(if (isBn) "রাতের মিল (০.৫)" else "Dinner (0.5)", dMin, { v: Int -> dMin = v })
        )
        val todayIso = remember { java.time.LocalDate.now().toString() }
        val periodOrder = listOf(MealPeriod.BREAKFAST, MealPeriod.LUNCH, MealPeriod.DINNER)

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEachIndexed { idx, (label, mins, setter) ->
                val period = periodOrder[idx]
                val passedToday = isMealCutoffPassed(todayIso, period, settings)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = glass.glassSurfaceElevated,
                    border = BorderStroke(1.dp, glass.glassBorderTop),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            if (!isAdmin) {
                                Text(
                                    if (passedToday) (if (isBn) "আজকের সময় শেষ" else "Closed for today")
                                    else (if (isBn) "আজকের জন্য খোলা" else "Open for today"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (passedToday) glass.negative else glass.positive
                                )
                            }
                        }
                        if (isAdmin) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = { setter((mins - 30).coerceAtLeast(0)) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp)
                                ) { Text("-30m", style = MaterialTheme.typography.labelSmall) }
                                Text(
                                    formatCutoffTime(mins),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                OutlinedButton(
                                    onClick = { setter((mins + 30).coerceAtMost(23 * 60 + 30)) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp)
                                ) { Text("+30m", style = MaterialTheme.typography.labelSmall) }
                            }
                        } else {
                            Text(
                                formatCutoffTime(mins),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(14.dp))
        if (isAdmin) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(text = if (isBn) "বাতিল" else "Cancel", primary = false, onClick = onDismiss, modifier = Modifier.weight(1f))
                GlassPillButton(text = if (isBn) "সেভ করুন" else "Save", primary = true, onClick = { onSave(bMin, lMin, dMin) }, modifier = Modifier.weight(1f))
            }
        } else {
            GlassPillButton(text = if (isBn) "ঠিক আছে" else "OK", primary = true, onClick = onDismiss, modifier = Modifier.fillMaxWidth())
        }
    }
}


@Composable
fun NotificationsScreen(
    isAdmin: Boolean,
    currentUserUid: String,
    isBangla: Boolean,
    pendingUpdate: AppUpdateInfo?,
    requests: List<MealCancellationRequest>,
    auditLogs: List<AuditLog>,
    bazarDutyTodayMember: String?,
    bazarDutyTodayUid: String?,
    onStartUpdate: () -> Unit,
    onReviewMealRequest: (MealCancellationRequest, CancellationRequestStatus) -> Unit,
    onOpenAttendance: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val timeFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }

    val visibleRequests = remember(requests, isAdmin, currentUserUid) {
        if (isAdmin) requests.sortedByDescending { it.createdAt }
        else requests.filter { it.memberUid == currentUserUid }.sortedByDescending { it.createdAt }
    }
    val bazarReminders = remember(auditLogs, currentUserUid, isAdmin) {
        auditLogs
            .filter { it.actionType == "BAZAR_REMINDER" && (isAdmin || it.entityId == currentUserUid) }
            .sortedByDescending { it.timestamp }
            .take(20)
    }

    val hasAnyNotification = pendingUpdate != null ||
        !bazarDutyTodayMember.isNullOrBlank() ||
        bazarReminders.isNotEmpty() ||
        visibleRequests.isNotEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 64.dp, end = 16.dp, bottom = 116.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (pendingUpdate != null) {
            item(key = "notif_app_update") {
                LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.SystemUpdate, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isBangla) "অ্যাপ আপডেট (v${pendingUpdate.latestVersion})" else "App Update (v${pendingUpdate.latestVersion})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                if (isBangla) "নতুন ভার্সন available, অ্যাপ continue করতে latest ভার্সনটা আপডেট করুন।"
                                else "A new version is available. Please update to the latest version to continue.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassPillButton(
                        text = if (isBangla) "আপডেট করুন" else "Update Now",
                        primary = true,
                        onClick = onStartUpdate,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        if (!bazarDutyTodayMember.isNullOrBlank()) {
            item(key = "notif_bazar_today") {
                val isForMe = bazarDutyTodayUid == currentUserUid
                LiquidGlassCard(elevated = isForMe, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = (if (isForMe) glass.warning else MaterialTheme.colorScheme.primary).copy(alpha = 0.16f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Outlined.ShoppingBag,
                                    null,
                                    tint = if (isForMe) glass.warning else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                if (isBangla) "আজকের বাজারের পালা" else "Today's Bazar Duty",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (isForMe) {
                                    if (isBangla) "আজ আপনার বাজারের পালা — সময়মতো বাজার করে হিসাব এন্ট্রি করুন।"
                                    else "It is your turn for bazar duty today."
                                } else {
                                    if (isBangla) "আজ বাজার করবেন: $bazarDutyTodayMember"
                                    else "Assigned today: $bazarDutyTodayMember"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (bazarReminders.isNotEmpty()) {
            item(key = "notif_bazar_reminders_header") {
                Text(
                    if (isBangla) "বাজার রিমাইন্ডার" else "Bazar Reminders",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(bazarReminders, key = { "bazar_${it.id}" }) { log ->
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, null, tint = glass.warning, modifier = Modifier.size(20.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(log.summary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${log.actorName} • ${timeFmt.format(Date(log.timestamp))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        if (visibleRequests.isNotEmpty()) {
            item(key = "notif_meal_requests_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isBangla) "মিল অফ রিকোয়েস্ট" else "Meal Off Requests",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onOpenAttendance) {
                        Text(if (isBangla) "মিল ট্যাব" else "Open Meals")
                    }
                }
            }
            items(visibleRequests.take(30), key = { "req_${it.id}" }) { req ->
                val isPending = req.status == CancellationRequestStatus.PENDING
                val statusColor = when (req.status) {
                    CancellationRequestStatus.PENDING -> glass.warning
                    CancellationRequestStatus.APPROVED -> glass.positive
                    CancellationRequestStatus.REJECTED -> glass.negative
                    CancellationRequestStatus.CANCELLED -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val statusText = when (req.status) {
                    CancellationRequestStatus.PENDING -> if (isBangla) "অপেক্ষমাণ" else "Pending"
                    CancellationRequestStatus.APPROVED -> if (isBangla) "অনুমোদিত" else "Approved"
                    CancellationRequestStatus.REJECTED -> if (isBangla) "বাতিল" else "Rejected"
                    CancellationRequestStatus.CANCELLED -> if (isBangla) "বাতিলকৃত" else "Cancelled"
                }
                LiquidGlassCard(elevated = isPending, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${req.memberName} • ${notifPeriodLabel(req.mealPeriod, isBangla)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${req.dateIso}${if (req.reason.isNotBlank()) " — ${req.reason}" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = statusColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                statusText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = statusColor
                            )
                        }
                    }
                    if (isAdmin && isPending) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { onReviewMealRequest(req, CancellationRequestStatus.REJECTED) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isBangla) "বাতিল" else "Reject")
                            }
                            Button(
                                onClick = { onReviewMealRequest(req, CancellationRequestStatus.APPROVED) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isBangla) "অনুমোদন" else "Approve")
                            }
                        }
                    }
                }
            }
        }

        if (!hasAnyNotification) {
            item(key = "notif_empty") {
                EmptyStateGlass(
                    Icons.Outlined.NotificationsNone,
                    if (isBangla) "কোনো নোটিফিকেশন নেই" else "No notifications yet",
                    if (isBangla) "মিল রিকোয়েস্ট, বাজারের পালা ও অ্যাপ আপডেট এখানে দেখা যাবে।" else "Meal requests, bazar duty reminders & app updates will appear here."
                )
            }
        }
    }
}

private fun notifPeriodLabel(period: MealPeriod, isBangla: Boolean): String = if (isBangla) {
    when (period) {
        MealPeriod.BREAKFAST -> "সকাল"
        MealPeriod.LUNCH -> "দুপুর"
        MealPeriod.DINNER -> "রাত"
    }
} else {
    period.displayName
}


@Composable
fun LiquidAnimatedToggle(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    activeIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Check,
    inactiveIcon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Outlined.Close,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val glass = LocalGlassPalette.current
    val primary = MaterialTheme.colorScheme.primary
    val thumbBias by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 460f),
        label = "liquidToggleBias"
    )
    val trackAlpha by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = tween(220),
        label = "liquidToggleAlpha"
    )
    val thumbStretch by animateFloatAsState(
        targetValue = if (thumbBias > 0.15f && thumbBias < 0.85f) 1.24f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "liquidToggleStretch"
    )
    Box(
        modifier = modifier
            .size(width = 58.dp, height = 32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(glass.glassSurfaceElevated)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        primary.copy(alpha = 0.85f * trackAlpha),
                        Color(0xFF06B6D4).copy(alpha = 0.85f * trackAlpha)
                    )
                )
            )
            .border(
                1.dp,
                if (checked) primary.copy(alpha = 0.7f) else glass.glassBorderTop,
                RoundedCornerShape(16.dp)
            )
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
            .padding(3.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset(x = (26.dp * thumbBias))
                .size(26.dp)
                .graphicsLayer {
                    scaleX = thumbStretch
                }
                .clip(CircleShape)
                .background(if (checked) Color.White else glass.glassSurfaceElevated.copy(alpha = 0.95f))
                .border(1.dp, if (checked) Color.White.copy(alpha = 0.9f) else glass.glassBorderTop, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (checked) activeIcon else inactiveIcon,
                contentDescription = null,
                tint = if (checked) primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}
