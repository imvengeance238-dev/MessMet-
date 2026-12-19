package com.messmate.ai.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import com.messmate.ai.domain.model.RefreshThemeMode
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import androidx.compose.runtime.currentCompositeKeyHash
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberCoroutineScope
import kotlin.math.abs
import kotlin.math.tanh
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.messmate.ai.BuildConfig
import com.messmate.ai.data.sync.SyncStatusSummary
import com.messmate.ai.data.update.AppUpdateInfo
import com.messmate.ai.data.update.UpdateDownloadState
import com.messmate.ai.domain.model.AppLanguage
import com.messmate.ai.domain.model.SyncState
import com.messmate.ai.ui.theme.LocalGlassPalette
import com.messmate.ai.ui.theme.GlassPalette
import android.content.Context
import com.messmate.ai.ui.theme.LocalReducedMotion
import com.messmate.ai.ui.theme.LocalStrings
import java.time.YearMonth
import java.time.format.DateTimeFormatter


object LiquidGlassIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        LiquidGlassIndicationNode(interactionSource)

    override fun hashCode(): Int = -1
    override fun equals(other: Any?): Boolean = other === this
}

private class LiquidGlassIndicationNode(
    private val interactionSource: InteractionSource
) : Modifier.Node(), DrawModifierNode {
    private var pressOffset by mutableStateOf(Offset.Unspecified)
    private val animProgress = Animatable(0f)

    override fun onAttach() {
        coroutineScope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is PressInteraction.Press -> {
                        pressOffset = interaction.pressPosition
                        launch {
                            animProgress.snapTo(0.2f)
                            animProgress.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 380f))
                        }
                    }
                    is PressInteraction.Release, is PressInteraction.Cancel -> {
                        launch {
                            animProgress.animateTo(0f, tween(240))
                        }
                    }
                }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        drawContent()
        val p = animProgress.value
        if (p > 0.01f) {
            val tapCenter = if (pressOffset.isSpecified) pressOffset else center
            val radius = size.maxDimension.coerceAtLeast(48f) * (0.42f + 0.78f * p)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f * p),
                        Color(0xFF2DD4BF).copy(alpha = 0.16f * p),
                        Color.Transparent
                    ),
                    center = tapCenter,
                    radius = radius
                )
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.30f * (1f - p * 0.45f) * p),
                radius = size.minDimension.coerceAtLeast(24f) * (0.22f + 0.68f * p),
                center = tapCenter,
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
    }
}


fun Modifier.elasticLiquidTouch(
    enabled: Boolean = true,
    maxDragDp: Float = 6.5f,
    cancelOnScroll: Boolean = true
): Modifier = composed {
    if (!enabled || LocalReducedMotion.current) return@composed this
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val touchSlop = androidx.compose.ui.platform.LocalViewConfiguration.current.touchSlop
    val maxPxX = with(density) { maxDragDp.dp.toPx() }
    val maxPxY = with(density) { (maxDragDp * 0.85f).dp.toPx() }
    var sizePx by remember { mutableStateOf(IntSize.Zero) }
    var isPressed by remember { mutableStateOf(false) }
    var dragX by remember { mutableFloatStateOf(0f) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var targetScaleX by remember { mutableFloatStateOf(1f) }
    var targetScaleY by remember { mutableFloatStateOf(1f) }
    var targetRot by remember { mutableFloatStateOf(0f) }
    var pivotX by remember { mutableFloatStateOf(0.5f) }
    var pivotY by remember { mutableFloatStateOf(0.5f) }

    val animX by animateFloatAsState(dragX, if (isPressed) spring(stiffness = 2400f) else spring(dampingRatio = 0.72f, stiffness = 480f), label = "elX")
    val animY by animateFloatAsState(dragY, if (isPressed) spring(stiffness = 2400f) else spring(dampingRatio = 0.72f, stiffness = 480f), label = "elY")
    val animSX by animateFloatAsState(targetScaleX, if (isPressed) spring(stiffness = 2200f) else spring(dampingRatio = 0.68f, stiffness = 460f), label = "elSX")
    val animSY by animateFloatAsState(targetScaleY, if (isPressed) spring(stiffness = 2200f) else spring(dampingRatio = 0.68f, stiffness = 460f), label = "elSY")
    val animRot by animateFloatAsState(targetRot, if (isPressed) spring(stiffness = 2400f) else spring(dampingRatio = 0.74f, stiffness = 500f), label = "elRot")

    this
        .onSizeChanged { sizePx = it }
        .pointerInput(enabled, cancelOnScroll, touchSlop, maxPxX, maxPxY) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val downTime = System.currentTimeMillis()
                val w = sizePx.width.coerceAtLeast(1).toFloat()
                val h = sizePx.height.coerceAtLeast(1).toFloat()
                val tapNx = ((down.position.x / w) * 2f - 1f).coerceIn(-1f, 1f)
                val tapNy = ((down.position.y / h) * 2f - 1f).coerceIn(-1f, 1f)
                pivotX = (0.5f + tapNx * 0.34f).coerceIn(0.15f, 0.85f)
                pivotY = (0.5f + tapNy * 0.34f).coerceIn(0.15f, 0.85f)

                isPressed = true
                // Corner-aware flatten/squish ("লেপ্টে যাওয়া") even on a quick tap
                targetScaleX = 1.028f - abs(tapNx) * 0.014f
                targetScaleY = 0.955f - abs(tapNy) * 0.015f
                dragX = tapNx * 1.4f
                dragY = tapNy * 1.4f + 1.0f
                targetRot = tapNx * 0.9f

                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
                    if (change == null || !change.pressed || event.type == PointerEventType.Release || event.type == PointerEventType.Exit) {
                        val elapsed = System.currentTimeMillis() - downTime
                        if (elapsed < 95L) {
                            scope.launch {
                                delay(95L - elapsed)
                                isPressed = false
                                dragX = 0f
                                dragY = 0f
                                targetScaleX = 1f
                                targetScaleY = 1f
                                targetRot = 0f
                            }
                        } else {
                            isPressed = false
                            dragX = 0f
                            dragY = 0f
                            targetScaleX = 1f
                            targetScaleY = 1f
                            targetRot = 0f
                        }
                        break
                    }
                    val delta = change.position - down.position
                    if (cancelOnScroll && delta.getDistance() > touchSlop * 2.8f) {
                        isPressed = false
                        dragX = 0f
                        dragY = 0f
                        targetScaleX = 1f
                        targetScaleY = 1f
                        targetRot = 0f
                        break
                    }
                    val tx = (maxPxX * tanh((delta.x / (maxPxX * 1.45f)).toDouble())).toFloat()
                    val ty = (maxPxY * tanh((delta.y / (maxPxY * 1.45f)).toDouble())).toFloat()
                    val nx = (tx / maxPxX).coerceIn(-1f, 1f)
                    val ny = (ty / maxPxY).coerceIn(-1f, 1f)
                    dragX = tx
                    dragY = ty
                    targetScaleX = 1.015f + abs(nx) * 0.045f - abs(ny) * 0.015f
                    targetScaleY = 0.965f + abs(ny) * 0.045f - abs(nx) * 0.012f
                    targetRot = (nx * 1.0f) + (tapNx * 0.5f)
                }
            }
        }
        .graphicsLayer {
            transformOrigin = TransformOrigin(pivotX, pivotY)
            translationX = animX
            translationY = animY
            scaleX = animSX
            scaleY = animSY
            rotationZ = animRot
        }
}

enum class GlassLookPreset(
    val titleEn: String,
    val titleBn: String,
    val subtitleEn: String,
    val subtitleBn: String,
    val swatchBg: Color,
    val swatchGlass: Color,
    val swatchBorder: Color,
    val cardCornerDp: Float,
    val borderWidthDp: Float,
    val showTopSheen: Boolean,
    val cardPaddingV: Float,
    val navCornerDp: Float
) {
    IOS_LIQUID_GLASS(
        titleEn = "Liquid Glass Pro",
        titleBn = "লিকুইড গ্লাস প্রো",
        subtitleEn = "Dark smoked glass • 26dp soft curves • Crisp specular rim",
        subtitleBn = "ডার্ক স্মোকড গ্লাস • ২৬dp সফট কার্ভ • ক্রিস্প স্পেকুলার রিম",
        swatchBg = Color(0xFF0B0E14),
        swatchGlass = Color(0xFF1A202D),
        swatchBorder = Color(0xFF475569),
        cardCornerDp = 26f,
        borderWidthDp = 1.0f,
        showTopSheen = true,
        cardPaddingV = 16f,
        navCornerDp = 32f
    ),
    LINEAR_MINIMAL(
        titleEn = "Linear Matte",
        titleBn = "লিনিয়ার ম্যাট",
        subtitleEn = "Sharp 14dp architectural cards • Flat matte • Ultra clean",
        subtitleBn = "শার্প ১৪dp কার্ড • ফ্ল্যাট ম্যাট • ক্লিন এডিটোরিয়াল লুক",
        swatchBg = Color(0xFF0C0C0E),
        swatchGlass = Color(0xFF18181D),
        swatchBorder = Color(0xFF2E2E38),
        cardCornerDp = 14f,
        borderWidthDp = 0.8f,
        showTopSheen = false,
        cardPaddingV = 14f,
        navCornerDp = 18f
    ),
    BENTO_OLED(
        titleEn = "Bento OLED",
        titleBn = "বেন্টো OLED",
        subtitleEn = "Pitch-black AMOLED • Bold 24dp bento tiles • Max contrast",
        subtitleBn = "পিওর ব্ল্যাক AMOLED • ২৪dp বেন্টো টাইল • হাই কন্ট্রাস্ট",
        swatchBg = Color(0xFF000000),
        swatchGlass = Color(0xFF131317),
        swatchBorder = Color(0xFF2B2B33),
        cardCornerDp = 24f,
        borderWidthDp = 1.1f,
        showTopSheen = true,
        cardPaddingV = 17f,
        navCornerDp = 28f
    ),
    ESPRESSO_EDITORIAL(
        titleEn = "Warm Espresso",
        titleBn = "ওয়ার্ম এসপ্রেসো",
        subtitleEn = "Warm stone dark • 18dp refined cards • Subtle bronze rim",
        subtitleBn = "ওয়ার্ম স্টোন ডার্ক • ১৮dp কার্ড • সফট ব্রোঞ্জ রিম",
        swatchBg = Color(0xFF12100E),
        swatchGlass = Color(0xFF1E1A17),
        swatchBorder = Color(0xFF423930),
        cardCornerDp = 18f,
        borderWidthDp = 0.9f,
        showTopSheen = true,
        cardPaddingV = 15f,
        navCornerDp = 24f
    ),
    CLASSIC_NEON(
        titleEn = "Classic Original",
        titleBn = "ক্লাসিক (আগের ডিজাইন)",
        subtitleEn = "Original neon glow design preserved for rollback",
        subtitleBn = "আগের নিওন গ্লো ডিজাইন (নিরাপদ ব্যাকআপ অপশন)",
        swatchBg = Color(0xFF0A1D24),
        swatchGlass = Color(0xFF152932),
        swatchBorder = Color(0xFF2DD4BF),
        cardCornerDp = 20f,
        borderWidthDp = 1.0f,
        showTopSheen = true,
        cardPaddingV = 15f,
        navCornerDp = 30f
    )
}

object GlassLookStore {
    private const val PREFS_NAME = "messmate_glass_look"
    private const val KEY_PRESET = "active_preset"

    var currentPreset by mutableStateOf(GlassLookPreset.IOS_LIQUID_GLASS)
        private set

    private var loaded = false

    fun load(context: Context) {
        if (loaded) return
        loaded = true
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_PRESET, GlassLookPreset.IOS_LIQUID_GLASS.name)
        currentPreset = GlassLookPreset.entries.firstOrNull { it.name == raw }
            ?: GlassLookPreset.IOS_LIQUID_GLASS
    }

    fun set(context: Context, preset: GlassLookPreset) {
        currentPreset = preset
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PRESET, preset.name)
            .apply()
    }
}

// IMPORTANT: Always use DARK RGB base colors for glassSurface & glassSurfaceElevated!
// Components like bottom nav & floating pills call .copy(alpha = 0.90f), so using
// semi-transparent WHITE RGB would turn the navbar solid white in dark mode!
fun applyGlassLookPreset(base: GlassPalette, preset: GlassLookPreset): GlassPalette {
    if (preset == GlassLookPreset.CLASSIC_NEON) return base
    val isDark = base.backdropTop.red < 0.5f && base.backdropTop.green < 0.5f && base.backdropTop.blue < 0.5f
    if (!isDark) return base
    return when (preset) {
        GlassLookPreset.IOS_LIQUID_GLASS -> base.copy(
            backdropTop = Color(0xFF0B0E14),
            backdropBottom = Color(0xFF090C11),
            glassSurface = Color(0xC2151B26),
            glassSurfaceElevated = Color(0xDB1C2432),
            glassBorderTop = Color(0x52C7D2FE),
            glassBorderBottom = Color(0x1E64748B)
        )
        GlassLookPreset.LINEAR_MINIMAL -> base.copy(
            backdropTop = Color(0xFF0C0C0E),
            backdropBottom = Color(0xFF0C0C0E),
            glassSurface = Color(0xFF151519),
            glassSurfaceElevated = Color(0xFF1C1C22),
            glassBorderTop = Color(0xFF2D2D36),
            glassBorderBottom = Color(0xFF22222A)
        )
        GlassLookPreset.BENTO_OLED -> base.copy(
            backdropTop = Color(0xFF000000),
            backdropBottom = Color(0xFF000000),
            glassSurface = Color(0xEB101014),
            glassSurfaceElevated = Color(0xF518181E),
            glassBorderTop = Color(0x40E2E8F0),
            glassBorderBottom = Color(0x2233333D)
        )
        GlassLookPreset.ESPRESSO_EDITORIAL -> base.copy(
            backdropTop = Color(0xFF12100E),
            backdropBottom = Color(0xFF100E0C),
            glassSurface = Color(0xEB1B1714),
            glassSurfaceElevated = Color(0xF5241F1B),
            glassBorderTop = Color(0x4AD6C5B3),
            glassBorderBottom = Color(0x244A3F35)
        )
        GlassLookPreset.CLASSIC_NEON -> base
    }
}

@Composable
fun LiquidGlassBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val onBg = MaterialTheme.colorScheme.onBackground
    val activePreset = GlassLookStore.currentPreset
    val isDark = glass.backdropTop.red < 0.5f && glass.backdropTop.green < 0.5f && glass.backdropTop.blue < 0.5f

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(
                when (activePreset) {
                    GlassLookPreset.CLASSIC_NEON -> Modifier
                        .background(
                            Brush.verticalGradient(colors = listOf(glass.backdropTop, glass.backdropBottom))
                        )
                        .background(
                            Brush.radialGradient(
                                colors = listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f), Color.Transparent),
                                radius = 900f
                            )
                        )
                    GlassLookPreset.IOS_LIQUID_GLASS -> Modifier.background(
                        Brush.verticalGradient(colors = listOf(glass.backdropTop, glass.backdropBottom))
                    )
                    GlassLookPreset.ESPRESSO_EDITORIAL -> Modifier.background(
                        Brush.verticalGradient(colors = listOf(glass.backdropTop, glass.backdropBottom))
                    )
                    else -> Modifier.background(glass.backdropTop)
                }
            )
    ) {
        if (activePreset == GlassLookPreset.CLASSIC_NEON) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 40.dp, y = (-30).dp)
                    .size(220.dp)
                    .background(
                        Brush.radialGradient(listOf(Color(0xFF2DD4BF).copy(alpha = 0.16f), Color.Transparent)),
                        CircleShape
                    )
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-50).dp, y = 40.dp)
                    .size(240.dp)
                    .background(
                        Brush.radialGradient(listOf(Color(0xFF38BDF8).copy(alpha = 0.14f), Color.Transparent)),
                        CircleShape
                    )
            )
        } else if (isDark && activePreset == GlassLookPreset.IOS_LIQUID_GLASS) {
            // Subtle cool studio luminance at top so dark smoked glass actually refracts depth (zero neon!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF334155).copy(alpha = 0.16f), Color.Transparent)
                        )
                    )
            )
        } else if (isDark && activePreset == GlassLookPreset.ESPRESSO_EDITORIAL) {
            // Gentle warm top ambient light (no neon)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF78634B).copy(alpha = 0.11f), Color.Transparent)
                        )
                    )
            )
        }
        CompositionLocalProvider(LocalContentColor provides onBg) {
            Box(modifier = Modifier.fillMaxSize(), content = content)
        }
    }
}

val LocalAnimatedCardKeys = staticCompositionLocalOf<MutableSet<Int>?> { null }

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    elevated: Boolean = false,
    animateSize: Boolean = false,
    animateEntrance: Boolean = true,
    elasticTouch: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val glass = LocalGlassPalette.current
    val reducedMotion = LocalReducedMotion.current
    val haptic = LocalHapticFeedback.current
    val activePreset = GlassLookStore.currentPreset
    val shape = RoundedCornerShape(activePreset.cardCornerDp.dp)
    val bgColor = if (elevated) glass.glassSurfaceElevated else glass.glassSurface
    val accentCol = MaterialTheme.colorScheme.primary
    val borderBrush = when (activePreset) {
        GlassLookPreset.LINEAR_MINIMAL -> Brush.verticalGradient(
            colors = listOf(glass.glassBorderTop, glass.glassBorderBottom)
        )
        GlassLookPreset.BENTO_OLED -> Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to glass.glassBorderTop.copy(alpha = if (elevated) 0.90f else 0.72f),
                1.0f to glass.glassBorderBottom
            )
        )
        else -> Brush.verticalGradient(
            colorStops = if (elevated) arrayOf(
                0.0f to glass.glassBorderTop.copy(alpha = 0.95f),
                0.4f to accentCol.copy(alpha = if (activePreset == GlassLookPreset.CLASSIC_NEON) 0.30f else 0.16f),
                1.0f to glass.glassBorderBottom.copy(alpha = 0.75f)
            ) else arrayOf(
                0.0f to glass.glassBorderTop.copy(alpha = 0.85f),
                0.5f to glass.glassBorderTop.copy(alpha = 0.28f),
                1.0f to glass.glassBorderBottom.copy(alpha = 0.65f)
            )
        )
    }

    val enterAnim = remember(animateEntrance, reducedMotion) {
        Animatable(if (!animateEntrance || reducedMotion) 1f else 0f)
    }
    LaunchedEffect(animateEntrance, reducedMotion) {
        if (animateEntrance && !reducedMotion && enterAnim.value < 1f) {
            enterAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 260,
                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                )
            )
        }
    }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed && !reducedMotion) 0.976f else 1f,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
        label = "cardGlassPress"
    )
    val baseScale = if (onClick != null) pressScale else 1f
    val animatedModifier = if (reducedMotion || !animateSize) {
        modifier
    } else {
        modifier.animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
    }

    Surface(
        modifier = animatedModifier
            .elasticLiquidTouch(enabled = onClick != null && elasticTouch, maxDragDp = 5.5f)
            .graphicsLayer {
                clip = true
                this.shape = shape
                val p = enterAnim.value
                val sc = baseScale * (0.972f + 0.028f * p)
                scaleX = sc
                scaleY = sc
                translationY = (1f - p) * 18f
                alpha = 0.72f + 0.28f * p
            }
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = LiquidGlassIndication,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClick()
                        }
                    )
                } else Modifier
            ),
        shape = shape,
        color = bgColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(activePreset.borderWidthDp.dp, borderBrush),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box {
            if (activePreset.showTopSheen) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (elevated) 0.28f else 0.14f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = activePreset.cardPaddingV.dp),
                content = content
            )
        }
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
    isMorphingRefreshing: Boolean = false,
    onSyncClick: () -> Unit
) {
    val glass = LocalGlassPalette.current
    val s = LocalStrings.current
    val (label, color, icon) = when {
        isMorphingRefreshing -> Triple("সিঙ্ক হচ্ছে...", MaterialTheme.colorScheme.primary, Icons.Outlined.Sync)
        syncStatus.pendingCount > 0 -> Triple("${syncStatus.pendingCount} ${s.pendingSync}", glass.warning, Icons.Outlined.CloudUpload)
        syncStatus.state == SyncState.ERROR -> Triple(s.syncRetry, glass.negative, Icons.Outlined.CloudOff)
        else -> Triple(s.synced, glass.positive, Icons.Outlined.CloudDone)
    }

    val morphPulse = if (isMorphingRefreshing) {
        val inf = rememberInfiniteTransition(label = "header_morph")
        val sc by inf.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.07f,
            animationSpec = infiniteRepeatable(tween(520, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "morph_sc"
        )
        sc
    } else 1f

    val morphRot = if (isMorphingRefreshing) {
        val inf = rememberInfiniteTransition(label = "header_rot")
        val rot by inf.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
            label = "morph_rot"
        )
        rot
    } else 0f

    Surface(
        onClick = onSyncClick,
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = if (isMorphingRefreshing) 0.26f else 0.12f),
        contentColor = color,
        border = BorderStroke(
            width = if (isMorphingRefreshing) 1.5.dp else 1.dp,
            color = color.copy(alpha = if (isMorphingRefreshing) 0.85f else 0.32f)
        ),
        modifier = Modifier
            .animateContentSize(spring(dampingRatio = 0.6f, stiffness = 420f))
            .graphicsLayer {
                scaleX = morphPulse
                scaleY = morphPulse
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = if (isMorphingRefreshing) 13.dp else 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier
                    .size(14.dp)
                    .graphicsLayer { rotationZ = morphRot }
            )
            Text(label, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1)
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
    val route: String,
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
    onStepChanged: (route: String, targetKey: String) -> Unit = { _, _ -> },
    onFinish: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val steps = remember(isAdmin) {
        val metricSteps = if (isAdmin) {
            listOf(
                TourStep(
                    "metric_members", "dashboard", Icons.Outlined.Groups,
                    "1. Total Members", "১. মেম্বার (Members)",
                    "Shows total active mess members. Tap Members in shortcuts to add, approve, or view member profiles.",
                    "মেসে মোট কতজন অ্যাক্টিভ মেম্বার আছেন তা দেখায়। নতুন মেম্বার অ্যাপ্রুভ বা তালিকা দেখতে মেম্বার শর্টকাটে যান।"
                ),
                TourStep(
                    "metric_today_meals", "dashboard", Icons.Outlined.Restaurant,
                    "2. Today's Meals", "২. আজকের মিল (Today's Meals)",
                    "Top number is today's total meals. Below it, ∑ shows the entire month's total weighted meals.",
                    "উপরের সংখ্যাটি আজকের মোট মিল। আর নিচে ∑ চিহ্ন দিয়ে পুরো চলতি মাসের মোট ওয়েটেড মিল দেখা যায়।"
                ),
                TourStep(
                    "metric_meal_rate", "dashboard", Icons.Outlined.Calculate,
                    "3. Meal Rate & Market", "৩. মিল রেট ও বাজার খরচ",
                    "Shows 'Month-End' while the month is open (reveals final rate after Close Month or Preview). Bottom figure is total Market Expense.",
                    "মাস চলমান থাকলে 'Month-End' দেখাবে (মাস শেষে বা প্রিভিউ করলে আসল রেট দেখাবে)। নিচের সংখ্যাটি মোট বাজার খরচ।"
                ),
                TourStep(
                    "metric_other_expenses", "dashboard", Icons.Outlined.ReceiptLong,
                    "4. Other Expenses", "৪. অন্যান্য খরচ",
                    "Tracks shared or individual non-market bills like Gas, House Rent, Cook, and Wi-Fi.",
                    "বাজার ছাড়া গ্যাস, রুম ভাড়া, বুয়া বা ওয়াইফাই বিলসহ সব অতিরিক্ত খরচ এখানে যোগ হয়।"
                ),
                TourStep(
                    "metric_payments", "dashboard", Icons.Outlined.Payments,
                    "5. Total Paid (Deposits)", "৫. জমা (Payments)",
                    "Total cash collected from members plus automatic Market Credits for items members bought from their own pocket.",
                    "মেম্বারদের নগদ জমা এবং নিজের পকেট থেকে বাজার করলে তার অটো ক্রেডিট মিলিয়ে মোট জমা।"
                ),
                TourStep(
                    "metric_outstanding", "dashboard", Icons.Outlined.AccountBalanceWallet,
                    "6. Outstanding Balance", "৬. বকেয়া (Outstanding)",
                    "Shows total remaining dues across the mess (and pending Meal Off requests count if any).",
                    "মেসের মোট বাকি পাওনা দেখায়; কোনো মিল অফ রিকোয়েস্ট পেন্ডিং থাকলে সেটিও নিচে দেখাবে।"
                )
            )
        } else {
            listOf(
                TourStep(
                    "metric_my_meals", "dashboard", Icons.Outlined.Restaurant,
                    "1. My Meals", "১. আমার মিল",
                    "Your total weighted meals this month (Breakfast 0.5, Lunch 1.0, Dinner 0.5) and current meal rate.",
                    "চলতি মাসে আপনার খাওয়া মোট মিল (সকাল ০.৫, দুপুর ১.০, রাত ০.৫) এবং মিল রেট এখানে দেখবেন।"
                ),
                TourStep(
                    "metric_my_bill", "dashboard", Icons.Outlined.Receipt,
                    "2. Monthly Bill", "২. মাসিক বিল",
                    "Your total bill combining Meal Cost + Gas + Rent + Other shared expenses.",
                    "আপনার মিল খরচ + গ্যাস + ভাড়া + অন্যান্য চার্জ মিলিয়ে মোট মাসিক বিল।"
                ),
                TourStep(
                    "metric_my_payments", "dashboard", Icons.Outlined.Payments,
                    "3. My Paid Amount", "৩. আমার জমা",
                    "Your total cash payments plus any Market Credits from groceries you bought from your own pocket.",
                    "আপনার দেওয়া নগদ টাকা এবং নিজের পকেট থেকে করা বাজারের অটো ক্রেডিটের মোট হিসাব।"
                ),
                TourStep(
                    "metric_my_due", "dashboard", Icons.Outlined.AccountBalanceWallet,
                    "4. Remaining Balance", "৪. বাকি / ফেরত",
                    "Total Bill minus Paid Amount. Shows what you still owe or will get refunded at month-end.",
                    "মোট বিল থেকে জমা বাদ দিলে আর কত টাকা দিতে হবে বা মাস শেষে ফেরত পাবেন তা দেখায়।"
                )
            )
        }
        val baseNum = metricSteps.size
        metricSteps + listOf(
            TourStep(
                "tour_month", "dashboard", Icons.Outlined.CalendarMonth,
                "${baseNum + 1}. Current Month Rule", "${baseNum + 1}. চলতি মাসের নিয়ম",
                "Only the real-time current month can be edited. Past months are read-only archives and future months stay locked.",
                "শুধুমাত্র চলতি মাস এডিট করা যাবে। বিগত মাসগুলো শুধু রেকর্ড দেখার জন্য এবং ভবিষ্যতের মাস লক থাকবে।"
            ),
            TourStep(
                "tour_live_balance", "dashboard", Icons.Outlined.AccountBalanceWallet,
                "${baseNum + 2}. Live Balance & Requests", "${baseNum + 2}. চলতি ব্যালেন্স ও রিকোয়েস্ট",
                "Track your live Paid + Market Credit vs. Est. Bill right on Home, plus 1-tap Meal Request (with Cutoff warning) or Admin approval.",
                "হোমেই আপনার মোট জমা (ক্যাশ+বাজার) বনাম সম্ভাব্য বিল দেখুন, সাথে কাট-অফ টাইমসহ ১-ট্যাপ মিল রিকোয়েস্ট ও অ্যাপ্রুভাল।"
            ),
            TourStep(
                "tour_bazar_roster", "dashboard", Icons.Outlined.ShoppingCart,
                "${baseNum + 3}. Bazar Duty Roster", "${baseNum + 3}. বাজারের পালা ও রিমাইন্ডার",
                "See whose turn it is for Bazar today and tomorrow, and send a 1-tap reminder directly in chat.",
                "আজ ও আগামীকাল কার বাজারের পালা তা এখানে দেখায় এবং এক ট্যাপে তাকে রিমাইন্ডার পাঠানো যায়।"
            ),
            TourStep(
                "qa_expenses", "dashboard", Icons.Outlined.ReceiptLong,
                "${baseNum + 4}. Gas, Rent & Other Bills", "${baseNum + 4}. গ্যাস, ভাড়া ও অন্যান্য খরচ",
                "Set monthly Gas (default ৳500), member Rent, and shared Wi-Fi or Utility bills from here.",
                "এখান থেকে প্রতি মাসের গ্যাস বিল (ডিফল্ট ৳৫০০), রুম ভাড়া এবং বুয়া/ওয়াইফাই বিল সেট করতে পারবেন।"
            ),
            TourStep(
                "nav_attendance", "attendance", Icons.Outlined.Restaurant,
                "${baseNum + 5}. Meals, Cutoff & +Guest", "${baseNum + 5}. মিল, কাট-অফ ও +গেস্ট",
                "Breakfast 0.5, Lunch 1.0, Dinner 0.5. Admin can copy yesterday's meals or add +Guest meals (counted at normal meal rate).",
                "সকাল ০.৫, দুপুর ১.০, রাত ০.৫। অ্যাডমিন গতকালের মিল কপি করতে ও +গেস্ট যোগ করতে পারবেন (সাধারণ মিল রেটেই হিসাব হবে)।"
            ),
            TourStep(
                "nav_market", "market", Icons.Outlined.ShoppingBasket,
                "${baseNum + 6}. Market & Auto Credit", "${baseNum + 6}. বাজার ও অটো পেমেন্ট ক্রেডিট",
                "Choose Mess Fund if bought from collected cash, or pick a Member name if paid from their own pocket (auto-credited in Payments).",
                "জমা ফান্ড থেকে বাজার করলে Mess Fund দিন, আর কেউ নিজের পকেট থেকে কিনলে তার নাম সিলেক্ট করুন (Payments-এ অটো ক্রেডিট হবে)।"
            ),
            TourStep(
                "nav_bills", "bills", Icons.Outlined.Receipt,
                "${baseNum + 7}. Bills, bKash Copy & Receipt", "${baseNum + 7}. বিল, বিকাশ কপি ও রসিদ কার্ড",
                "Copy Admin's bKash/Nagad number in 1 tap, share a visual PNG Receipt Card, and Close Month when settled.",
                "১-ট্যাপে অ্যাডমিনের বিকাশ/নগদ নম্বর কপি করুন, রসিদ কার্ড (PNG) শেয়ার করুন ও মাস শেষে মাস ক্লোজ করুন।"
            ),
            TourStep(
                "nav_messages", "messages", Icons.Outlined.Chat,
                "${baseNum + 8}. Private Chat", "${baseNum + 8}. প্রাইভেট চ্যাট",
                "Message the current Mess Admin privately with live read receipts (✓✓). Long-press any message for Copy/Edit/Delete.",
                "বর্তমান মেস অ্যাডমিনের সাথে প্রাইভেট চ্যাট করুন—মেসেজ পড়া হলে সাথে সাথে ✓✓ দেখাবে। লং-প্রেস করলে Copy/Edit/Delete পাবেন।"
            ),
            TourStep(
                "tour_settings", "dashboard", Icons.Outlined.Settings,
                "${baseNum + 9}. Settings, Cutoff & Payment", "${baseNum + 9}. সেটিংস, কাট-অফ ও পেমেন্ট নম্বর",
                "Set Meal Cutoff hour, Admin bKash/Nagad number, switch language/theme, or transfer Admin role.",
                "মিল কাট-অফ সময়, অ্যাডমিন বিকাশ/নগদ নম্বর, ভাষা/থিম ও অ্যাডমিন হ্যান্ডওভার এখান থেকে সেট করুন।"
            )
        )
    }

    var idx by remember { mutableIntStateOf(0) }
    val step = steps[idx]

    LaunchedEffect(idx, steps) {
        onStepChanged(step.route, step.targetKey)
    }

    val rawRect = targets[step.targetKey]
    val hasRect = rawRect != null && !rawRect.isEmpty
    val animLeft by animateFloatAsState(
        targetValue = rawRect?.left ?: 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 340f),
        label = "spotLeft"
    )
    val animTop by animateFloatAsState(
        targetValue = rawRect?.top ?: 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 340f),
        label = "spotTop"
    )
    val animWidth by animateFloatAsState(
        targetValue = rawRect?.width ?: 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 340f),
        label = "spotWidth"
    )
    val animHeight by animateFloatAsState(
        targetValue = rawRect?.height ?: 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 340f),
        label = "spotHeight"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val density = LocalDensity.current
    val screenHeightPx = with(density) { LocalConfiguration.current.screenHeightDp.dp.toPx() }
    val padPx = with(density) { 8.dp.toPx() }
    val cornerPx = with(density) { 18.dp.toPx() }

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
            if (hasRect && animWidth > 4f && animHeight > 4f) {
                val left = (animLeft - padPx).coerceAtLeast(0f)
                val top = (animTop - padPx).coerceAtLeast(0f)
                val w = animWidth + padPx * 2
                val h = animHeight + padPx * 2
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
                    style = Stroke(width = 2.5.dp.toPx())
                )
            }
        }

        val placeAbove = hasRect && animTop > screenHeightPx * 0.50f
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 20.dp)
        ) {
            val cardModifier = if (!hasRect) {
                Modifier.align(Alignment.Center).fillMaxWidth()
            } else if (placeAbove) {
                val bottomPadDp = with(density) { (screenHeightPx - animTop + 22.dp.toPx()).coerceIn(16f, screenHeightPx * 0.45f).toDp() }
                Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPadDp).fillMaxWidth()
            } else {
                val topPadDp = with(density) { (animTop + animHeight + 18.dp.toPx()).coerceIn(16f, screenHeightPx * 0.55f).toDp() }
                Modifier.align(Alignment.TopCenter).padding(top = topPadDp).fillMaxWidth()
            }

            LiquidGlassCard(elevated = true, animateSize = true, animateEntrance = false, modifier = cardModifier) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(step.icon, contentDescription = null, tint = primaryColor, modifier = Modifier.size(22.dp))
                        Text(if (isBn) step.titleBn else step.titleEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text("${idx + 1}/${steps.size}", style = MaterialTheme.typography.labelMedium, color = primaryColor, fontWeight = FontWeight.Bold)
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(if (isBn) step.bodyBn else step.bodyEn, style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GlassPillButton(
                            text = if (isBn) "বাদ দিন" else "Skip",
                            onClick = onFinish,
                            primary = false
                        )
                        if (idx > 0) {
                            GlassPillButton(
                                text = if (isBn) "পিছনে" else "Back",
                                onClick = { idx-- },
                                primary = false
                            )
                        }
                    }
                    GlassPillButton(
                        text = if (idx < steps.lastIndex) (if (isBn) "পরবর্তী" else "Next") else (if (isBn) "বুঝেছি" else "Done"),
                        onClick = { if (idx < steps.lastIndex) idx++ else onFinish() },
                        primary = true
                    )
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
                animateEntrance = false,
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
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.972f else 1f,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 520f),
        label = "pillGlassPress"
    )
    val bg = if (primary) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (!enabled) 0.08f else if (isPressed) 0.34f else 0.22f)
    } else {
        glass.glassSurfaceElevated.copy(alpha = if (!enabled) 0.45f else if (isPressed) 0.96f else 0.85f)
    }
    val borderColor = if (primary) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (!enabled) 0.2f else if (isPressed) 0.85f else 0.55f)
    } else {
        if (isPressed && enabled) Color.White.copy(alpha = 0.5f) else glass.glassBorderTop
    }
    val textColor = if (primary) {
        MaterialTheme.colorScheme.primary.copy(alpha = if (enabled) 1f else 0.45f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.45f)
    }

    Surface(
        onClick = {
            if (enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
        },
        interactionSource = interactionSource,
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .elasticLiquidTouch(enabled = enabled, maxDragDp = 6f)
            .height(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MandatoryUpdateOverlay(
    update: AppUpdateInfo,
    downloadState: UpdateDownloadState,
    language: AppLanguage,
    onUpdateClick: () -> Unit
) {
    val isBn = language == AppLanguage.BANGLA
    val primaryColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(elevated = true, animateEntrance = false, modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = primaryColor, modifier = Modifier.size(28.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        if (isBn) "নতুন আপডেট (v${update.latestVersion})" else "Update Ready (v${update.latestVersion})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "v${BuildConfig.VERSION_NAME} → v${update.latestVersion}",
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                if (isBn)
                    "নতুন ভার্সন পাওয়া গেছে। চালিয়ে যেতে এখনই আপডেট করুন।"
                else
                    "A new version of MessMate AI is available. Please update now to continue using the app.",
                style = MaterialTheme.typography.bodyMedium
            )
            val displayNotes = update.releaseNotes.ifBlank {
                if (isBn) "• নতুন ফিচার ও পারফরম্যান্স উন্নয়ন\n• আরও স্মুথ Liquid Glass অ্যানিমেশন"
                else "• New features & performance improvements\n• Smoother Liquid Glass animations"
            }
            Spacer(modifier = Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        if (isBn) "এই আপডেটে নতুন যা থাকছে:" else "What's New:",
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        displayNotes.take(600),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            when (downloadState) {
                is UpdateDownloadState.Downloading -> {
                    LinearProgressIndicator(
                        progress = { downloadState.progressPercent / 100f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        if (isBn) "ডাউনলোড হচ্ছে: ${downloadState.progressPercent}%" else "Downloading: ${downloadState.progressPercent}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = primaryColor
                    )
                }
                is UpdateDownloadState.PermissionRequired -> {
                    Text(downloadState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassPillButton(
                        text = if (isBn) "আবার চেষ্টা করুন" else "Retry Update",
                        onClick = onUpdateClick,
                        modifier = Modifier.fillMaxWidth(),
                        primary = true
                    )
                }
                is UpdateDownloadState.Error -> {
                    Text(downloadState.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.height(10.dp))
                    GlassPillButton(
                        text = if (isBn) "আবার চেষ্টা করুন" else "Retry Update",
                        onClick = onUpdateClick,
                        modifier = Modifier.fillMaxWidth(),
                        primary = true
                    )
                }
                is UpdateDownloadState.ReadyToInstall -> {
                    GlassPillButton(
                        text = if (isBn) "ইনস্টল করুন" else "Install Update",
                        onClick = onUpdateClick,
                        modifier = Modifier.fillMaxWidth(),
                        primary = true
                    )
                }
                UpdateDownloadState.Idle -> {
                    GlassPillButton(
                        text = if (isBn) "এখনই আপডেট করুন" else "Update Now",
                        onClick = onUpdateClick,
                        modifier = Modifier.fillMaxWidth(),
                        primary = true
                    )
                }
            }
        }
    }
}

@Composable
fun LiquidGlassToastBanner(
    message: String?,
    modifier: Modifier = Modifier
) {
    if (message.isNullOrBlank()) return
    val glass = LocalGlassPalette.current
    Box(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 92.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = glass.glassSurfaceElevated.copy(alpha = 0.84f),
            border = BorderStroke(
                1.dp,
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.65f), glass.glassBorderBottom)
                )
            ),
            shadowElevation = 0.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Outlined.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun LiquidGlassPullIndicator(
    theme: RefreshThemeMode,
    isRefreshing: Boolean,
    pullFraction: Float,
    modifier: Modifier = Modifier
) {
    var justFinished by remember { mutableStateOf(false) }
    var splashTriggered by remember { mutableStateOf(false) }
    LaunchedEffect(isRefreshing) {
        if (isRefreshing) {
            justFinished = false
            splashTriggered = true
        } else if (splashTriggered) {
            justFinished = true
            kotlinx.coroutines.delay(720)
            justFinished = false
            splashTriggered = false
        }
    }

    val active = isRefreshing || pullFraction > 0.06f || justFinished
    if (!active || theme == RefreshThemeMode.HEADER_MORPH) return

    val primary = MaterialTheme.colorScheme.primary
    val frac = if (isRefreshing) 1f else pullFraction.coerceIn(0f, 1.35f)
    val inf = rememberInfiniteTransition(label = "ptr_full")
    val fastLoop by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(820, easing = LinearEasing), RepeatMode.Restart),
        label = "ptr_loop"
    )
    val splashProgress by animateFloatAsState(
        targetValue = if (isRefreshing || justFinished) 1f else 0f,
        animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing),
        label = "ptr_splash"
    )

    when (theme) {
        RefreshThemeMode.SHIMMER_WAVE -> {
            val sweepPos = if (isRefreshing || justFinished) fastLoop else (frac * 0.42f)
            Canvas(modifier = modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                val intensity = frac.coerceAtMost(1f)
                if (isRefreshing || justFinished) {
                    drawRect(color = primary.copy(alpha = (1f - splashProgress) * 0.12f))
                }
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            primary.copy(alpha = 0.22f * intensity),
                            Color(0xFF38BDF8).copy(alpha = 0.08f * intensity),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = h * 0.42f
                    )
                )
                for (band in 0..2) {
                    val offsetFrac = ((sweepPos + band * 0.30f) % 1.30f) - 0.15f
                    val cy = h * offsetFrac
                    val bandH = 136.dp.toPx()
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                primary.copy(alpha = 0.28f * intensity),
                                Color.White.copy(alpha = 0.38f * intensity),
                                Color(0xFF38BDF8).copy(alpha = 0.22f * intensity),
                                Color.Transparent
                            ),
                            start = Offset(0f, cy - bandH),
                            end = Offset(w, cy + bandH)
                        )
                    )
                }
            }
        }

        RefreshThemeMode.LIQUID_DROP -> {
            val dropFallProgress by animateFloatAsState(
                targetValue = if (isRefreshing || justFinished) 1f else 0f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                label = "drop_fall"
            )
            Canvas(modifier = modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val maxStretch = 92.dp.toPx() * frac.coerceAtMost(1.25f)
                if (!isRefreshing && !justFinished) {
                    val neckW = (26.dp.toPx() * (1f - frac * 0.36f)).coerceAtLeast(11.dp.toPx())
                    val path = Path().apply {
                        moveTo(cx - neckW * 1.45f, 0f)
                        quadraticTo(cx - neckW * 0.38f, maxStretch * 0.56f, cx, maxStretch)
                        quadraticTo(cx + neckW * 0.38f, maxStretch * 0.56f, cx + neckW * 1.45f, 0f)
                        close()
                    }
                    drawPath(
                        path = path,
                        brush = Brush.verticalGradient(
                            listOf(
                                Color(0xFF0A2429).copy(alpha = 0.45f),
                                primary.copy(alpha = 0.48f),
                                Color.White.copy(alpha = 0.35f)
                            )
                        )
                    )
                    val dropRadius = 14.dp.toPx() * frac.coerceIn(0.45f, 1.15f)
                    val dropCenter = Offset(cx, (maxStretch - dropRadius * 0.65f).coerceAtLeast(dropRadius))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.92f),
                                primary.copy(alpha = 0.62f),
                                Color(0xFF071A1E).copy(alpha = 0.85f)
                            ),
                            center = Offset(dropCenter.x - dropRadius * 0.35f, dropCenter.y - dropRadius * 0.35f),
                            radius = dropRadius * 1.45f
                        ),
                        radius = dropRadius,
                        center = dropCenter
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f),
                        radius = dropRadius,
                        center = dropCenter,
                        style = Stroke(width = 1.2.dp.toPx())
                    )
                } else {
                    val centerY = size.height * 0.48f
                    val dropY = (88.dp.toPx() + (centerY - 88.dp.toPx()) * dropFallProgress)
                    if (dropFallProgress < 0.78f) {
                        val r = 15.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.95f),
                                    primary.copy(alpha = 0.72f),
                                    Color(0xFF082026).copy(alpha = 0.85f)
                                ),
                                center = Offset(cx - r * 0.35f, dropY - r * 0.35f),
                                radius = r * 1.4f
                            ),
                            radius = r,
                            center = Offset(cx, dropY)
                        )
                    } else {
                        val rippleFrac = ((splashProgress - 0.32f) / 0.68f).coerceIn(0f, 1f)
                        val maxR = size.maxDimension * 0.92f

                        val flashAlpha = (1f - rippleFrac) * 0.46f
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = flashAlpha),
                                    primary.copy(alpha = flashAlpha * 0.78f),
                                    primary.copy(alpha = flashAlpha * 0.25f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, centerY),
                                radius = maxR * (0.35f + 0.85f * rippleFrac)
                            )
                        )

                        val ringAlpha = (1f - rippleFrac) * 0.85f
                        drawCircle(
                            color = Color.White.copy(alpha = ringAlpha),
                            radius = maxR * rippleFrac,
                            center = Offset(cx, centerY),
                            style = Stroke(width = 4.5.dp.toPx() * (1f - rippleFrac * 0.65f))
                        )
                        drawCircle(
                            color = primary.copy(alpha = ringAlpha * 0.9f),
                            radius = maxR * (rippleFrac * 0.74f),
                            center = Offset(cx, centerY),
                            style = Stroke(width = 3.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = ringAlpha * 0.65f),
                            radius = maxR * (rippleFrac * 0.46f),
                            center = Offset(cx, centerY),
                            style = Stroke(width = 2.dp.toPx())
                        )
                        for (k in 0 until 8) {
                            val angle = (k * Math.PI / 4.0)
                            val dist = (28.dp.toPx() + 140.dp.toPx() * rippleFrac)
                            val mx = cx + (Math.cos(angle) * dist).toFloat()
                            val my = centerY + (Math.sin(angle) * dist).toFloat()
                            drawCircle(
                                color = Color.White.copy(alpha = ringAlpha * 0.85f),
                                radius = 4.dp.toPx() * (1f - rippleFrac * 0.6f),
                                center = Offset(mx, my)
                            )
                        }
                    }
                }
            }
        }

        RefreshThemeMode.AURORA_RIM -> {
            val perimeterFrac = if (isRefreshing || justFinished) fastLoop else (frac * 0.85f).coerceIn(0f, 1f)
            Canvas(modifier = modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val perim = 2f * (w + h)
                val segLen = perim * 0.28f
                val headDist = perim * perimeterFrac

                fun pointAt(d: Float): Offset {
                    val m = ((d % perim) + perim) % perim
                    return when {
                        m <= w -> Offset(m, 3.dp.toPx())
                        m <= w + h -> Offset(w - 3.dp.toPx(), m - w)
                        m <= 2 * w + h -> Offset(w - (m - w - h), h - 3.dp.toPx())
                        else -> Offset(3.dp.toPx(), h - (m - 2 * w - h))
                    }
                }

                val steps = 22
                for (i in 0 until steps) {
                    val f1 = i / steps.toFloat()
                    val f2 = (i + 1) / steps.toFloat()
                    val p1 = pointAt(headDist - segLen * (1f - f1))
                    val p2 = pointAt(headDist - segLen * (1f - f2))
                    drawLine(
                        color = primary.copy(alpha = f2 * 0.55f),
                        start = p1,
                        end = p2,
                        strokeWidth = 10.dp.toPx() * f2,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = Color.White.copy(alpha = f2 * 0.95f),
                        start = p1,
                        end = p2,
                        strokeWidth = 3.5.dp.toPx() * (0.4f + 0.6f * f2),
                        cap = StrokeCap.Round
                    )
                }
                if (isRefreshing || justFinished) {
                    val flashAlpha = (1f - splashProgress) * 0.34f
                    drawRect(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = flashAlpha * 0.8f), primary.copy(alpha = flashAlpha), Color.Transparent),
                            center = center,
                            radius = size.maxDimension * 0.85f
                        )
                    )
                }
            }
        }

        RefreshThemeMode.HEADER_MORPH -> Unit
    }
}

@Composable
fun LiquidGlassPopupMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    alignment: Alignment = Alignment.TopEnd,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!expanded) return
    val glass = LocalGlassPalette.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val popScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0.72f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.56f,
            stiffness = 410f
        ),
        label = "liquidPopupScale"
    )
    val popAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(180),
        label = "liquidPopupAlpha"
    )
    val popShiftY by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (visible) 0f else -14f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = 0.62f,
            stiffness = 380f
        ),
        label = "liquidPopupShift"
    )

    androidx.compose.ui.window.Popup(
        alignment = alignment,
        onDismissRequest = onDismissRequest,
        properties = androidx.compose.ui.window.PopupProperties(focusable = true)
    ) {
        androidx.compose.material3.Surface(
            shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
            color = glass.glassSurfaceElevated.copy(alpha = 0.62f),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                androidx.compose.ui.graphics.Brush.verticalGradient(
                    listOf(
                        Color.White.copy(alpha = 0.34f),
                        glass.glassBorderTop.copy(alpha = 0.75f),
                        glass.glassBorderBottom.copy(alpha = 0.45f)
                    )
                )
            ),
            shadowElevation = 14.dp,
            modifier = modifier
                .padding(top = 6.dp)
                .widthIn(min = 190.dp, max = 250.dp)
                .graphicsLayer {
                    scaleX = popScale
                    scaleY = popScale
                    alpha = popAlpha
                    translationY = popShiftY
                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.85f, 0.0f)
                }
        ) {
            Box(
                modifier = Modifier
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.14f),
                                Color(0xFF14B8A6).copy(alpha = 0.07f),
                                Color.Black.copy(alpha = 0.16f)
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    content = content
                )
            }
        }
    }
}

@Composable
fun LiquidGlassMenuRow(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    iconTint: Color = MaterialTheme.colorScheme.primary
) {
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
            .clickable {
                haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = tint
        )
    }
}
