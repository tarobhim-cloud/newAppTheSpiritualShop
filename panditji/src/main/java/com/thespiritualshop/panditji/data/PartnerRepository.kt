package com.thespiritualshop.panditji.data

import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class PartnerRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    val currentUser: FirebaseUser?
        get() = auth.currentUser

    fun observeAuthUser(): Flow<FirebaseUser?> = callbackFlow {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            trySend(firebaseAuth.currentUser)
        }
        auth.addAuthStateListener(listener)
        trySend(auth.currentUser)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    suspend fun signIn(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: return Result.failure(IllegalStateException("Sign in failed. Please retry."))
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyAuthError(e)))
        }
    }

    suspend fun signUp(email: String, password: String): Result<FirebaseUser> {
        return try {
            val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val user = result.user ?: return Result.failure(IllegalStateException("Sign up failed. Please retry."))
            Result.success(user)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyAuthError(e)))
        }
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(Exception(friendlyAuthError(e)))
        }
    }

    fun signOut() {
        auth.signOut()
    }

    private fun applicationsCol() = firestore.collection("panditApplications")
    private fun panditsCol() = firestore.collection("pandits")
    private fun bookingRequestsCol() = firestore.collection("panditBookingRequests")
    private fun customerBookingsCol(customerId: String) =
        firestore.collection("users").document(customerId).collection("panditBookings")
    private fun notificationsCol(uid: String) =
        firestore.collection("users").document(uid).collection("notifications")

    fun observeProfile(uid: String): Flow<PartnerProfile?> = callbackFlow {
        val reg = applicationsCol().document(uid).addSnapshotListener { doc, error ->
            if (error != null) {
                close(error)
                return@addSnapshotListener
            }
            if (doc == null || !doc.exists()) {
                trySend(null)
                return@addSnapshotListener
            }
            val data = doc.data.orEmpty()
            val status = PartnerVerificationStatus.entries.firstOrNull {
                it.name == (data["verificationStatus"] as? String)
            } ?: PartnerVerificationStatus.PENDING
            trySend(
                PartnerProfile(
                    userId = (data["userId"] as? String).orEmpty().ifBlank { uid },
                    firstName = (data["firstName"] as? String).orEmpty(),
                    lastName = (data["lastName"] as? String).orEmpty(),
                    dateOfBirth = (data["dateOfBirth"] as? String).orEmpty(),
                    gender = (data["gender"] as? String).orEmpty().ifBlank { "Male" },
                    mobile = (data["mobile"] as? String).orEmpty(),
                    whatsappNumber = (data["whatsappNumber"] as? String).orEmpty(),
                    email = (data["email"] as? String).orEmpty(),
                    qualification = (data["qualification"] as? String).orEmpty(),
                    experienceYears = parseInt(data["experienceYears"], 5),
                    skills = parseStringList(data["skills"]),
                    languages = parseStringList(data["languages"]),
                    currentLocation = (data["currentLocation"] as? String).orEmpty(),
                    city = (data["city"] as? String).orEmpty(),
                    state = (data["state"] as? String).orEmpty(),
                    address = (data["address"] as? String).orEmpty(),
                    availableFromTime = (data["availableFromTime"] as? String).orEmpty().ifBlank { "06:00 AM" },
                    availableToTime = (data["availableToTime"] as? String).orEmpty().ifBlank { "09:00 PM" },
                    availabilityTimeFrame = (data["availabilityTimeFrame"] as? String).orEmpty()
                        .ifBlank { "06:00 AM to 09:00 PM • All Days" },
                    bio = (data["bio"] as? String).orEmpty(),
                    profileImageUrl = (data["profileImageUrl"] as? String).orEmpty(),
                    startingPrice = parseInt(data["startingPrice"], 2100),
                    bankAccountHolderName = (data["bankAccountHolderName"] as? String).orEmpty(),
                    bankName = (data["bankName"] as? String).orEmpty(),
                    bankAccountNumber = (data["bankAccountNumber"] as? String).orEmpty(),
                    bankIfscCode = (data["bankIfscCode"] as? String).orEmpty(),
                    upiId = (data["upiId"] as? String).orEmpty(),
                    upiLink = (data["upiLink"] as? String).orEmpty(),
                    bankVerified = (data["bankVerified"] as? Boolean) ?: false,
                    upiVerified = (data["upiVerified"] as? Boolean) ?: false,
                    nameMatched = (data["nameMatched"] as? Boolean) ?: false,
                    accountVerified = (data["accountVerified"] as? Boolean) ?: false,
                    ifscVerified = (data["ifscVerified"] as? Boolean) ?: false,
                    verificationStatus = status,
                    isLiveOnline = (data["isLiveOnline"] as? Boolean) ?: false,
                    livePanditId = (data["livePanditId"] as? String).orEmpty().ifBlank { "pandit_$uid" },
                    adminNotes = (data["adminNotes"] as? String).orEmpty()
                )
            )
        }
        awaitClose { reg.remove() }
    }

    fun observeIncomingBookings(uid: String): Flow<List<PartnerBooking>> = callbackFlow {
        val reg = bookingRequestsCol()
            .whereEqualTo("panditUserId", uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.map { doc ->
                    val data = doc.data.orEmpty()
                    val locPref = PujaLocationPreference.entries.firstOrNull {
                        it.name == (data["locationPreference"] as? String)
                    } ?: PujaLocationPreference.HOME
                    val samagriOpt = SamagriOption.entries.firstOrNull {
                        it.name == (data["samagriOption"] as? String)
                    } ?: SamagriOption.PANDIT_PLUS_SAMAGRI
                    val status = BookingStatus.entries.firstOrNull {
                        it.name == (data["status"] as? String)
                    } ?: BookingStatus.UPCOMING
                    val createdTs = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
                    PartnerBooking(
                        bookingId = (data["bookingId"] as? String).orEmpty().ifBlank { doc.id },
                        customerId = (data["customerId"] as? String).orEmpty(),
                        panditId = (data["panditId"] as? String).orEmpty(),
                        panditUserId = (data["panditUserId"] as? String).orEmpty(),
                        panditName = (data["panditName"] as? String).orEmpty(),
                        customerName = (data["customerName"] as? String).orEmpty(),
                        mobile = (data["mobile"] as? String).orEmpty(),
                        email = (data["email"] as? String).orEmpty(),
                        pujaType = (data["pujaType"] as? String).orEmpty(),
                        preferredDate = (data["preferredDate"] as? String).orEmpty(),
                        preferredTime = (data["preferredTime"] as? String).orEmpty(),
                        city = (data["city"] as? String).orEmpty(),
                        state = (data["state"] as? String).orEmpty(),
                        pinCode = (data["pinCode"] as? String).orEmpty(),
                        address = (data["address"] as? String).orEmpty(),
                        participants = (data["participants"] as? String).orEmpty(),
                        languagePreference = (data["languagePreference"] as? String).orEmpty(),
                        specialRequirements = (data["specialRequirements"] as? String).orEmpty(),
                        locationPreference = locPref,
                        samagriOption = samagriOpt,
                        samagriDetails = (data["samagriDetails"] as? String).orEmpty(),
                        samagriVerified = (data["samagriVerified"] as? Boolean) ?: false,
                        panditCharges = parseInt(data["panditCharges"], 0),
                        samagriCharges = parseInt(data["samagriCharges"], 0),
                        serviceCharges = parseInt(data["serviceCharges"], 0),
                        totalAmount = parseInt(data["totalAmount"], 0),
                        bookingDate = (data["bookingDate"] as? String).orEmpty(),
                        status = status,
                        panditVerificationStatus = (data["panditVerificationStatus"] as? String).orEmpty().ifBlank { "PENDING" },
                        panditNote = (data["panditNote"] as? String).orEmpty(),
                        arrivalTimeFrame = (data["arrivalTimeFrame"] as? String).orEmpty(),
                        createdAtMillis = createdTs
                    )
                }?.sortedWith(
                    compareByDescending<PartnerBooking> { it.createdAtMillis }
                        .thenByDescending { it.bookingId }
                ) ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    fun observeNotifications(uid: String): Flow<List<PartnerNotification>> = callbackFlow {
        val reg = notificationsCol(uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.map { doc ->
                    val data = doc.data.orEmpty()
                    PartnerNotification(
                        id = doc.id,
                        title = (data["title"] as? String).orEmpty(),
                        message = (data["message"] as? String).orEmpty(),
                        category = (data["category"] as? String).orEmpty(),
                        bookingId = (data["bookingId"] as? String).orEmpty(),
                        readFlag = (data["readFlag"] as? Boolean) ?: false,
                        createdAtMillis = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L
                    )
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    suspend fun submitApplication(profile: PartnerProfile): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        val safePanditId = "pandit_$uid"
        val cleanFirst = profile.firstName.trim().take(80)
        val cleanLast = profile.lastName.trim().take(80)
        val cleanFull = listOf(cleanFirst, cleanLast).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "Pandit Ji" }
        val cleanLocation = profile.currentLocation.trim().ifBlank {
            listOf(profile.city.trim(), profile.state.trim()).filter { it.isNotBlank() }.joinToString(", ")
        }.take(240)
        val cleanTimeFrame = profile.availabilityTimeFrame.trim().ifBlank {
            "${profile.availableFromTime.trim()} to ${profile.availableToTime.trim()} • All Days"
        }.take(160)

        val privatePayload = mutableMapOf<String, Any>(
            "userId" to uid,
            "firstName" to cleanFirst,
            "lastName" to cleanLast,
            "dateOfBirth" to profile.dateOfBirth.trim().take(20),
            "gender" to profile.gender.trim().ifBlank { "Male" }.take(24),
            "mobile" to profile.mobile.trim().take(15),
            "whatsappNumber" to profile.whatsappNumber.trim().take(15),
            "email" to profile.email.trim().ifBlank { auth.currentUser?.email.orEmpty() }.take(160),
            "qualification" to profile.qualification.trim().take(200),
            "experienceYears" to profile.experienceYears.coerceIn(0, 80),
            "skills" to profile.skills.filter { it.isNotBlank() }.take(60),
            "languages" to profile.languages.filter { it.isNotBlank() }.take(25),
            "currentLocation" to cleanLocation,
            "city" to profile.city.trim().take(100),
            "state" to profile.state.trim().take(100),
            "address" to profile.address.trim().take(400),
            "availableFromTime" to profile.availableFromTime.trim().take(30),
            "availableToTime" to profile.availableToTime.trim().take(30),
            "availabilityTimeFrame" to cleanTimeFrame,
            "bio" to profile.bio.trim().take(4000),
            "profileImageUrl" to profile.profileImageUrl.trim().take(740_000),
            "startingPrice" to profile.startingPrice.coerceIn(100, 100_000),
            // Strictly private payout fields — never copied to /pandits
            "bankAccountHolderName" to profile.bankAccountHolderName.trim().take(120),
            "bankName" to profile.bankName.trim().take(120),
            "bankAccountNumber" to profile.bankAccountNumber.trim().take(32),
            "bankIfscCode" to profile.bankIfscCode.trim().uppercase().take(20),
            "upiId" to profile.upiId.trim().take(120),
            "upiLink" to profile.upiLink.trim().take(240),
            "bankVerified" to false,
            "upiVerified" to false,
            "verificationStatus" to "PENDING",
            "isLiveOnline" to false,
            "livePanditId" to safePanditId,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val publicPayload = mapOf(
            "id" to safePanditId,
            "panditUserId" to uid,
            "name" to cleanFull.take(120),
            "experienceYears" to profile.experienceYears.coerceIn(0, 80),
            "specializations" to profile.skills.filter { it.isNotBlank() }.take(40),
            "languages" to profile.languages.filter { it.isNotBlank() }.take(20),
            "city" to profile.city.trim().take(100),
            "state" to profile.state.trim().take(100),
            "currentLocation" to cleanLocation,
            "availabilityText" to "Pending Admin Approval",
            "availableTimeFrame" to cleanTimeFrame,
            "bio" to profile.bio.trim().take(2000),
            "startingPrice" to profile.startingPrice.coerceIn(100, 100_000),
            "imageUrl" to profile.profileImageUrl.trim().take(740_000),
            "active" to false,
            "isLiveOnline" to false,
            "isVerified" to false,
            "verificationStatus" to "PENDING",
            "rating" to 5.0,
            "reviewsCount" to 0,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        return try {
            val existingApp = applicationsCol().document(uid).get().await()
            if (!existingApp.exists()) {
                privatePayload["createdAt"] = FieldValue.serverTimestamp()
            }
            applicationsCol().document(uid).set(privatePayload).await()
            // Best-effort public draft mirror (strictly NO bank/UPI fields)
            runCatching {
                panditsCol().document(safePanditId).set(publicPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateLiveStatus(
        profile: PartnerProfile,
        goLive: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        if (profile.verificationStatus != PartnerVerificationStatus.APPROVED) {
            return Result.failure(IllegalStateException("Admin approval is required before going LIVE."))
        }
        val panditDocId = profile.livePanditId.ifBlank { "pandit_$uid" }
        return try {
            applicationsCol().document(uid).update(
                mapOf(
                    "isLiveOnline" to goLive,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            runCatching {
                panditsCol().document(panditDocId).update(
                    mapOf(
                        "isLiveOnline" to goLive,
                        "availabilityText" to if (goLive) "LIVE Online • Available Today" else "Offline • Available by Schedule",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateAvailability(
        profile: PartnerProfile,
        fromTime: String,
        toTime: String,
        city: String,
        state: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        val panditDocId = profile.livePanditId.ifBlank { "pandit_$uid" }
        val cleanCity = city.trim().take(100)
        val cleanState = state.trim().take(100)
        val location = listOf(cleanCity, cleanState).filter { it.isNotBlank() }.joinToString(", ").take(240)
        val timeFrame = "${fromTime.trim()} to ${toTime.trim()} • All Days".take(160)
        return try {
            applicationsCol().document(uid).update(
                mapOf(
                    "availableFromTime" to fromTime.trim().take(30),
                    "availableToTime" to toTime.trim().take(30),
                    "availabilityTimeFrame" to timeFrame,
                    "city" to cleanCity,
                    "state" to cleanState,
                    "currentLocation" to location,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (profile.verificationStatus == PartnerVerificationStatus.APPROVED) {
                runCatching {
                    panditsCol().document(panditDocId).update(
                        mapOf(
                            "availableTimeFrame" to timeFrame,
                            "city" to cleanCity,
                            "state" to cleanState,
                            "currentLocation" to location,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateBankAndUpiDetails(
        holderName: String,
        bankName: String,
        accountNumber: String,
        ifscCode: String,
        upiId: String,
        upiLink: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Please sign in first."))
        val updates = mapOf(
            "bankAccountHolderName" to holderName.trim().take(120),
            "bankName" to bankName.trim().take(120),
            "bankAccountNumber" to accountNumber.trim().take(32),
            "bankIfscCode" to ifscCode.trim().uppercase().take(20),
            "upiId" to upiId.trim().take(120),
            "upiLink" to upiLink.trim().take(240),
            "bankVerified" to false,
            "upiVerified" to false,
            "nameMatched" to false,
            "accountVerified" to false,
            "ifscVerified" to false,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        return try {
            applicationsCol().document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun respondToBooking(
        booking: PartnerBooking,
        verificationStatus: String,
        nextStatus: BookingStatus,
        samagriVerified: Boolean,
        arrivalTimeFrame: String,
        customNote: String
    ): Result<Unit> {
        val docId = sanitizeDocId(booking.bookingId, "TSS-PND")
        val cleanArrival = arrivalTimeFrame.trim().take(80)
        val combinedNote = buildString {
            if (cleanArrival.isNotBlank() && verificationStatus == "CONFIRMED") {
                append("Arrival Time Frame: ")
                append(cleanArrival)
                if (customNote.isNotBlank()) append("\n")
            }
            if (customNote.isNotBlank()) append(customNote.trim())
        }.take(500)

        return try {
            // Backward-compatible update payload: arrival time frame is stored in panditNote
            // so confirming works immediately even before updated firestore.rules are deployed.
            val reqUpdates = mutableMapOf<String, Any>(
                "panditVerificationStatus" to verificationStatus,
                "status" to nextStatus.name,
                "samagriVerified" to samagriVerified,
                "panditNote" to combinedNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (verificationStatus == "VERIFIED") {
                reqUpdates["verifiedAt"] = FieldValue.serverTimestamp()
            } else if (verificationStatus == "CONFIRMED") {
                reqUpdates["confirmedAt"] = FieldValue.serverTimestamp()
            }
            bookingRequestsCol().document(docId).update(reqUpdates).await()

            if (booking.customerId.isNotBlank()) {
                runCatching {
                    customerBookingsCol(booking.customerId).document(docId).update(
                        mapOf(
                            "status" to nextStatus.name,
                            "panditVerificationStatus" to verificationStatus,
                            "panditNote" to combinedNote,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val (title, msg) = when (verificationStatus) {
                    "CONFIRMED" -> {
                        val arrivalSuffix = if (cleanArrival.isNotBlank()) " • Arrival: $cleanArrival" else ""
                        "Puja Confirmed by ${booking.panditName}" to
                            "Shubh! ${booking.panditName} agreed & confirmed your ${booking.pujaType} on ${booking.preferredDate}$arrivalSuffix. ${if (customNote.isNotBlank()) "Note: ${customNote.trim()}" else ""}".trim()
                    }
                    "DECLINED" -> "Booking Update from ${booking.panditName}" to
                        "${booking.panditName} could not accept booking #$docId (${booking.pujaType}). ${if (customNote.isNotBlank()) "Reason: ${customNote.trim()}" else ""}".trim()
                    else -> "Puja Booking Updated #$docId" to
                        "${booking.panditName} marked your ${booking.pujaType} as ${nextStatus.labelEn}."
                }
                runCatching {
                    val notifId = sanitizeDocId("pnd_${verificationStatus.lowercase()}_${nextStatus.name.lowercase()}_$docId", "notif")
                    notificationsCol(booking.customerId).document(notifId).set(
                        mapOf(
                            "title" to title.take(120),
                            "message" to msg.take(500),
                            "category" to "Pandit Booking",
                            "bookingId" to docId,
                            "readFlag" to false,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String) {
        val uid = auth.currentUser?.uid ?: return
        runCatching {
            notificationsCol(uid).document(notificationId).update(
                mapOf(
                    "readFlag" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun markAllNotificationsRead(ids: List<String>) {
        val uid = auth.currentUser?.uid ?: return
        ids.forEach { id ->
            runCatching {
                notificationsCol(uid).document(id).update(
                    mapOf(
                        "readFlag" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
    }

    private fun parseInt(value: Any?, fallback: Int): Int = when (value) {
        is Number -> value.toInt()
        is String -> value.toIntOrNull() ?: fallback
        else -> fallback
    }

    private fun parseStringList(value: Any?): List<String> =
        (value as? List<*>)?.mapNotNull { (it as? String)?.trim()?.takeIf(String::isNotBlank) } ?: emptyList()

    private fun sanitizeDocId(raw: String, prefix: String): String {
        val clean = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        return clean.ifBlank { "${prefix}_${System.currentTimeMillis()}" }
    }

    private fun friendlyAuthError(e: Exception): String {
        val msg = e.message.orEmpty()
        return when {
            msg.contains("no user record", true) || msg.contains("INVALID_LOGIN_CREDENTIALS", true) ||
                msg.contains("credential is incorrect", true) -> "Invalid email or password. Please check and try again."
            msg.contains("already in use", true) -> "This email is already registered. Please use Login instead."
            msg.contains("badly formatted", true) -> "Please enter a valid email address."
            msg.contains("weak", true) -> "Password must be at least 6 characters long."
            msg.contains("network", true) -> "Network error. Please check your internet connection."
            else -> msg.ifBlank { "Authentication failed. Please try again." }
        }
    }
}
