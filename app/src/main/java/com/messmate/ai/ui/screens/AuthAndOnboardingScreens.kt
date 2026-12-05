package com.messmate.ai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.model.AppLanguage
import com.messmate.ai.domain.model.UserProfile
import com.messmate.ai.ui.components.ErrorBannerGlass
import com.messmate.ai.ui.components.GlassModalDialog
import com.messmate.ai.ui.components.GlassPillButton
import com.messmate.ai.ui.components.LiquidGlassBackdrop
import com.messmate.ai.ui.components.LiquidGlassCard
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
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition(label = "splash")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(950, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "pulse"
    )
    LiquidGlassBackdrop {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidGlassCard(elevated = true) {
                Column(
                    modifier = Modifier.padding(horizontal = 30.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .graphicsLayer(scaleX = pulseScale, scaleY = pulseScale)
                            .clip(RoundedCornerShape(22.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                            .border(1.2.dp, glass.glassBorderTop, RoundedCornerShape(22.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Outlined.RestaurantMenu,
                            contentDescription = null,
                            modifier = Modifier.size(36.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(s.appName, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Syncing workspace...", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(16.dp))
                    LinearProgressIndicator(
                        modifier = Modifier.width(150.dp).height(4.dp).clip(RoundedCornerShape(50)),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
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
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { showManualFull = true },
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
                Row(modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = { mode = AuthScreenMode.LOGIN }) {
                        Icon(Icons.Outlined.ArrowBack, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Back to ${s.signIn}")
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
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
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Enter your registered email and we will send a password reset link.",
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
                LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(s.emailLabel) },
                        leadingIcon = { Icon(Icons.Outlined.Email, null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = { onForgotPassword(email) },
                        enabled = !uiState.isLoading && email.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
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
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                if (mode == AuthScreenMode.REGISTER) s.authSubtitleRegister else s.authSubtitleSignIn,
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

            LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
                // Segmented Mode Switcher
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(
                            AuthScreenMode.LOGIN to s.signIn,
                            AuthScreenMode.REGISTER to s.createAccount
                        ).forEach { (targetMode, label) ->
                            val selected = mode == targetMode
                            Surface(
                                onClick = { mode = targetMode },
                                shape = RoundedCornerShape(11.dp),
                                color = if (selected) glass.glassSurfaceElevated else Color.Transparent,
                                shadowElevation = if (selected) 2.dp else 0.dp,
                                modifier = Modifier.weight(1f)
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
                    modifier = Modifier.fillMaxWidth()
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
                    modifier = Modifier.fillMaxWidth()
                )

                if (mode == AuthScreenMode.LOGIN) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = { mode = AuthScreenMode.FORGOT },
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
                    modifier = Modifier.fillMaxWidth().height(50.dp)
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
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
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
                modifier = Modifier.fillMaxWidth().height(52.dp)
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
                modifier = Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("১. মেস সেটআপ: Admin নতুন মেস তৈরি করে ৬ অক্ষরের কোড দেবেন; মেম্বাররা কোড দিয়ে জয়েন করবেন।", style = MaterialTheme.typography.bodyMedium)
                Text("২. মিল হিসাব: সকাল ০.৫, দুপুর ১.০, রাত ০.৫। মেম্বার অফ রিকোয়েস্ট পাঠালে Admin Approve করবেন।", style = MaterialTheme.typography.bodyMedium)
                Text("৩. বাজার ও পেমেন্ট: বাজার খরচ লিখলে সেটি মিল খরচে যোগ হবে এবং যে টাকা দিয়েছে তার নামে Payments-এও অটো ক্রেডিট দেখাবে।", style = MaterialTheme.typography.bodyMedium)
                Text("৪. মাসিক বিল ও ক্লোজ: চলতি মাসে শুধু খরচ ও জমা লেখা হবে। মাসের শেষে Admin হিসাব তৈরি ও Close Month করবেন।", style = MaterialTheme.typography.bodyMedium)
                Text("৫. চ্যাট ও হ্যান্ডওভার: মেম্বার সরাসরি Admin-কে মেসেজ করতে পারবেন। নতুন ম্যানেজার হলে Settings থেকে Make Admin দেবেন।", style = MaterialTheme.typography.bodyMedium)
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
