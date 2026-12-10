package com.messmate.ai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.*
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.model.AppLanguage
import com.messmate.ai.R
import com.messmate.ai.domain.model.UserProfile
import com.messmate.ai.ui.components.ErrorBannerGlass
import com.messmate.ai.ui.components.GlassModalDialog
import com.messmate.ai.ui.components.GlassPillButton
import com.messmate.ai.ui.components.LiquidGlassBackdrop
import com.messmate.ai.ui.components.LiquidGlassCard
import com.messmate.ai.ui.components.elasticLiquidTouch
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import com.messmate.ai.ui.components.ProfileAvatar
import com.messmate.ai.ui.theme.LocalGlassPalette
import com.messmate.ai.ui.theme.LocalStrings
import com.messmate.ai.ui.viewmodel.AuthUiState
import com.messmate.ai.util.ImageHelper
import kotlinx.coroutines.launch
@Composable
fun SplashScreen() {
    val s = LocalStrings.current
    val glass = LocalGlassPalette.current
    val primary = MaterialTheme.colorScheme.primary
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val entryScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (entered) 1f else 0.82f,
        animationSpec = androidx.compose.animation.core.spring(
            dampingRatio = androidx.compose.animation.core.Spring.DampingRatioMediumBouncy,
            stiffness = androidx.compose.animation.core.Spring.StiffnessLow
        ),
        label = "splash_entry_scale"
    )
    val entryAlpha by androidx.compose.animation.core.animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = androidx.compose.animation.core.tween(320),
        label = "splash_entry_alpha"
    )

    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "splash")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.98f,
        targetValue = 1.05f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(1100, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "pulse"
    )

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(32.dp)
                .graphicsLayer(
                    scaleX = entryScale,
                    scaleY = entryScale,
                    alpha = entryAlpha
                ),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(104.dp)
                    .graphicsLayer(scaleX = pulseScale, scaleY = pulseScale)
                    .clip(RoundedCornerShape(30.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(
                                primary.copy(alpha = 0.28f),
                                Color(0xFF0A242E).copy(alpha = 0.55f)
                            )
                        )
                    )
                    .border(1.2.dp, glass.glassBorderTop, RoundedCornerShape(30.dp)),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.ic_launcher_foreground),
                    contentDescription = s.appName,
                    modifier = Modifier.size(92.dp)
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = s.appName,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}


@Composable
private fun Modifier.authScatterPiece(
    scattered: Boolean,
    offsetXDp: Float,
    offsetYDp: Float,
    rotationDeg: Float = 0f,
    delayMs: Int = 0
): Modifier {
    val density = LocalDensity.current
    val offsetXPx = with(density) { offsetXDp.dp.toPx() }
    val offsetYPx = with(density) { offsetYDp.dp.toPx() }
    val progress = remember { Animatable(if (scattered) 0f else 1f) }
    LaunchedEffect(scattered) {
        if (scattered) {
            delay((delayMs * 0.35f).toLong())
            progress.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 200, easing = FastOutLinearInEasing)
            )
        } else {
            delay(delayMs.toLong())
            progress.animateTo(
                targetValue = 1f,
                animationSpec = spring(dampingRatio = 0.54f, stiffness = 260f)
            )
        }
    }
    return this.graphicsLayer {
        val p = progress.value
        val inv = 1f - p
        translationX = offsetXPx * inv
        translationY = offsetYPx * inv
        rotationZ = rotationDeg * inv
        val sc = 0.80f + 0.20f * p
        scaleX = sc
        scaleY = sc
        alpha = p.coerceIn(0f, 1f)
    }
}

private enum class AuthScreenMode { LOGIN, REGISTER, FORGOT }

@Composable
fun AuthScreen(
    uiState: AuthUiState,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String) -> Unit,
    onGoogleSignIn: () -> Unit,
    onForgotPassword: (String) -> Unit,
    onDismissMessage: () -> Unit
) {
    val s = LocalStrings.current
    val glass = LocalGlassPalette.current
    var mode by remember { mutableStateOf(AuthScreenMode.LOGIN) }
    var isScattered by remember { mutableStateOf(true) }
    val authScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        delay(20)
        isScattered = false
    }
    fun switchAuthMode(next: AuthScreenMode) {
        if (next == mode) return
        authScope.launch {
            isScattered = true
            delay(260)
            mode = next
            delay(24)
            isScattered = false
        }
    }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val manualPrefs = remember { context.getSharedPreferences("messmate_manual", android.content.Context.MODE_PRIVATE) }
    var showManualOffer by remember { mutableStateOf(!manualPrefs.getBoolean("manual_offered", false)) }
    var showManualFull by remember { mutableStateOf(false) }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Guide + Language Pill Bar
            Row(
                modifier = Modifier.fillMaxWidth().authScatterPiece(isScattered, 0f, -44f, 0f, 0),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { showManualFull = true },
                    modifier = Modifier.elasticLiquidTouch(maxDragDp = 12f),
                    shape = RoundedCornerShape(50),
                    color = glass.glassSurface,
                    border = BorderStroke(1.dp, glass.glassBorderTop)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Outlined.MenuBook, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                        Text("ব্যবহারবিধি", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = glass.glassSurface,
                    border = BorderStroke(1.dp, glass.glassBorderTop)
                ) {
                    Row(modifier = Modifier.padding(3.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            val selected = currentLanguage == lang
                            Surface(
                                onClick = { onLanguageChange(lang) },
                                modifier = Modifier.elasticLiquidTouch(maxDragDp = 10f),
                                shape = RoundedCornerShape(50),
                                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
                            ) {
                                Text(
                                    text = lang.label,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            if (mode == AuthScreenMode.FORGOT) {
                Row(modifier = Modifier.fillMaxWidth().authScatterPiece(isScattered, -56f, -24f, -4f, 15)) {
                    TextButton(onClick = { switchAuthMode(AuthScreenMode.LOGIN) }, modifier = Modifier.elasticLiquidTouch(maxDragDp = 12f)) {
                        Icon(Icons.Outlined.ArrowBack, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back to ${s.signIn}")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .authScatterPiece(isScattered, 48f, -34f, 6f, 45)
                        .size(60.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.LockReset, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp))
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    s.forgotPassword.removeSuffix("?"),
                    modifier = Modifier.authScatterPiece(isScattered, -52f, -18f, -2f, 75),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Enter your registered email and we will send a password reset link.",
                    modifier = Modifier.authScatterPiece(isScattered, 52f, -12f, 2f, 95),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))
                if (uiState.error != null) {
                    ErrorBannerGlass(uiState.error, onDismiss = onDismissMessage)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                if (uiState.infoMessage != null) {
                    LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(uiState.infoMessage, color = MaterialTheme.colorScheme.primary)
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }
                LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth().authScatterPiece(isScattered, 0f, 44f, 0f, 115)) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(s.emailLabel) },
                        leadingIcon = { Icon(Icons.Outlined.Email, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().authScatterPiece(isScattered, -64f, 14f, -2.5f, 145)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { onForgotPassword(email) },
                        enabled = !uiState.isLoading && email.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).elasticLiquidTouch(!uiState.isLoading).authScatterPiece(isScattered, 64f, 34f, 2.5f, 175)
                    ) {
                        if (uiState.isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text("Send Reset Link", fontWeight = FontWeight.SemiBold)
                    }
                }
                return@Column
            }

            // Branded Hero Emblem
            Box(
                modifier = Modifier
                    .authScatterPiece(isScattered, -54f, -38f, -6f, 25)
                    .size(70.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                                glass.glassSurfaceElevated
                            )
                        )
                    )
                    .border(
                        width = 1.2.dp,
                        brush = Brush.verticalGradient(listOf(glass.glassBorderTop, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))),
                        shape = RoundedCornerShape(22.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Outlined.RestaurantMenu,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                s.appName,
                modifier = Modifier.authScatterPiece(isScattered, 54f, -32f, 3f, 50),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                if (mode == AuthScreenMode.REGISTER) s.authSubtitleRegister else s.authSubtitleSignIn,
                modifier = Modifier.authScatterPiece(isScattered, -48f, -18f, -2f, 75),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (uiState.error != null) {
                ErrorBannerGlass(uiState.error, onDismiss = onDismissMessage)
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (uiState.infoMessage != null) {
                LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(uiState.infoMessage, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth().authScatterPiece(isScattered, 0f, 36f, 0f, 95)) {
                // Segmented Mode Switcher
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth().authScatterPiece(isScattered, 0f, -24f, 0f, 115)
                ) {
                    Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            AuthScreenMode.LOGIN to s.signIn,
                            AuthScreenMode.REGISTER to s.createAccount
                        ).forEach { (targetMode, label) ->
                            val selected = mode == targetMode
                            Surface(
                                onClick = { switchAuthMode(targetMode) },
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) glass.glassSurfaceElevated else Color.Transparent,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier.weight(1f).elasticLiquidTouch(maxDragDp = 10f)
                            ) {
                                Text(
                                    text = label,
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text(s.emailLabel) },
                    leadingIcon = { Icon(Icons.Outlined.Email, null) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().authScatterPiece(isScattered, -68f, -12f, -2.5f, 140)
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(s.passwordLabel) },
                    leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (passwordVisible) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().authScatterPiece(isScattered, 68f, 12f, 2.5f, 165)
                )

                if (mode == AuthScreenMode.LOGIN) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp).authScatterPiece(isScattered, 44f, 18f, 1.5f, 185),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { switchAuthMode(AuthScreenMode.FORGOT) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = s.forgotPassword,
                                maxLines = 1,
                                softWrap = false,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(14.dp))
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = { if (mode == AuthScreenMode.REGISTER) onRegister(email, password) else onLogin(email, password) },
                    enabled = !uiState.isLoading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp).elasticLiquidTouch(!uiState.isLoading).authScatterPiece(isScattered, 0f, 52f, 0f, 205)
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text(
                            text = if (mode == AuthScreenMode.REGISTER) s.createAccount else s.signIn,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().authScatterPiece(isScattered, 0f, 28f, 0f, 230)) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
                Text("  or  ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            }
            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                onClick = { if (!uiState.isLoading) onGoogleSignIn() },
                shape = RoundedCornerShape(16.dp),
                color = glass.glassSurfaceElevated,
                border = BorderStroke(1.dp, glass.glassBorderTop),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth().height(52.dp).elasticLiquidTouch(!uiState.isLoading).authScatterPiece(isScattered, 0f, 72f, -2f, 255)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.Outlined.AccountCircle,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        s.continueWithGoogle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    Icons.Outlined.VerifiedUser,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    "Synced with Supabase • Offline-first",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }

    if (showManualOffer) {
        GlassModalDialog(onDismissRequest = {
            manualPrefs.edit().putBoolean("manual_offered", true).apply()
            showManualOffer = false
        }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Outlined.MenuBook, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(28.dp))
                Text("MessMate AI ব্যবহারবিধি", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "শুরু করার আগে ১ মিনিটে জেনে নিতে চান অ্যাপটি কীভাবে কাজ করে?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassPillButton(
                    text = "Skip",
                    primary = false,
                    onClick = {
                        manualPrefs.edit().putBoolean("manual_offered", true).apply()
                        showManualOffer = false
                    },
                    modifier = Modifier.weight(1f)
                )
                GlassPillButton(
                    text = "হ্যাঁ, পড়ুন",
                    primary = true,
                    onClick = {
                        manualPrefs.edit().putBoolean("manual_offered", true).apply()
                        showManualOffer = false
                        showManualFull = true
                    },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showManualFull) {
        GlassModalDialog(onDismissRequest = { showManualFull = false }) {
            Text("MessMate AI — বাংলা গাইড", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            Column(
                modifier = Modifier.heightIn(max = 390.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("১. শুরু করা (লগইন ও মেস সেটআপ)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("• লগইন পেজ থেকে ইমেইল-পাসওয়ার্ড অথবা Continue with Google দিয়ে ঢুকুন।\n• এরপর নাম, ফোন ও ছবি সেভ করুন।\n• ম্যানেজার হলে 'Create Mess' চাপুন এবং পাওয়া ৬ অক্ষরের Invite Code মেম্বারদের দিন। মেম্বার হলে 'Join Mess'-এ কোড দিয়ে জয়েন করুন।", style = MaterialTheme.typography.bodyMedium)
                Text("২. প্রতিদিনের মিল (নিচের 'মিল' ট্যাব)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("• সকাল = ০.৫, দুপুর = ১.০, রাত = ০.৫ মিল।\n• Admin প্রতিদিন 'Mark All Present' চাপলে সবার মিল অন হবে; না খেলে পাশে 'Off' দিন।\n• মেম্বার মিল বন্ধ করতে চাইলে 'Request Meal Off' পাঠাবেন; Admin 'Requests' ট্যাব থেকে 'Approve' করলেই অটো অফ হবে।", style = MaterialTheme.typography.bodyMedium)
                Text("৩. প্রতিদিনের বাজার (নিচের 'বাজার' ট্যাব)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("• 'Add Item' বাটনে চাপুন → 'Quick Total'-এ শুধু আইটেম ও মোট টাকা লিখুন (অথবা 'Qty × Price'-এ কেজি/দর দিন) → 'Paid By'-তে কে টাকা দিয়েছে সিলেক্ট করে 'Save' দিন।\n• যে বাজারের টাকা দেবে, তার নামে 'জমা (Payments)' ট্যাবেও অটো MARKET CREDIT যোগ হয়ে যাবে।", style = MaterialTheme.typography.bodyMedium)
                Text("৪. গ্যাস, ভাড়া ও অন্যান্য খরচ (হোম → 'খরচ ও ভাড়া')", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("• 'Gas & Rent' ট্যাবে মাসের গ্যাস বিল (ডিফল্ট ৳৫০০) ও সবার বাসা ভাড়া বসিয়ে Save/Update দিন।\n• 'Other' ট্যাবে ওয়াইফাই/বুয়া/কারেন্ট বিল Equal, Custom বা Individual হিসেবে যোগ করুন।", style = MaterialTheme.typography.bodyMedium)
                Text("৫. টাকা জমা ও মাসিক বিল ('জমা' ও নিচের 'বিল' ট্যাব)", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("• কেউ ক্যাশ/বিকাশ/নগদে টাকা দিলে হোম → 'জমা' → 'Record' চাপুন।\n• পুরো মাস খরচ জমা থাকবে; মাসের শেষে Admin 'বিল' ট্যাবে গিয়ে 'Preview Rate' ও 'Close Month' চাপলেই চূড়ান্ত মিল রেট ও সবার বিল তৈরি হয়ে যাবে।", style = MaterialTheme.typography.bodyMedium)
                Text("৬. চ্যাট, রিপোর্ট ও অ্যাডমিন পরিবর্তন", fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text("• নিচের 'মেসেজ' ট্যাবে Admin-এর সাথে চ্যাট করুন (মেসেজ চাপ দিয়ে ধরে রাখলে Copy/Edit/Delete পাবেন)।\n• ওপরের 'রিপোর্ট' আইকন থেকে CSV নামানো যাবে এবং 'সেটিংস' → 'Admin Handover' → 'Make Admin' দিয়ে নতুন ম্যানেজার বানানো যাবে।", style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(14.dp))
            GlassPillButton(text = "বুঝেছি", primary = true, onClick = { showManualFull = false }, modifier = Modifier.fillMaxWidth())
        }
    }

}

@Composable
fun ProfileCompletionScreen(
    uid: String,
    existingProfile: UserProfile?,
    uiState: AuthUiState,
    onSaveProfile: (String, String, String, String?) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember(existingProfile) { mutableStateOf(existingProfile?.fullName.orEmpty()) }
    var email by remember(existingProfile) { mutableStateOf(existingProfile?.email.orEmpty()) }
    var phone by remember(existingProfile) { mutableStateOf(existingProfile?.phoneNumber.orEmpty()) }
    var localPhotoUri by remember(existingProfile) { mutableStateOf(existingProfile?.photoUrl) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = ImageHelper.saveProfilePhotoLocally(context, uri, uid)
                if (saved != null) localPhotoUri = saved
            }
        }
    }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                s.completeProfileTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (uiState.error != null) {
                ErrorBannerGlass(uiState.error)
                Spacer(modifier = Modifier.height(12.dp))
            }

            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ProfileAvatar(
                        name = fullName.ifBlank { "M" },
                        photoUrl = localPhotoUri,
                        size = 84.dp,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }) {
                            Icon(Icons.Outlined.AddAPhoto, null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(s.pickPhoto)
                        }
                        if (!localPhotoUri.isNullOrBlank()) {
                            TextButton(onClick = { localPhotoUri = null }) {
                                Text(s.removePhoto)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("${s.emailLabel} *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { onSaveProfile(fullName, email, phone, localPhotoUri) },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(s.saveAndContinue)
                }
                TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Text(s.signOut)
                }
            }
        }
    }
}

@Composable
fun WorkspaceSetupScreen(
    profile: UserProfile,
    uiState: AuthUiState,
    onCreateMess: (String) -> Unit,
    onJoinMess: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalStrings.current
    var messName by remember { mutableStateOf("") }
    var inviteCode by remember { mutableStateOf("") }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                "${s.welcomePrefix}, ${profile.fullName}",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                s.workspaceSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(16.dp))

            if (uiState.error != null) {
                ErrorBannerGlass(uiState.error)
                Spacer(modifier = Modifier.height(12.dp))
            }

            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                Text(s.createMessTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = messName,
                    onValueChange = { messName = it },
                    label = { Text(s.messNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onCreateMess(messName) },
                    enabled = !uiState.isLoading && messName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(s.createMessBtn)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(s.joinMessTitle, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = inviteCode,
                    onValueChange = { inviteCode = it.uppercase() },
                    label = { Text(s.inviteCodeHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onJoinMess(inviteCode) },
                    enabled = !uiState.isLoading && inviteCode.isNotBlank(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(s.joinMessBtn)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            TextButton(onClick = onSignOut, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(s.signOut)
            }
        }
    }
}
