package com.messmate.ai.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideInHorizontally
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.platform.LocalFocusManager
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
import com.messmate.ai.BuildConfig
import android.content.Intent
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
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.ui.unit.Dp
import androidx.core.content.FileProvider
import com.messmate.ai.data.local.entity.AiChatSessionEntity
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

import androidx.compose.ui.platform.LocalContext
import com.messmate.ai.data.remote.AiAttachmentDto
import java.io.ByteArrayOutputStream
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
            quadraticBezierTo(cx + r * 1.02f, cy + r * 1.04f, cx + r * 1.05f, cy + r * 0.88f)
            quadraticBezierTo(cx + r * 0.96f, cy + r * 0.42f, cx + r * 0.78f, cy + r * 0.45f)
            close()
        }
        drawPath(tail, color = Color.White)

        val ink = Color(0xFF0A122A)

        fun drawFourPointStar(sx: Float, sy: Float, arm: Float) {
            val inner = arm * 0.36f
            val star = Path().apply {
                moveTo(sx, sy - arm)
                quadraticBezierTo(sx + inner, sy - inner, sx + arm, sy)
                quadraticBezierTo(sx + inner, sy + inner, sx, sy + arm)
                quadraticBezierTo(sx - inner, sy + inner, sx - arm, sy)
                quadraticBezierTo(sx - inner, sy - inner, sx, sy - arm)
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
    onPreview: () -> Unit = {},
    onRemove: () -> Unit
) {
    val glass = LocalGlassPalette.current
    var visible by remember(attachment) { mutableStateOf(true) }
    val scope = rememberCoroutineScope()
    val alphaAnim by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(180),
        label = "attFade"
    )

    val triggerRemove: () -> Unit = {
        if (visible) {
            visible = false
            scope.launch {
                delay(180)
                onRemove()
            }
        }
    }

    val decodedBitmap = remember(attachment.imageBase64) {
        attachment.imageBase64?.let { b64 ->
            runCatching {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            }.getOrNull()
        }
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
            AiAttachmentDto(
                name = name,
                mimeType = "image/jpeg",
                imageBase64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP),
                localUri = uri.toString()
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
            AiAttachmentDto(name = name, mimeType = mime, textContent = textContent, localUri = uri.toString())
        }
    }.getOrNull()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AiCommandParserScreen(
    isAdmin: Boolean,
    uiState: BanglaAiUiState,
    onSendMessage: (String) -> Unit,
    onConfirmTool: () -> Unit,
    onCancelTool: () -> Unit,
    onNewChat: () -> Unit,
    onDismissError: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }
    var isBarExpanded by remember { mutableStateOf(false) }
    var showQuickActions by remember { mutableStateOf(false) }
    var collapseTrigger by remember { mutableIntStateOf(0) }
    val listState = rememberLazyListState()
    val glass = LocalGlassPalette.current
    val clipboard = LocalClipboardManager.current
    val haptic = LocalHapticFeedback.current
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(uiState.messages.size, uiState.pendingToolCall, uiState.isLoading) {
        val totalItems = uiState.messages.size + if (uiState.pendingToolCall != null) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(isBarExpanded) {
                detectTapGestures(
                    onTap = {
                        if (isBarExpanded) {
                            showQuickActions = false
                            focusManager.clearFocus()
                            collapseTrigger++
                        }
                    }
                )
            }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // Header matching PrivateMessagesScreen
        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "বাংলা এআই",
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
                                "LIVE",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = glass.positive
                            )
                        }
                    }
                    Text(
                        text = if (isAdmin) "হিসাব, বাজার ও মিল • লং-প্রেস করে কপি করুন"
                        else "মিল রিকোয়েস্ট ও হিসাব • লং-প্রেস করে কপি করুন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = onNewChat,
                    shape = RoundedCornerShape(50),
                    color = glass.glassSurfaceElevated,
                    border = BorderStroke(1.dp, glass.glassBorderTop)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.Refresh, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("নতুন চ্যাট", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (uiState.errorMessage != null) {
            Spacer(modifier = Modifier.height(8.dp))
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

        Spacer(modifier = Modifier.height(10.dp))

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
                modifier = Modifier.weight(1f),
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
                    LiquidGlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { if (!uiState.isLoading && uiState.pendingToolCall == null) onSendMessage(sample) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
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
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                items(uiState.messages, key = { it.id }) { msg ->
                    val isMine = msg.isUser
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
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        clipboard.setText(AnnotatedString(msg.text))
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
                                        text = timeFmt.format(Date(msg.timestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (isMine) {
                                        Icon(
                                            imageVector = Icons.Outlined.DoneAll,
                                            contentDescription = "Sent",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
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

        if (uiState.isLoading) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 6.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                Text(
                    "বাংলা এআই চিন্তা করছে...",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (showQuickActions && isBarExpanded) {
            val quickTags = if (isAdmin) {
                listOf("আজকের বাজার যোগ করো", "আমার মিল দেখাও", "জমা এন্ট্রি করো", "ডার্ক থিম")
            } else {
                listOf("আমার মিল দেখাও", "মিল বন্ধের রিকোয়েস্ট", "আজকের বাজার", "ডার্ক থিম")
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp)
            ) {
                items(quickTags) { tag ->
                    AssistChip(
                        onClick = {
                            inputText = tag
                            showQuickActions = false
                        },
                        label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }
        }

        MorphingCapsuleChatBar(
            inputText = inputText,
            onInputChange = { inputText = it },
            enabled = !uiState.isLoading && uiState.pendingToolCall == null,
            isExpanded = isBarExpanded,
            collapseTrigger = collapseTrigger,
            onExpandedChange = { expanded ->
                isBarExpanded = expanded
                if (!expanded) showQuickActions = false
            },
            onAddClick = { showQuickActions = !showQuickActions },
            onSendClick = {
                val toSend = inputText.trim()
                if (toSend.isNotEmpty()) {
                    inputText = ""
                    showQuickActions = false
                    onSendMessage(toSend)
                }
            }
        )
        val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
        if (!imeVisible) {
            Spacer(modifier = Modifier.navigationBarsPadding().height(76.dp))
        }
    }
}

@Composable
private fun MorphingCapsuleChatBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    enabled: Boolean,
    isExpanded: Boolean,
    collapseTrigger: Int,
    onExpandedChange: (Boolean) -> Unit,
    onAddClick: () -> Unit,
    onSendClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val scope = rememberCoroutineScope()
    val focusRequester = remember { FocusRequester() }
    val widthProgress = remember { Animatable(if (isExpanded) 1f else 0f) }
    val boxScaleX = remember { Animatable(1f) }
    val boxScaleY = remember { Animatable(1f) }
    val btnReveal = remember { Animatable(if (isExpanded) 1f else 0f) }
    val btnScale = remember { Animatable(if (isExpanded) 1f else 0f) }
    var animating by remember { mutableStateOf(false) }

    fun expandWithBounce() {
        if (isExpanded || animating) return
        scope.launch {
            animating = true
            onExpandedChange(true)
            // 1. Squish inward on capsule press
            coroutineScope {
                launch { boxScaleX.animateTo(0.88f, tween(80, easing = FastOutSlowInEasing)) }
                launch { boxScaleY.animateTo(0.90f, tween(80, easing = FastOutSlowInEasing)) }
            }
            // 2. Bounce outward & expand horizontally into full chat box
            coroutineScope {
                launch { boxScaleX.animateTo(1.035f, spring(dampingRatio = 0.56f, stiffness = 460f)) }
                launch { boxScaleY.animateTo(1.0f, spring(dampingRatio = 0.65f, stiffness = 460f)) }
                launch { widthProgress.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 390f)) }
            }
            // 3. Settle box & pop/release the 2 side buttons cleanly without clipping
            coroutineScope {
                launch { boxScaleX.animateTo(1.0f, spring(dampingRatio = 0.62f, stiffness = 480f)) }
                launch { btnReveal.animateTo(1f, spring(dampingRatio = 0.54f, stiffness = 430f)) }
                launch { btnScale.animateTo(1f, spring(dampingRatio = 0.50f, stiffness = 440f)) }
            }
            animating = false
            runCatching { focusRequester.requestFocus() }
        }
    }

    fun collapseWithBounce() {
        if (!isExpanded || animating) return
        scope.launch {
            animating = true
            // 1. Buttons slightly expand outward, then tuck inside the chat box
            btnScale.animateTo(1.14f, tween(85, easing = FastOutSlowInEasing))
            coroutineScope {
                launch { btnScale.animateTo(0f, tween(170, easing = FastOutSlowInEasing)) }
                launch { btnReveal.animateTo(0f, tween(180, easing = FastOutSlowInEasing)) }
            }
            // 2. Chat box slightly expands, then shrinks with bounce back to capsule
            coroutineScope {
                launch { boxScaleX.animateTo(1.035f, tween(85, easing = FastOutSlowInEasing)) }
                launch { boxScaleY.animateTo(1.04f, tween(85, easing = FastOutSlowInEasing)) }
            }
            coroutineScope {
                launch { widthProgress.animateTo(0f, spring(dampingRatio = 0.60f, stiffness = 420f)) }
                launch { boxScaleX.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 460f)) }
                launch { boxScaleY.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 460f)) }
            }
            onExpandedChange(false)
            animating = false
        }
    }

    LaunchedEffect(collapseTrigger) {
        if (collapseTrigger > 0 && isExpanded) {
            collapseWithBounce()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        val fullW = maxWidth
        val btnSize = 46.dp
        val gap = 8.dp
        val collapsedW = 196.dp.coerceAtMost(fullW)
        val expandedFieldW = (fullW - (btnSize * 2) - (gap * 2)).coerceAtLeast(160.dp)
        val currentFieldW = androidx.compose.ui.unit.lerp(collapsedW, expandedFieldW, widthProgress.value.coerceIn(0f, 1.06f))

        // Left Add (+) button — rendered unclipped so bounce overshoot never cuts off
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(btnSize)
                .graphicsLayer {
                    val s = btnScale.value.coerceAtLeast(0f)
                    scaleX = s
                    scaleY = s
                    alpha = btnReveal.value.coerceIn(0f, 1f)
                    translationX = (1f - btnReveal.value) * 28f
                }
        ) {
            if (btnReveal.value > 0.02f) {
                Surface(
                    onClick = { if (enabled) onAddClick() },
                    shape = CircleShape,
                    color = glass.glassSurfaceElevated,
                    border = BorderStroke(1.dp, glass.glassBorderTop),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Add,
                            contentDescription = "Quick Actions",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // Center morphing capsule <-> input box
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = glass.glassSurfaceElevated,
            border = BorderStroke(1.dp, glass.glassBorderTop),
            modifier = Modifier
                .width(currentFieldW)
                .graphicsLayer {
                    scaleX = boxScaleX.value
                    scaleY = boxScaleY.value
                }
                .then(
                    if (!isExpanded) {
                        Modifier.clickable(enabled = enabled) { expandWithBounce() }
                    } else Modifier
                )
        ) {
            if (!isExpanded && widthProgress.value < 0.25f) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Outlined.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "বাংলায় লিখুন...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            } else {
                TextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    placeholder = { Text("বাংলায় লিখুন...") },
                    maxLines = 4,
                    enabled = enabled,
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
                )
            }
        }

        // Right Send button — rendered unclipped so bounce overshoot never cuts off
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .size(btnSize)
                .graphicsLayer {
                    val s = btnScale.value.coerceAtLeast(0f)
                    scaleX = s
                    scaleY = s
                    alpha = btnReveal.value.coerceIn(0f, 1f)
                    translationX = -(1f - btnReveal.value) * 28f
                }
        ) {
            if (btnReveal.value > 0.02f) {
                FilledIconButton(
                    onClick = onSendClick,
                    enabled = inputText.isNotBlank() && enabled,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send")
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
