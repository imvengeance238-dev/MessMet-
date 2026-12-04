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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.messmate.ai.data.sync.SyncStatusSummary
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
