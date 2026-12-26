package com.thespiritualshop.panditji.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.thespiritualshop.panditji.data.BookingStatus
import com.thespiritualshop.panditji.data.PartnerBooking
import com.thespiritualshop.panditji.data.PartnerNotification
import com.thespiritualshop.panditji.data.PartnerProfile
import com.thespiritualshop.panditji.data.PartnerRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PartnerAlertEvent(
    val title: String,
    val message: String,
    val bookingId: String = "",
    val notificationId: Int = (System.currentTimeMillis() and 0x7FFFFFFF).toInt()
)

data class PartnerUiState(
    val isAuthResolved: Boolean = false,
    val userId: String? = null,
    val userEmail: String = "",
    val isLoading: Boolean = false,
    val isHindi: Boolean = false,
    val authError: String? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val profileLoaded: Boolean = false,
    val profile: PartnerProfile? = null,
    val bookings: List<PartnerBooking> = emptyList(),
    val notifications: List<PartnerNotification> = emptyList(),
    val liveAlertBanner: PartnerAlertEvent? = null
) {
    val isSignedIn: Boolean get() = !userId.isNullOrBlank()
    val hasApplication: Boolean get() = profile != null
    val pendingBookingsCount: Int get() = bookings.count { it.isActionPending }
    val confirmedBookingsCount: Int get() = bookings.count { it.status == BookingStatus.CONFIRMED }
    val completedBookingsCount: Int get() = bookings.count { it.status == BookingStatus.COMPLETED }
    val totalConfirmedEarnings: Int get() = bookings.filter { it.isEarningCounted }.sumOf { it.dakshinaAmount }
    val completedPayoutEarnings: Int get() = bookings.filter { it.isCompleted }.sumOf { it.dakshinaAmount }
    val pendingApprovalEarnings: Int get() = bookings.filter { it.isActionPending }.sumOf { it.dakshinaAmount }
    val unreadNotificationsCount: Int get() = notifications.count { !it.readFlag }
}

class PartnerViewModel @JvmOverloads constructor(
    private val repository: PartnerRepository = PartnerRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(PartnerUiState())
    val uiState: StateFlow<PartnerUiState> = _uiState.asStateFlow()

    private val _alertEvents = MutableSharedFlow<PartnerAlertEvent>(extraBufferCapacity = 16)
    val alertEvents: SharedFlow<PartnerAlertEvent> = _alertEvents.asSharedFlow()

    private var profileJob: Job? = null
    private var bookingsJob: Job? = null
    private var notificationsJob: Job? = null

    private var hasSeededBookings = false
    private val seenBookingIds = mutableSetOf<String>()
    private var hasSeededNotifications = false
    private val seenNotificationIds = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            repository.observeAuthUser().collect { user ->
                val uid = user?.uid
                _uiState.update {
                    it.copy(
                        isAuthResolved = true,
                        userId = uid,
                        userEmail = user?.email.orEmpty(),
                        authError = null
                    )
                }
                if (uid.isNullOrBlank()) {
                    clearListeners()
                    _uiState.update {
                        it.copy(
                            profileLoaded = false,
                            profile = null,
                            bookings = emptyList(),
                            notifications = emptyList(),
                            liveAlertBanner = null
                        )
                    }
                } else {
                    startStreams(uid)
                }
            }
        }
    }

    private fun clearListeners() {
        profileJob?.cancel(); profileJob = null
        bookingsJob?.cancel(); bookingsJob = null
        notificationsJob?.cancel(); notificationsJob = null
        hasSeededBookings = false
        seenBookingIds.clear()
        hasSeededNotifications = false
        seenNotificationIds.clear()
    }

    private fun startStreams(uid: String) {
        clearListeners()

        profileJob = viewModelScope.launch {
            var backoffMs = 1_500L
            while (true) {
                try {
                    repository.observeProfile(uid).collect { profile ->
                        backoffMs = 1_500L
                        _uiState.update { it.copy(profileLoaded = true, profile = profile) }
                    }
                } catch (_: Exception) {
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
                }
            }
        }

        bookingsJob = viewModelScope.launch {
            var backoffMs = 1_500L
            while (true) {
                try {
                    repository.observeIncomingBookings(uid).collect { list ->
                        backoffMs = 1_500L
                        if (!hasSeededBookings) {
                            hasSeededBookings = true
                            seenBookingIds.addAll(list.map { it.bookingId })
                        } else {
                            val newPending = list.filter {
                                it.bookingId !in seenBookingIds && it.isActionPending
                            }
                            seenBookingIds.addAll(list.map { it.bookingId })
                            newPending.forEach { booking ->
                                val alert = PartnerAlertEvent(
                                    title = "New Puja Booking: ${booking.pujaType}",
                                    message = "${booking.customerName} • ${booking.preferredDate} ${booking.preferredTime} (${booking.city}) • ₹${booking.dakshinaAmount}",
                                    bookingId = booking.bookingId
                                )
                                _uiState.update { it.copy(liveAlertBanner = alert) }
                                _alertEvents.tryEmit(alert)
                            }
                        }
                        _uiState.update { it.copy(bookings = list) }
                    }
                } catch (_: Exception) {
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
                }
            }
        }

        notificationsJob = viewModelScope.launch {
            var backoffMs = 1_500L
            while (true) {
                try {
                    repository.observeNotifications(uid).collect { list ->
                        backoffMs = 1_500L
                        if (!hasSeededNotifications) {
                            hasSeededNotifications = true
                            seenNotificationIds.addAll(list.map { it.id })
                        } else {
                            val newUnread = list.filter { it.id !in seenNotificationIds && !it.readFlag }
                            seenNotificationIds.addAll(list.map { it.id })
                            newUnread.forEach { notif ->
                                // Avoid double toast if booking stream already emitted for the exact same bookingId
                                val alreadyAlerted = notif.bookingId.isNotBlank() &&
                                    _uiState.value.liveAlertBanner?.bookingId == notif.bookingId
                                if (!alreadyAlerted) {
                                    val alert = PartnerAlertEvent(
                                        title = notif.title.ifBlank { "New Puja Alert" },
                                        message = notif.message,
                                        bookingId = notif.bookingId
                                    )
                                    _uiState.update { it.copy(liveAlertBanner = alert) }
                                    _alertEvents.tryEmit(alert)
                                }
                            }
                        }
                        _uiState.update { it.copy(notifications = list) }
                    }
                } catch (_: Exception) {
                    delay(backoffMs)
                    backoffMs = (backoffMs * 2).coerceAtMost(30_000L)
                }
            }
        }
    }

    fun toggleLanguage() {
        _uiState.update { it.copy(isHindi = !it.isHindi) }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(statusMessage = null, errorMessage = null) }
    }

    fun dismissLiveBanner() {
        _uiState.update { it.copy(liveAlertBanner = null) }
    }

    fun signIn(email: String, password: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, authError = null) }
            val result = repository.signIn(email, password)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    authError = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun signUpAndOptionallyRegister(
        email: String,
        password: String,
        registrationProfile: PartnerProfile? = null,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, authError = null, errorMessage = null) }
            val authResult = repository.signUp(email, password)
            val user = authResult.getOrNull()
            if (user == null) {
                _uiState.update {
                    it.copy(isLoading = false, authError = authResult.exceptionOrNull()?.message)
                }
                return@launch
            }
            if (registrationProfile != null) {
                val saveResult = repository.submitApplication(
                    registrationProfile.copy(userId = user.uid, email = email.trim())
                )
                if (saveResult.isSuccess) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            statusMessage = "Registration submitted! Admin will review & approve your profile soon."
                        )
                    }
                    onComplete()
                } else {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = saveResult.exceptionOrNull()?.message
                                ?: "Account created, please save your registration details again."
                        )
                    }
                }
            } else {
                _uiState.update { it.copy(isLoading = false) }
                onComplete()
            }
        }
    }

    fun sendPasswordReset(email: String, onSent: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, authError = null) }
            val result = repository.sendPasswordReset(email)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(isLoading = false, statusMessage = "Password reset link sent to $email")
                }
                onSent()
            } else {
                _uiState.update {
                    it.copy(isLoading = false, authError = result.exceptionOrNull()?.message)
                }
            }
        }
    }

    fun submitApplication(profile: PartnerProfile, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.submitApplication(profile)
            if (result.isSuccess) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        statusMessage = "Profile submitted for Admin verification."
                    )
                }
                onSaved()
            } else {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = result.exceptionOrNull()?.message ?: "Could not submit registration."
                    )
                }
            }
        }
    }

    fun toggleLiveOnline(goLive: Boolean) {
        val current = _uiState.value.profile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.updateLiveStatus(current, goLive)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (result.isSuccess) {
                        if (goLive) "You are now LIVE ONLINE for bookings!" else "You are now OFFLINE."
                    } else null,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun updateAvailability(fromTime: String, toTime: String, city: String, state: String) {
        val current = _uiState.value.profile ?: return
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.updateAvailability(current, fromTime, toTime, city, state)
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (result.isSuccess) "Availability & location updated." else null,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun saveBankAndUpiDetails(
        holderName: String,
        bankName: String,
        accountNumber: String,
        ifscCode: String,
        upiId: String,
        upiLink: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.updateBankAndUpiDetails(
                holderName = holderName,
                bankName = bankName,
                accountNumber = accountNumber,
                ifscCode = ifscCode,
                upiId = upiId,
                upiLink = upiLink
            )
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (result.isSuccess) {
                        "Bank & UPI details saved securely! Submitted for admin verification."
                    } else null,
                    errorMessage = result.exceptionOrNull()?.message
                        ?: if (result.isFailure) "Update failed. Deploy latest firestore.rules if your profile is already approved." else null
                )
            }
        }
    }

    fun confirmBooking(
        booking: PartnerBooking,
        samagriVerified: Boolean,
        arrivalTimeFrame: String,
        customNote: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.respondToBooking(
                booking = booking,
                verificationStatus = "CONFIRMED",
                nextStatus = BookingStatus.CONFIRMED,
                samagriVerified = samagriVerified,
                arrivalTimeFrame = arrivalTimeFrame,
                customNote = customNote
            )
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (result.isSuccess) {
                        "Booking confirmed! Client notified with arrival time: $arrivalTimeFrame"
                    } else null,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun declineBooking(booking: PartnerBooking, reason: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.respondToBooking(
                booking = booking,
                verificationStatus = "DECLINED",
                nextStatus = BookingStatus.CANCELLED,
                samagriVerified = false,
                arrivalTimeFrame = "",
                customNote = reason
            )
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (result.isSuccess) "Booking declined. Client has been notified." else null,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun markBookingCompleted(booking: PartnerBooking) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            val result = repository.respondToBooking(
                booking = booking,
                verificationStatus = "CONFIRMED",
                nextStatus = BookingStatus.COMPLETED,
                samagriVerified = booking.samagriVerified,
                arrivalTimeFrame = booking.displayArrivalTime,
                customNote = "Puja completed successfully. Shubh Aashirwad!"
            )
            _uiState.update {
                it.copy(
                    isLoading = false,
                    statusMessage = if (result.isSuccess) "Puja marked Completed! Added to Wallet earnings." else null,
                    errorMessage = result.exceptionOrNull()?.message
                )
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun markAllNotificationsRead() {
        val unreadIds = _uiState.value.notifications.filter { !it.readFlag }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch { repository.markAllNotificationsRead(unreadIds) }
    }

    fun signOut() {
        clearListeners()
        repository.signOut()
    }

    override fun onCleared() {
        super.onCleared()
        clearListeners()
    }
}

class DirectPartnerViewModelFactory : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return PartnerViewModel() as T
    }
}
