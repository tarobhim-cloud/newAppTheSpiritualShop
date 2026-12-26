package com.thespiritualshop.panditji

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thespiritualshop.panditji.notifications.PartnerNotificationHelper
import com.thespiritualshop.panditji.ui.PartnerApp
import com.thespiritualshop.panditji.ui.theme.PanditJiPartnerTheme
import com.thespiritualshop.panditji.viewmodel.DirectPartnerViewModelFactory
import com.thespiritualshop.panditji.viewmodel.PartnerViewModel

class MainActivity : ComponentActivity() {

    private var openBookingsTrigger by mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PartnerStartupSafety.installCrashRecorder(this)
        PartnerNotificationHelper.ensureChannel(this)

        if (intent?.getBooleanExtra(PartnerNotificationHelper.EXTRA_OPEN_BOOKINGS, false) == true) {
            openBookingsTrigger += 1
        }

        val initError = PartnerStartupSafety.ensureFirebaseInitialized(this)
        val previousCrash = PartnerStartupSafety.readLastCrash(this)

        setContent {
            PanditJiPartnerTheme {
                var startupIssue by remember { mutableStateOf(initError ?: previousCrash) }

                if (startupIssue != null) {
                    val details = startupIssue.orEmpty()
                    PartnerRecoveryScreen(
                        title = if (initError != null) "Setup Issue Detected" else "Recovered from Last Crash",
                        details = details,
                        onCopy = { copyToClipboard(this, "Pandit Ji Partner Error", details) },
                        onRetry = {
                            PartnerStartupSafety.clearLastCrash(this)
                            val retryInit = PartnerStartupSafety.ensureFirebaseInitialized(this)
                            startupIssue = retryInit
                        }
                    )
                } else {
                    val viewModel = remember {
                        ViewModelProvider(this, DirectPartnerViewModelFactory())[PartnerViewModel::class.java]
                    }
                    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                    var notificationsGranted by remember {
                        mutableStateOf(PartnerNotificationHelper.hasNotificationPermission(this))
                    }
                    val permissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { granted ->
                        notificationsGranted = granted
                    }

                    // Request Android 13+ notification permission once signed in so real booking alerts arrive
                    LaunchedEffect(uiState.isSignedIn) {
                        if (uiState.isSignedIn &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            !PartnerNotificationHelper.hasNotificationPermission(this@MainActivity)
                        ) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }

                    // Forward live Firestore booking/notification events to high-priority system notifications
                    LaunchedEffect(viewModel) {
                        viewModel.alertEvents.collect { event ->
                            PartnerNotificationHelper.showBookingAlert(
                                context = this@MainActivity,
                                title = event.title,
                                message = event.message,
                                bookingId = event.bookingId,
                                notificationId = event.notificationId
                            )
                        }
                    }

                    PartnerApp(
                        viewModel = viewModel,
                        uiState = uiState,
                        openBookingsTrigger = openBookingsTrigger,
                        notificationsGranted = notificationsGranted,
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                notificationsGranted = true
                            }
                        },
                        onSendTestNotification = {
                            PartnerNotificationHelper.showBookingAlert(
                                context = this@MainActivity,
                                title = "Test Puja Alert • Pandit Ji Partner",
                                message = "Notifications are active! You will receive live alerts whenever a devotee books a Puja.",
                                notificationId = 9001
                            )
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(PartnerNotificationHelper.EXTRA_OPEN_BOOKINGS, false)) {
            openBookingsTrigger += 1
        }
    }
}
