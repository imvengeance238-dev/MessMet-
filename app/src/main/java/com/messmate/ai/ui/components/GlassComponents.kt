package com.messmate.ai.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.messmate.ai.data.sync.SyncStatusSummary
import com.messmate.ai.domain.model.AppLanguage
import com.messmate.ai.domain.model.SyncState
import com.messmate.ai.ui.theme.LocalGlassPalette
import com.messmate.ai.ui.theme.LocalReducedMotion
import com.messmate.ai.ui.theme.LocalStrings
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val onBg = MaterialTheme.colorScheme.onBackground
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(glass.backdropTop, glass.backdropBottom)
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    radius = 900f
                )
            )
    ) {
        CompositionLocalProvider(LocalContentColor provides onBg) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    animateSize: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val shape = RoundedCornerShape(20.dp)
    val bgColor = if (elevated) glass.glassSurfaceElevated else glass.glassSurface
    val borderBrush = Brush.verticalGradient(
        colors = listOf(glass.glassBorderTop, glass.glassBorderBottom)
    )

    val animatedModifier = if (reducedMotion || !animateSize) {
        modifier
    } else {
        modifier.animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
    }

    Surface(
        modifier = animatedModifier
            .graphicsLayer { clip = true; this.shape = shape }
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = shape,
        color = bgColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, borderBrush),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun ProfileAvatar(
    name: String,
    photoUrl: String?,
    size: Dp = 44.dp,
    onClick: (() -> Unit)? = null
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "M"
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (!photoUrl.isNullOrBlank()) {
            AsyncImage(
                model = photoUrl,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                text = initial,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun SettingsRowItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (trailing != null) {
            trailing()
        } else if (onClick != null) {
            Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun MetricTile(
    title: String,
    value: String,
    subtitle: String? = null,
    icon: ImageVector,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SyncStatusBadge(
    syncStatus: SyncStatusSummary,
    onSyncClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val s = LocalStrings.current
    val (label, color, icon) = when {
        syncStatus.pendingCount > 0 -> Triple("${syncStatus.pendingCount} ${s.pendingSync}", glass.warning, Icons.Outlined.CloudUpload)
        syncStatus.state == SyncState.ERROR -> Triple(s.syncRetry, glass.negative, Icons.Outlined.CloudOff)
        else -> Triple(s.synced, glass.positive, Icons.Outlined.CloudDone)
    }
    Surface(
        onClick = onSyncClick,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.12f),
        contentColor = color,
        border = BorderStroke(1.dp, color.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = label, tint = color, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = color)
        }
    }
}

@Composable
fun MonthSelectorBar(
    monthKey: String,
    isClosed: Boolean = false,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    val label = runCatching {
        YearMonth.parse(monthKey).format(DateTimeFormatter.ofPattern("MMMM yyyy"))
    }.getOrDefault(monthKey)
    val isCurrent = isCurrentMonth(monthKey)
    val isPast = isPastMonth(monthKey)
    val canGoNext = isPast

    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onPreviousMonth) {
                Icon(Icons.Outlined.ChevronLeft, contentDescription = "Previous month")
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (isCurrent && !isClosed) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = LocalGlassPalette.current.positive.copy(alpha = 0.14f)
                        ) {
                            Text(
                                "CURRENT MONTH",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalGlassPalette.current.positive,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (isPast) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = LocalGlassPalette.current.warning.copy(alpha = 0.14f)
                        ) {
                            Text(
                                "READ-ONLY ARCHIVE",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalGlassPalette.current.warning,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (isClosed) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.14f)
                        ) {
                            Text(
                                "CLOSED",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = onNextMonth,
                enabled = canGoNext
            ) {
                Icon(
                    Icons.Outlined.ChevronRight,
                    contentDescription = "Next month",
                    tint = if (canGoNext) LocalContentColor.current else LocalContentColor.current.copy(alpha = 0.25f)
                )
            }
        }
    }
}

@Composable
fun ReadOnlyArchiveBanner(monthKey: String) {
    val warning = LocalGlassPalette.current.warning
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = warning.copy(alpha = 0.11f),
        border = BorderStroke(1.dp, warning.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(Icons.Outlined.Lock, contentDescription = null, tint = warning, modifier = Modifier.size(16.dp))
            Text(
                "$monthKey is a past month archive. Records are view-only and cannot be edited.",
                style = MaterialTheme.typography.bodyMedium,
                color = warning
            )
        }
    }
}

@Composable
fun EmptyStateGlass(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier.size(44.dp),
                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Button(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun LoadingStateGlass(message: String = "Loading...") {
    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.5.dp)
            Text(message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun ErrorBannerGlass(
    message: String,
    onDismiss: (() -> Unit)? = null
) {
    val negative = LocalGlassPalette.current.negative
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = negative.copy(alpha = 0.12f),
        contentColor = negative,
        border = BorderStroke(1.dp, negative.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = negative)
                Text(message, style = MaterialTheme.typography.bodyMedium, color = negative)
            }
            if (onDismiss != null) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Dismiss", tint = negative)
                }
            }
        }
    }
}

fun formatTaka(amount: Double): String = "৳${"%.2f".format(amount)}"

private val MONTH_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM")

fun realCurrentMonthKey(): String = YearMonth.now().format(MONTH_FMT)

fun isCurrentMonth(monthKey: String): Boolean = monthKey == realCurrentMonthKey()

fun isPastMonth(monthKey: String): Boolean = runCatching {
    YearMonth.parse(monthKey).isBefore(YearMonth.now())
}.getOrDefault(false)

fun isFutureMonth(monthKey: String): Boolean = runCatching {
    YearMonth.parse(monthKey).isAfter(YearMonth.now())
}.getOrDefault(false)

fun clampToCurrentMonth(monthKey: String): String = runCatching {
    val parsed = YearMonth.parse(monthKey)
    val now = YearMonth.now()
    if (parsed.isAfter(now)) now.format(MONTH_FMT) else parsed.format(MONTH_FMT)
}.getOrDefault(realCurrentMonthKey())

fun shiftMonthKey(monthKey: String, deltaMonths: Long): String {
    return runCatching {
        val shifted = YearMonth.parse(monthKey).plusMonths(deltaMonths)
        val now = YearMonth.now()
        if (shifted.isAfter(now)) now.format(MONTH_FMT) else shifted.format(MONTH_FMT)
    }.getOrDefault(realCurrentMonthKey())
}


private data class TourStep(
    val targetKey: String,
    val icon: ImageVector,
    val titleEn: String,
    val titleBn: String,
    val bodyEn: String,
    val bodyBn: String
)

@Composable
fun SpotlightAppTourOverlay(
    language: AppLanguage,
    isAdmin: Boolean,
    targets: Map<String, Rect>,
    onFinish: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val steps = remember(isAdmin) {
        listOf(
            TourStep(
                "home_metrics", Icons.Outlined.Analytics,
                if (isAdmin) "1. Admin Home Overview (6 Boxes)" else "1. Your Home Overview (4 Boxes)",
                if (isAdmin) "১. হোমপেজের ৬টি বক্স (Admin)" else "১. আপনার হোমপেজের ৪টি বক্স (Member)",
                if (isAdmin)
                    "1) Members: active count. 2) Today's Meals: today + ∑ month total. 3) Meal Rate: Month-End + total market. 4) Other Expenses. 5) Paid: cash collected. 6) Due: remaining balance."
                else
                    "1) My Meals: your meals this month. 2) Monthly Bill: your total charges. 3) Paid: your cash + personal market credits. 4) Balance: amount due or refundable.",
                if (isAdmin)
                    "• মেম্বার: মোট সদস্য।\n• আজকের মিল: আজকের মিল ও নিচে ∑ পুরো মাসের মোট মিল।\n• মিল রেট: মাসের শেষে নির্ধারিত হবে ও নিচে মোট বাজার খরচ।\n• অন্যান্য খরচ: গ্যাস/ভাড়া বাদে অতিরিক্ত খরচ।\n• জমা: মেম্বারদের মোট নগদ জমা।\n• বকেয়া: মেসের মোট বাকি পাওনা।"
                else
                    "• আমার মিল: চলতি মাসে আপনার খাওয়া মোট মিল।\n• মাসিক বিল: আপনার মোট চার্জ।\n• জমা: আপনার নগদ জমা + নিজের পকেট থেকে করা বাজার ক্রেডিট।\n• বকেয়া: আপনার বাকি বা ফেরত পাওনা।"
            ),
            TourStep(
                "tour_month", Icons.Outlined.CalendarMonth,
                "2. Current Month Rule", "২. চলতি মাসের নিয়ম",
                "Only the real-time current month can be edited. Past months are read-only archives and future months stay locked.",
                "শুধুমাত্র চলতি মাস এডিট করা যাবে। বিগত মাসগুলো শুধু রেকর্ড দেখার জন্য এবং ভবিষ্যতের মাস লক থাকবে।"
            ),
            TourStep(
                "nav_attendance", Icons.Outlined.Restaurant,
                "2. Meals & Off Requests", "২. প্রতিদিনের মিল ও রিকোয়েস্ট",
                "Breakfast = 0.5, Lunch = 1.0, Dinner = 0.5. Admin marks Present in one tap; members send Meal Off requests for approval.",
                "সকাল ০.৫, দুপুর ১.০, রাত ০.৫ মিল। অ্যাডমিন এক ট্যাপে সবাইকে অন করবেন, মেম্বাররা মিল অফ রিকোয়েস্ট পাঠাতে পারবেন।"
            ),
            TourStep(
                "nav_market", Icons.Outlined.ShoppingBasket,
                "3. Market & Auto Credit", "৩. বাজার ও অটো পেমেন্ট ক্রেডিট",
                "Choose Mess Fund if bought from collected cash, or pick a Member name if paid from their own pocket (auto-credited in Payments).",
                "জমা ফান্ড থেকে বাজার করলে Mess Fund দিন, আর কেউ নিজের পকেট থেকে কিনলে তার নাম সিলেক্ট করুন (Payments-এ অটো ক্রেডিট হবে)।"
            ),
            TourStep(
                "qa_expenses", Icons.Outlined.ReceiptLong,
                "4. Gas, Rent & Other Bills", "৪. গ্যাস, ভাড়া ও অন্যান্য খরচ",
                "Set monthly Gas (default ৳500), member Rent, and shared Wi-Fi or Utility bills from here.",
                "এখান থেকে প্রতি মাসের গ্যাস বিল (ডিফল্ট ৳৫০০), রুম ভাড়া এবং বুয়া/ওয়াইফাই বিল সেট করতে পারবেন।"
            ),
            TourStep(
                "nav_bills", Icons.Outlined.Receipt,
                "5. Monthly Bills & Close", "৫. মাসিক বিল ও মাস ক্লোজ",
                "See itemized Bills (Meals + Gas + Rent + Other − Credits) and close the month when settled.",
                "প্রতি মেম্বারের পরিষ্কার হিসাব দেখুন এবং মাস শেষে এখান থেকেই Close Month করে হিসাব লক করুন।"
            ),
            TourStep(
                "nav_messages", Icons.Outlined.Chat,
                "6. Private Chat", "৬. প্রাইভেট চ্যাট",
                "Message the current Mess Admin privately with live read receipts (✓✓). Long-press any message for Copy/Edit/Delete.",
                "বর্তমান মেস অ্যাডমিনের সাথে প্রাইভেট চ্যাট করুন—মেসেজ পড়া হলে সাথে সাথে ✓✓ দেখাবে। লং-প্রেস করলে Copy/Edit/Delete পাবেন।"
            ),
            TourStep(
                "tour_settings", Icons.Outlined.Settings,
                "7. Settings & Admin Handover", "৭. সেটিংস ও অ্যাডমিন হ্যান্ডওভার",
                "Switch language/theme, manage notifications, or transfer Admin role safely to another member.",
                "ভাষা/থিম বদলানো, নোটিফিকেশন ও অন্য মেম্বারকে Admin দায়িত্ব দেওয়ার অপশন এখানে পাবেন।"
            )
        )
    }

    var idx by remember { mutableIntStateOf(0) }
    val step = steps[idx]
    val targetRect = targets[step.targetKey]
    val primaryColor = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val padPx = with(density) { 8.dp.toPx() }
    val cornerPx = with(density) { 16.dp.toPx() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
        ) {
            drawRect(Color.Black.copy(alpha = 0.74f))
            if (targetRect != null && !targetRect.isEmpty) {
                val left = (targetRect.left - padPx).coerceAtLeast(0f)
                val top = (targetRect.top - padPx).coerceAtLeast(0f)
                val w = targetRect.width + padPx * 2
                val h = targetRect.height + padPx * 2
                drawRoundRect(
                    color = Color.Transparent,
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    blendMode = BlendMode.Clear
                )
                drawRoundRect(
                    color = primaryColor,
                    topLeft = Offset(left, top),
                    size = Size(w, h),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        val placeAbove = targetRect != null && targetRect.top > screenHeightPx * 0.52f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            val cardModifier = if (targetRect == null) {
                Modifier.align(Alignment.Center).fillMaxWidth()
            } else if (placeAbove) {
                val bottomPadDp = with(density) { (screenHeightPx - targetRect.top + 22.dp.toPx()).coerceAtLeast(16f).toDp() }
                Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPadDp).fillMaxWidth()
            } else {
                val topPadDp = with(density) { (targetRect.bottom + 18.dp.toPx()).coerceAtLeast(16f).toDp() }
                Modifier.align(Alignment.TopCenter).padding(top = topPadDp).fillMaxWidth()
            }

            LiquidGlassCard(elevated = true, modifier = cardModifier) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(step.icon, contentDescription = null, tint = primaryColor, modifier = Modifier.size(22.dp))
                        Text(if (isBn) step.titleBn else step.titleEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("${idx + 1}/${steps.size}", style = MaterialTheme.typography.labelMedium, color = primaryColor, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(if (isBn) step.bodyBn else step.bodyEn, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row {
                        TextButton(onClick = onFinish) {
                            Text(if (isBn) "বাদ দিন" else "Skip")
                        }
                        if (idx > 0) {
                            TextButton(onClick = { idx-- }) {
                                Text(if (isBn) "পিছনে" else "Back")
                            }
                        }
                    }
                    Button(onClick = { if (idx < steps.lastIndex) idx++ else onFinish() }) {
                        Text(
                            if (idx < steps.lastIndex) (if (isBn) "পরবর্তী" else "Next")
                            else (if (isBn) "বুঝেছি" else "Get Started")
                        )
                    }
                }
            }
        }
    }
}


@Composable
fun GlassModalDialog(
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            LiquidGlassCard(
                elevated = true,
                modifier = Modifier.fillMaxWidth(),
                content = content
            )
        }
    }
}

@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = true,
    enabled: Boolean = true
) {
    val glass = LocalGlassPalette.current
    val bg = if (primary) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 0.22f else 0.08f)
    } else {
        glass.glassSurfaceElevated.copy(alpha = if (enabled) 0.85f else 0.45f)
    }
    val borderColor = if (primary) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 0.55f else 0.2f)
    } else {
        glass.glassBorderTop
    }
    val textColor = if (primary) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.45f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.45f)
    }

    Surface(
        onClick = { if (enabled) onClick() },
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier.height(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1
            )
        }
    }
}
