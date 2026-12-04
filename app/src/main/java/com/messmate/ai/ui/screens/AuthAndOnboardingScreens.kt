package com.messmate.ai.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.model.AppLanguage
import com.messmate.ai.domain.model.UserProfile
import com.messmate.ai.ui.components.ErrorBannerGlass
import com.messmate.ai.ui.components.LiquidGlassBackdrop
import com.messmate.ai.ui.components.LiquidGlassCard
import com.messmate.ai.ui.components.ProfileAvatar
import com.messmate.ai.ui.theme.LocalStrings
import com.messmate.ai.ui.viewmodel.AuthUiState
import com.messmate.ai.util.ImageHelper
import kotlinx.coroutines.launch

@Composable
fun SplashScreen() {
    val s = LocalStrings.current
    LiquidGlassBackdrop {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LiquidGlassCard(elevated = true) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        Icons.Outlined.RestaurantMenu,
                        contentDescription = null,
                        modifier = Modifier.size(52.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(s.appName, style = MaterialTheme.typography.headlineMedium)
                    Spacer(modifier = Modifier.height(16.dp))
                    CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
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
    var mode by remember { mutableStateOf(AuthScreenMode.LOGIN) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    LiquidGlassBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            verticalArrangement = Arrangement.Center
        ) {
            if (mode == AuthScreenMode.FORGOT) {
                TextButton(onClick = { mode = AuthScreenMode.LOGIN }) {
                    Icon(Icons.Outlined.ArrowBack, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Back to ${s.signIn}")
                }
                Text(
                    s.forgotPassword.removeSuffix("?"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "Enter your registered email and we will send a password reset link.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                if (uiState.error != null) {
                    ErrorBannerGlass(uiState.error, onDismiss = onDismissMessage)
                    Spacer(modifier = Modifier.height(12.dp))
                }
                if (uiState.infoMessage != null) {
                    LiquidGlassCard { Text(uiState.infoMessage, color = MaterialTheme.colorScheme.primary) }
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
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = { onForgotPassword(email) },
                        enabled = !uiState.isLoading && email.isNotBlank(),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (uiState.isLoading) CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        else Text("Send Reset Link")
                    }
                }
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        s.appName,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        if (mode == AuthScreenMode.REGISTER) s.authSubtitleRegister else s.authSubtitleSignIn,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = currentLanguage == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.label) }
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(18.dp))

            if (uiState.error != null) {
                ErrorBannerGlass(uiState.error, onDismiss = onDismissMessage)
                Spacer(modifier = Modifier.height(12.dp))
            }
            if (uiState.infoMessage != null) {
                LiquidGlassCard { Text(uiState.infoMessage, color = MaterialTheme.colorScheme.primary) }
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
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text(s.passwordLabel) },
                    leadingIcon = { Icon(Icons.Outlined.Lock, null) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = { if (mode == AuthScreenMode.REGISTER) onRegister(email, password) else onLogin(email, password) },
                    enabled = !uiState.isLoading,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text(if (mode == AuthScreenMode.REGISTER) s.createAccount else s.signIn)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TextButton(onClick = {
                        mode = if (mode == AuthScreenMode.REGISTER) AuthScreenMode.LOGIN else AuthScreenMode.REGISTER
                    }) {
                        Text(if (mode == AuthScreenMode.REGISTER) s.alreadyHaveAccount else s.newUserRegister)
                    }
                    if (mode == AuthScreenMode.LOGIN) {
                        TextButton(onClick = { mode = AuthScreenMode.FORGOT }) {
                            Text(s.forgotPassword)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(modifier = Modifier.weight(1f))
                Text("  or  ", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                HorizontalDivider(modifier = Modifier.weight(1f))
            }
            Spacer(modifier = Modifier.height(14.dp))

            OutlinedButton(
                onClick = onGoogleSignIn,
                enabled = !uiState.isLoading,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Outlined.AccountCircle, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(s.continueWithGoogle)
            }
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
