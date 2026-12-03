package com.messmate.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.messmate.ai.ui.navigation.MessMateAppRoot
import com.messmate.ai.ui.theme.MessMateTheme
import com.messmate.ai.ui.viewmodel.MainViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val session by mainViewModel.sessionState.collectAsStateWithLifecycle()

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
