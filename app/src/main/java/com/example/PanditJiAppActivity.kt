package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ui.panditapp.PanditJiStandaloneApp
import com.example.ui.theme.TheSpiritualShopTheme

/**
 * Dedicated companion Activity for:
 * "The Spiritual Shop, Pandit Ji"
 * Reuses the official brand logo & connects live to the exact same Firebase backend
 * shared by Devotee Users ("The Spiritual Shop") and the Backend Admin Panel.
 */
class PanditJiAppActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        StartupDiagnostics.installCrashRecorder(this)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )

        val recentCrash = StartupDiagnostics.peekRecentCrashReport(this)
        val viewModelResult = createAppViewModelSafely(this, this)

        setContent {
            TheSpiritualShopTheme {
                var dismissedCrashReport by remember { mutableStateOf(false) }
                val appViewModel = viewModelResult.getOrNull()
                val startupError = viewModelResult.exceptionOrNull()

                when {
                    startupError != null -> {
                        StartupRecoveryScreen(
                            title = "Unable to Start App",
                            subtitle = "ऐप शुरू करने में समस्या आई। कृपया नीचे दिया गया एरर कॉपी करें या फिर से प्रयास करें।",
                            diagnosticDetails = StartupDiagnostics.formatThrowable("main", startupError),
                            showContinueAnyway = false,
                            onContinueAnyway = {},
                            onRetry = {
                                StartupDiagnostics.clearCrashReport(this@PanditJiAppActivity)
                                recreate()
                            }
                        )
                    }
                    recentCrash != null && !dismissedCrashReport -> {
                        StartupRecoveryScreen(
                            title = "Previous Launch Closed",
                            subtitle = "पिछली बार ऐप तुरंत बंद हो गया था। कारण नीचे दिया गया है — इसे कॉपी कर सकते हैं या ऐप दोबारा खोल सकते हैं।",
                            diagnosticDetails = recentCrash,
                            showContinueAnyway = true,
                            onContinueAnyway = {
                                StartupDiagnostics.clearCrashReport(this@PanditJiAppActivity)
                                dismissedCrashReport = true
                            },
                            onRetry = {
                                StartupDiagnostics.clearCrashReport(this@PanditJiAppActivity)
                                recreate()
                            }
                        )
                    }
                    appViewModel != null -> {
                        PanditJiStandaloneApp(viewModel = appViewModel)
                    }
                }
            }
        }
    }
}
