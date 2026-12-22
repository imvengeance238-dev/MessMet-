package com.messmate.ai

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.messmate.ai.ui.navigation.MessMateAppRoot
import com.messmate.ai.ui.theme.MessMateTheme
import com.messmate.ai.ui.viewmodel.MainViewModel
import com.google.firebase.messaging.FirebaseMessaging
import com.messmate.ai.util.NotificationHelper
import javax.inject.Inject
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var notificationHelper: NotificationHelper

    private val requestNotificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Ask battery optimization only AFTER user responds to notification permission
        maybePromptBatteryOptimization()
    }

    private fun maybePromptBatteryOptimization() {
        val pm = getSystemService(POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            val prefs = getSharedPreferences("messmate_perms", MODE_PRIVATE)
            if (!prefs.getBoolean("battery_prompted", false)) {
                prefs.edit().putBoolean("battery_prompted", true).apply()
                runCatching {
                    startActivity(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:$packageName")
                        )
                    )
                }
            }
        }
    }

    /**
     * Subscribes this device once to the FCM "app_updates" topic so every new
     * app release can be pushed instantly (see the notify_app_update GitHub
     * Actions workflow). The flag is only stored on success, so a failed
     * subscription is retried on the next launch.
     */
    private fun subscribeToAppUpdatesTopicOnce() {
        val prefs = getSharedPreferences("messmate_fcm_topics", MODE_PRIVATE)
        if (prefs.getBoolean("subscribed_app_updates", false)) return
        runCatching {
            FirebaseMessaging.getInstance()
                .subscribeToTopic(NotificationHelper.TOPIC_APP_UPDATES)
                .addOnCompleteListener { task ->
                    if (task.isSuccessful) {
                        prefs.edit().putBoolean("subscribed_app_updates", true).apply()
                    }
                }
        }
    }

    private fun enableHighRefreshRate() {
        runCatching {
            val bestMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display?.supportedModes?.maxByOrNull { it.refreshRate }
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay?.supportedModes?.maxByOrNull { it.refreshRate }
            }
            if (bestMode != null) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
        enableEdgeToEdge()
        notificationHelper.ensureChannels()
        subscribeToAppUpdatesTopicOnce()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            maybePromptBatteryOptimization()
        }
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val session by mainViewModel.sessionState.collectAsStateWithLifecycle()
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                mainViewModel.checkAppUpdate(manual = false)
            }

            MessMateTheme(
                themeMode = session.settings.themeMode,
                language = session.settings.language,
                reducedMotion = session.settings.reducedMotion
            ) {
                MessMateAppRoot(mainViewModel = mainViewModel)
            }
        }
    }
}
