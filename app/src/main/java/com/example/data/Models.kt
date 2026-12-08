package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class WorkspaceMode(val label: String) {
    CUSTOMER("Customer"),
    PROVIDER("Provider"),
    ADMIN("Admin")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val city: String = "Bengaluru",
    val address: String = "",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val role: String = "customer",
    val accountStatus: String = "active",
    val favoriteProviderIds: List<String> = emptyList(),
    val darkMode: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ServiceCategory(
    @DocumentId val id: String = "",
    val name: String = "",
    val slug: String = "",
    val description: String = "",
    val iconKey: String = "build",
    val basePrice: Long = 299L,
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProviderServiceOffering(
    val name: String = "",
    val price: Long = 0L,
    val durationMins: Long = 45L,
    val description: String = ""
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name,
        "price" to price,
        "durationMins" to durationMins,
        "description" to description
    )
}

@Keep
@IgnoreExtraProperties
data class ServiceProvider(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val businessName: String = "",
    val ownerName: String = "",
    val categoryId: String = "",
    val categoryName: String = "",
    val bio: String = "",
    val city: String = "Bengaluru",
    val serviceArea: String = "",
    val latitude: Double = 12.9716,
    val longitude: Double = 77.5946,
    val baseRate: Long = 349L,
    val experienceYears: Long = 3L,
    val workingHours: String = "08:00 AM - 08:00 PM",
    val available: Boolean = true,
    val approvalStatus: String = "pending",
    val ratingAvg: Double = 0.0,
    val reviewCount: Long = 0L,
    val completedJobs: Long = 0L,
    val photoKey: String = "showcase",
    val verificationDocName: String = "",
    val verificationSubmitted: Boolean = false,
    val services: List<ProviderServiceOffering> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Booking(
    @DocumentId val id: String = "",
    val customerUid: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val serviceAddress: String = "",
    val providerId: String = "",
    val providerOwnerUid: String = "",
    val providerName: String = "",
    val categoryName: String = "",
    val serviceName: String = "",
    val scheduledDate: String = "",
    val scheduledTime: String = "",
    val notes: String = "",
    val status: String = "pending",
    val serviceAmount: Long = 0L,
    val commissionRate: Double = 12.0,
    val platformCommission: Long = 0L,
    val providerPayout: Long = 0L,
    val paymentMethod: String = "cod",
    val paymentStatus: String = "unpaid",
    val paymentReference: String = "",
    val reviewed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "customer",
    val customerUid: String = "",
    val providerOwnerUid: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val providerId: String = "",
    val providerName: String = "",
    val customerUid: String = "",
    val customerName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val visible: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NotificationItem(
    @DocumentId val id: String = "",
    val senderUid: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "booking",
    val relatedId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val userUid: String = "",
    val userName: String = "",
    val bookingId: String = "",
    val subject: String = "",
    val description: String = "",
    val category: String = "service_quality",
    val status: String = "open",
    val adminResponse: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "config",
    val commissionPercent: Double = 12.0,
    val supportPhone: String = "+91 1800-120-5500",
    val supportEmail: String = "support@localpro.app",
    val upiMerchantId: String = "localpro.pay@icici",
    @ServerTimestamp val updatedAt: Timestamp? = null
)
