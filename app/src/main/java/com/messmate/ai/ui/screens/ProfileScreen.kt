package com.messmate.ai.ui.screens

import com.messmate.ai.ui.components.LocalTopBarOverlayHeight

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
import androidx.compose.ui.unit.dp
import com.messmate.ai.domain.model.Mess
import com.messmate.ai.domain.model.UserProfile
import com.messmate.ai.ui.components.ErrorBannerGlass
import com.messmate.ai.ui.components.LiquidGlassCard
import com.messmate.ai.ui.components.ProfileAvatar
import com.messmate.ai.ui.components.SettingsRowItem
import com.messmate.ai.ui.theme.LocalStrings
import com.messmate.ai.ui.viewmodel.AuthUiState
import com.messmate.ai.util.ImageHelper
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    userProfile: UserProfile,
    mess: Mess?,
    isAdmin: Boolean,
    uiState: AuthUiState,
    onSaveProfile: (String, String, String, String?) -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    val s = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember(userProfile) { mutableStateOf(userProfile.fullName) }
    var email by remember(userProfile) { mutableStateOf(userProfile.email) }
    var phone by remember(userProfile) { mutableStateOf(userProfile.phoneNumber) }
    var photoUrl by remember(userProfile) { mutableStateOf(userProfile.photoUrl) }
    var savedBanner by remember { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = ImageHelper.saveProfilePhotoLocally(context, uri, userProfile.uid)
                if (saved != null) {
                    photoUrl = saved
                    savedBanner = false
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, top = LocalTopBarOverlayHeight.current + 12.dp, end = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (uiState.error != null) {
            ErrorBannerGlass(uiState.error)
        }
        if (savedBanner) {
            LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("Profile updated!", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
        }

        LiquidGlassCard(elevated = true, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                ProfileAvatar(
                    name = fullName.ifBlank { userProfile.fullName },
                    photoUrl = photoUrl,
                    size = 92.dp,
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(fullName.ifBlank { userProfile.fullName }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    if (isAdmin) "${s.adminWorkspace} • ${mess?.name.orEmpty()}" else "${s.memberWorkspace} • ${mess?.name.orEmpty()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) {
                        Icon(Icons.Outlined.AddAPhoto, null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(s.pickPhoto)
                    }
                    if (!photoUrl.isNullOrBlank()) {
                        OutlinedButton(onClick = { photoUrl = null }) {
                            Text(s.removePhoto)
                        }
                    }
                }
            }
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(s.editProfile, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it; savedBanner = false },
                label = { Text("Full Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it; savedBanner = false },
                label = { Text("Phone Number") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = email,
                onValueChange = { email = it; savedBanner = false },
                label = { Text(s.emailLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    onSaveProfile(fullName, email, phone, photoUrl)
                    savedBanner = true
                },
                enabled = !uiState.isLoading && fullName.isNotBlank() && phone.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(s.saveChanges)
            }
        }

        LiquidGlassCard(modifier = Modifier.fillMaxWidth()) {
            SettingsRowItem(
                icon = Icons.Outlined.Settings,
                title = s.settingsTitle,
                subtitle = "${s.languageLabel} • ${s.appearanceLabel} • ${s.adminHandover}",
                onClick = onOpenSettings
            )
            HorizontalDivider()
            SettingsRowItem(
                icon = Icons.Outlined.Logout,
                title = s.signOut,
                subtitle = userProfile.email,
                onClick = onSignOut
            )
        }
    }
}
