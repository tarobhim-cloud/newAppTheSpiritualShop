package com.thespiritualshop.panditji.data

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class PartnerVerificationStatus(val labelEn: String, val labelHi: String) {
    PENDING("Under Admin Review", "एडमिन समीक्षा में"),
    APPROVED("Approved & Verified", "स्वीकृत व सत्यापित"),
    REJECTED("Action Required", "सुधार आवश्यक");

    fun label(isHindi: Boolean): String = if (isHindi) labelHi else labelEn
}

enum class BookingStatus(val labelEn: String, val labelHi: String) {
    UPCOMING("Pending", "नया अनुरोध"),
    CONFIRMED("Confirmed", "कन्फर्म"),
    COMPLETED("Completed", "पूर्ण"),
    CANCELLED("Declined / Cancelled", "रद्द");

    fun label(isHindi: Boolean): String = if (isHindi) labelHi else labelEn
}

enum class SamagriOption(val labelEn: String, val labelHi: String) {
    PANDIT_ONLY("Pandit Ji Only", "केवल पंडित जी"),
    PANDIT_PLUS_SAMAGRI("Pandit Ji + Puja Samagri", "पंडित जी + पूजन सामग्री"),
    COMPLETE_ARRANGEMENT("Complete Puja Arrangement", "सम्पूर्ण पूजा व्यवस्था");

    fun label(isHindi: Boolean): String = if (isHindi) labelHi else labelEn
}

enum class PujaLocationPreference(val labelEn: String, val labelHi: String) {
    HOME("Home", "घर"),
    TEMPLE("Temple", "मंदिर"),
    OTHER("Other Venue", "अन्य स्थान");

    fun label(isHindi: Boolean): String = if (isHindi) labelHi else labelEn
}

data class PartnerProfile(
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val dateOfBirth: String = "01/01/1990",
    val gender: String = "Male",
    val mobile: String = "",
    val whatsappNumber: String = "",
    val email: String = "",
    val qualification: String = "",
    val experienceYears: Int = 5,
    val skills: List<String> = emptyList(),
    val languages: List<String> = emptyList(),
    val currentLocation: String = "",
    val city: String = "",
    val state: String = "",
    val address: String = "",
    val availableFromTime: String = "06:00 AM",
    val availableToTime: String = "09:00 PM",
    val availabilityTimeFrame: String = "06:00 AM to 09:00 PM • All Days",
    val bio: String = "",
    val profileImageUrl: String = "",
    val startingPrice: Int = 2100,
    // Strictly Private Payout / Bank & UPI Details (never copied to public /pandits)
    val bankAccountHolderName: String = "",
    val bankName: String = "",
    val bankAccountNumber: String = "",
    val bankIfscCode: String = "",
    val upiId: String = "",
    val upiLink: String = "",
    val bankVerified: Boolean = false,
    val upiVerified: Boolean = false,
    val nameMatched: Boolean = false,
    val accountVerified: Boolean = false,
    val ifscVerified: Boolean = false,
    val verificationStatus: PartnerVerificationStatus = PartnerVerificationStatus.PENDING,
    val isLiveOnline: Boolean = false,
    val livePanditId: String = "",
    val adminNotes: String = ""
) {
    val fullName: String
        get() = listOf(firstName.trim(), lastName.trim()).filter { it.isNotBlank() }.joinToString(" ")
            .ifBlank { "Pandit Ji" }

    val hasBankDetails: Boolean
        get() = bankAccountHolderName.isNotBlank() && bankAccountNumber.isNotBlank() && bankIfscCode.isNotBlank()

    val hasUpiDetails: Boolean
        get() = upiId.isNotBlank() || upiLink.isNotBlank()
}

data class PartnerBooking(
    val bookingId: String = "",
    val customerId: String = "",
    val panditId: String = "",
    val panditUserId: String = "",
    val panditName: String = "",
    val customerName: String = "",
    val mobile: String = "",
    val email: String = "",
    val pujaType: String = "",
    val preferredDate: String = "",
    val preferredTime: String = "",
    val city: String = "",
    val state: String = "",
    val pinCode: String = "",
    val address: String = "",
    val participants: String = "",
    val languagePreference: String = "",
    val specialRequirements: String = "",
    val locationPreference: PujaLocationPreference = PujaLocationPreference.HOME,
    val samagriOption: SamagriOption = SamagriOption.PANDIT_PLUS_SAMAGRI,
    val samagriDetails: String = "",
    val samagriVerified: Boolean = false,
    val panditCharges: Int = 0,
    val samagriCharges: Int = 0,
    val serviceCharges: Int = 0,
    val totalAmount: Int = 0,
    val bookingDate: String = "",
    val status: BookingStatus = BookingStatus.UPCOMING,
    val panditVerificationStatus: String = "PENDING",
    val panditNote: String = "",
    val arrivalTimeFrame: String = "",
    val createdAtMillis: Long = 0L
) {
    val dakshinaAmount: Int
        get() = if (panditCharges > 0) panditCharges else totalAmount

    val isActionPending: Boolean
        get() = status == BookingStatus.UPCOMING &&
            (panditVerificationStatus == "PENDING" || panditVerificationStatus == "VERIFIED")

    val isEarningCounted: Boolean
        get() = status == BookingStatus.CONFIRMED || status == BookingStatus.COMPLETED

    val isCompleted: Boolean
        get() = status == BookingStatus.COMPLETED

    val displayArrivalTime: String
        get() {
            if (arrivalTimeFrame.isNotBlank()) return arrivalTimeFrame
            val match = Regex("Arrival Time Frame:\\s*([^\\n]+)", RegexOption.IGNORE_CASE)
                .find(panditNote)
            return match?.groupValues?.getOrNull(1)?.trim().orEmpty()
        }

    fun parsedYearMonthDay(): Triple<Int, Int, Int>? {
        val candidates = listOf(preferredDate, bookingDate)
        val patterns = listOf(
            "dd MMM yyyy", "d MMM yyyy",
            "dd/MM/yyyy", "d/M/yyyy",
            "yyyy-MM-dd", "dd-MM-yyyy", "d-M-yyyy",
            "MMM dd, yyyy", "MMMM dd, yyyy"
        )
        for (raw in candidates) {
            val cleaned = raw.trim()
            if (cleaned.isBlank()) continue
            for (pattern in patterns) {
                try {
                    val sdf = SimpleDateFormat(pattern, Locale.ENGLISH)
                    sdf.isLenient = false
                    val parsed: Date = sdf.parse(cleaned) ?: continue
                    val cal = Calendar.getInstance().apply { time = parsed }
                    return Triple(
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH)
                    )
                } catch (_: Exception) {
                }
            }
        }
        if (createdAtMillis > 0L) {
            val cal = Calendar.getInstance().apply { timeInMillis = createdAtMillis }
            return Triple(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH)
            )
        }
        return null
    }
}

data class PartnerNotification(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val category: String = "",
    val bookingId: String = "",
    val readFlag: Boolean = false,
    val createdAtMillis: Long = 0L
)

object PartnerCatalogDefaults {
    val pujaSkills = listOf(
        "Griha Pravesh", "Satyanarayan Katha", "Rudrabhishek", "Ganesh Puja",
        "Lakshmi Puja", "Havan / Yagya", "Navgraha Shanti", "Vastu Puja",
        "Marriage / Vivah", "Mundan Sanskar", "Namkaran", "Kaal Sarp Dosh",
        "Sundarkand Path", "Durga Saptashati", "Mahamrityunjaya Jaap", "Kundli & Jyotish"
    )

    val languages = listOf(
        "Hindi", "Sanskrit", "English", "Marathi", "Gujarati",
        "Bengali", "Tamil", "Telugu", "Kannada", "Punjabi"
    )

    val arrivalTimeSlots = listOf(
        "06:00 AM - 08:00 AM",
        "08:00 AM - 10:00 AM",
        "10:00 AM - 12:00 PM",
        "12:00 PM - 02:00 PM",
        "03:00 PM - 05:00 PM",
        "05:00 PM - 07:00 PM",
        "07:00 PM - 09:00 PM"
    )

    val availableFromOptions = listOf(
        "05:00 AM", "06:00 AM", "07:00 AM", "08:00 AM", "09:00 AM", "10:00 AM"
    )

    val availableToOptions = listOf(
        "06:00 PM", "07:00 PM", "08:00 PM", "09:00 PM", "10:00 PM", "11:00 PM"
    )
}
