package com.thespiritualshop.panditji.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.thespiritualshop.panditji.R
import com.thespiritualshop.panditji.data.PartnerBooking
import com.thespiritualshop.panditji.data.PartnerProfile
import com.thespiritualshop.panditji.ui.screens.*
import com.thespiritualshop.panditji.ui.theme.*
import com.thespiritualshop.panditji.viewmodel.PartnerUiState
import com.thespiritualshop.panditji.viewmodel.PartnerViewModel

private enum class PartnerTab(val labelEn: String, val labelHi: String) {
    HOME("Home", "होम"),
    BOOKINGS("Bookings", "बुकिंग"),
    CALENDAR("Calendar", "कैलेंडर"),
    WALLET("Wallet", "वॉलेट"),
    PROFILE("Profile", "प्रोफ़ाइल")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PartnerApp(
    viewModel: PartnerViewModel,
    uiState: PartnerUiState,
    openBookingsTrigger: Int,
    notificationsGranted: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onSendTestNotification: () -> Unit
) {
    var activeTab by remember { mutableStateOf(PartnerTab.HOME) }
    var showNotificationsSheet by remember { mutableStateOf(false) }
    var pendingConfirmBooking by remember { mutableStateOf<PartnerBooking?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(openBookingsTrigger) {
        if (openBookingsTrigger > 0) {
            activeTab = PartnerTab.BOOKINGS
        }
    }

    LaunchedEffect(uiState.statusMessage, uiState.errorMessage) {
        val msg = uiState.statusMessage ?: uiState.errorMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    BackHandler(enabled = uiState.isSignedIn && activeTab != PartnerTab.HOME) {
        activeTab = PartnerTab.HOME
    }

    when {
        !uiState.isAuthResolved -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            }
        }

        !uiState.isSignedIn -> {
            PartnerAuthScreen(
                isLoading = uiState.isLoading,
                isHindi = uiState.isHindi,
                serverError = uiState.authError,
                statusMessage = uiState.statusMessage,
                onToggleLanguage = { viewModel.toggleLanguage() },
                onClearError = { viewModel.clearAuthError() },
                onSignIn = { email, password -> viewModel.signIn(email, password) },
                onSignUp = { email, password, profile ->
                    viewModel.signUpAndOptionallyRegister(email, password, profile)
                },
                onSendResetEmail = { email, onSent -> viewModel.sendPasswordReset(email, onSent) }
            )
        }

        !uiState.profileLoaded -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = if (uiState.isHindi) "प्रोफ़ाइल लोड हो रही है..." else "Loading your Partner dashboard...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        !uiState.hasApplication -> {
            // Signed up without completing registration form yet
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        title = {
                            Text(
                                text = if (uiState.isHindi) "पंडित जी रजिस्ट्रेशन पूरा करें" else "Complete Pandit Ji Registration",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        },
                        actions = {
                            TextButton(
                                onClick = { viewModel.signOut() },
                                modifier = Modifier.heightIn(min = 48.dp)
                            ) {
                                Text(if (uiState.isHindi) "लॉगआउट" else "Logout")
                            }
                        }
                    )
                },
                snackbarHost = { SnackbarHost(snackbarHostState) }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PartnerRegistrationFormCard(
                        initialProfile = PartnerProfile(email = uiState.userEmail),
                        isHindi = uiState.isHindi,
                        isLoading = uiState.isLoading,
                        includeAccountEmailField = false,
                        submitLabel = if (uiState.isHindi) "रजिस्ट्रेशन सबमिट करें" else "Submit Registration",
                        onSubmit = { regProfile ->
                            viewModel.submitApplication(regProfile.copy(email = uiState.userEmail))
                        }
                    )
                }
            }
        }

        else -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.img_launcher_logo),
                                    contentDescription = "Pandit Ji Partner Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.size(38.dp)
                                )
                                Column {
                                    Text(
                                        text = if (uiState.isHindi) "पंडित जी पार्टनर" else "Pandit Ji Partner",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (uiState.profile?.isLiveOnline == true) {
                                            if (uiState.isHindi) "● ऑनलाइन (LIVE)" else "● ONLINE (LIVE)"
                                        } else {
                                            if (uiState.isHindi) "○ ऑफलाइन" else "○ OFFLINE"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (uiState.profile?.isLiveOnline == true) PanditEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = { viewModel.toggleLanguage() },
                                    modifier = Modifier.testTag("partner_topbar_lang")
                                ) {
                                    Icon(Icons.Outlined.Translate, contentDescription = "Toggle Language")
                                }
                                IconButton(
                                    onClick = { showNotificationsSheet = true },
                                    modifier = Modifier.testTag("partner_topbar_notifications")
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (uiState.unreadNotificationsCount > 0) {
                                                Badge(containerColor = PanditDangerRed) {
                                                    Text("${uiState.unreadNotificationsCount}")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Outlined.Notifications, contentDescription = "Booking Notifications")
                                    }
                                }
                            }
                        }
                    }
                },
                bottomBar = {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        PartnerTab.entries.forEach { tab ->
                            val icon = when (tab) {
                                PartnerTab.HOME -> Icons.Outlined.Home
                                PartnerTab.BOOKINGS -> Icons.Outlined.EventNote
                                PartnerTab.CALENDAR -> Icons.Outlined.CalendarMonth
                                PartnerTab.WALLET -> Icons.Outlined.AccountBalanceWallet
                                PartnerTab.PROFILE -> Icons.Outlined.Person
                            }
                            NavigationBarItem(
                                selected = activeTab == tab,
                                onClick = { activeTab = tab },
                                icon = {
                                    if (tab == PartnerTab.BOOKINGS && uiState.pendingBookingsCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge(containerColor = PanditDangerRed) {
                                                    Text("${uiState.pendingBookingsCount}")
                                                }
                                            }
                                        ) {
                                            Icon(icon, contentDescription = tab.labelEn)
                                        }
                                    } else {
                                        Icon(icon, contentDescription = tab.labelEn)
                                    }
                                },
                                label = {
                                    Text(
                                        text = if (uiState.isHindi) tab.labelHi else tab.labelEn,
                                        maxLines = 1
                                    )
                                },
                                modifier = Modifier.testTag("partner_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                    // Floating Live Booking Alert Banner
                    uiState.liveAlertBanner?.let { banner ->
                        Surface(
                            onClick = {
                                viewModel.dismissLiveBanner()
                                activeTab = PartnerTab.BOOKINGS
                            },
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, PanditGoldSoft),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                                .testTag("partner_live_alert_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = PanditPureWhite)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(banner.title, color = PanditPureWhite, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(banner.message, color = PanditGoldSoft, style = MaterialTheme.typography.bodySmall, maxLines = 2)
                                }
                                IconButton(onClick = { viewModel.dismissLiveBanner() }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Dismiss Alert", tint = PanditPureWhite)
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        when (activeTab) {
                            PartnerTab.HOME -> PartnerHomeScreen(
                                uiState = uiState,
                                onToggleLive = { viewModel.toggleLiveOnline(it) },
                                onUpdateAvailability = { f, t, c, s -> viewModel.updateAvailability(f, t, c, s) },
                                onOpenBookings = { activeTab = PartnerTab.BOOKINGS },
                                onOpenCalendar = { activeTab = PartnerTab.CALENDAR },
                                onOpenWallet = { activeTab = PartnerTab.WALLET },
                                onConfirmQuick = { booking ->
                                    pendingConfirmBooking = booking
                                    activeTab = PartnerTab.BOOKINGS
                                }
                            )
                            PartnerTab.BOOKINGS -> PartnerBookingsScreen(
                                uiState = uiState,
                                initialConfirmBooking = pendingConfirmBooking,
                                onConsumeInitialConfirm = { pendingConfirmBooking = null },
                                onConfirmBooking = { b, ok, slot, note -> viewModel.confirmBooking(b, ok, slot, note) },
                                onDeclineBooking = { b, reason -> viewModel.declineBooking(b, reason) },
                                onMarkCompleted = { b -> viewModel.markBookingCompleted(b) }
                            )
                            PartnerTab.CALENDAR -> PartnerCalendarScreen(
                                uiState = uiState,
                                onOpenBookingConfirm = { booking ->
                                    pendingConfirmBooking = booking
                                    activeTab = PartnerTab.BOOKINGS
                                }
                            )
                            PartnerTab.WALLET -> PartnerWalletBankScreen(
                                uiState = uiState,
                                onSaveBankAndUpi = { h, b, acc, ifsc, upi, link ->
                                    viewModel.saveBankAndUpiDetails(h, b, acc, ifsc, upi, link)
                                }
                            )
                            PartnerTab.PROFILE -> PartnerProfileScreen(
                                uiState = uiState,
                                notificationsGranted = notificationsGranted,
                                onRequestNotificationPermission = onRequestNotificationPermission,
                                onSendTestNotification = onSendTestNotification,
                                onToggleLanguage = { viewModel.toggleLanguage() },
                                onUpdateApplication = { viewModel.submitApplication(it) },
                                onLogout = { viewModel.signOut() }
                            )
                        }
                    }
                }
            }

            if (showNotificationsSheet) {
                ModalBottomSheet(
                    onDismissRequest = { showNotificationsSheet = false },
                    containerColor = MaterialTheme.colorScheme.background
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .navigationBarsPadding()
                            .heightIn(max = 460.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (uiState.isHindi) "बुकिंग नोटिफिकेशन" else "Booking Notifications",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            if (uiState.unreadNotificationsCount > 0) {
                                TextButton(onClick = { viewModel.markAllNotificationsRead() }) {
                                    Text(if (uiState.isHindi) "सभी पढ़ें" else "Mark all read")
                                }
                            }
                        }
                        if (uiState.notifications.isEmpty()) {
                            Text(
                                text = if (uiState.isHindi) "अभी कोई नोटिफिकेशन नहीं है।" else "No notifications yet.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(uiState.notifications, key = { it.id }) { notif ->
                                    Card(
                                        onClick = {
                                            viewModel.markNotificationRead(notif.id)
                                            showNotificationsSheet = false
                                            if (notif.bookingId.isNotBlank()) activeTab = PartnerTab.BOOKINGS
                                        },
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (notif.readFlag) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer
                                        ),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(notif.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            Text(notif.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
        }
    }
}
