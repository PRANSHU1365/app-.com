package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.roundToLong

class LocalProRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun <T> Flow<T>.logFirestoreErrors(uid: String, op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && auth.currentUser?.uid == uid) {
                handleFirestoreError(toLog, op, path)
            }
            throw error
        }

    // -------------------------------------------------------------------------
    // User Profile & Bootstrap
    // -------------------------------------------------------------------------

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        isBootstrappedAdmin: Boolean
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().ifBlank { "LocalPro User" }.take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email.take(120),
                    "phone" to "",
                    "city" to "Bengaluru",
                    "address" to "",
                    "latitude" to 12.9716,
                    "longitude" to 77.5946,
                    "role" to if (isBootstrappedAdmin) "admin" else "customer",
                    "accountStatus" to "active",
                    "favoriteProviderIds" to emptyList<String>(),
                    "darkMode" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        phone: String,
        city: String,
        address: String,
        latitude: Double? = null,
        longitude: Double? = null
    ): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val safeName = displayName.trim().take(80)
            require(safeName.isNotEmpty()) { "Name is required." }
            val updates = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "phone" to phone.trim().take(30),
                "city" to city.trim().take(80),
                "address" to address.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (latitude != null && longitude != null) {
                updates["latitude"] = latitude.coerceIn(-90.0, 90.0)
                updates["longitude"] = longitude.coerceIn(-180.0, 180.0)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleDarkMode(darkMode: Boolean): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf("darkMode" to darkMode, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateFavoriteProviders(favoriteIds: List<String>): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "favoriteProviderIds" to favoriteIds.distinct().take(50),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Categories
    // -------------------------------------------------------------------------

    fun observeActiveCategories(): Flow<List<ServiceCategory>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("categories")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "categories")
        )
    }

    fun observeAllCategoriesForAdmin(): Flow<List<ServiceCategory>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("categories")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "categories")
        )
    }

    suspend fun addCategory(
        name: String,
        description: String,
        iconKey: String,
        basePrice: Long,
        sortOrder: Long
    ): Result<Unit> {
        val cleanName = name.trim().take(60)
        val slug = cleanName.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-').ifBlank { "service" }
        val docId = "cat_${slug.replace('-', '_')}_${System.currentTimeMillis() % 10000}"
        val path = "categories/$docId"
        return try {
            requireUserId()
            require(cleanName.length >= 2) { "Category name must be at least 2 characters." }
            val payload = mapOf(
                "name" to cleanName,
                "slug" to slug.take(60),
                "description" to description.trim().take(200),
                "iconKey" to iconKey.ifBlank { "build" }.take(40),
                "basePrice" to basePrice.coerceIn(0L, 100000L),
                "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("categories").document(docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCategoryActive(categoryId: String, active: Boolean): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCategory(categoryId: String): Result<Unit> {
        val path = "categories/$categoryId"
        return try {
            requireUserId()
            db.collection("categories").document(categoryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Service Providers
    // -------------------------------------------------------------------------

    fun observeApprovedProviders(): Flow<List<ServiceProvider>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("providers")
                .whereEqualTo("approvalStatus", "approved")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceProvider::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.ratingAvg }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "providers")
        )
    }

    fun observeMyProviders(userId: String): Flow<List<ServiceProvider>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("providers")
                .whereEqualTo("ownerUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceProvider::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .logFirestoreErrors(uid, OperationType.LIST, "providers")
        )
    }

    fun observeAllProvidersForAdmin(): Flow<List<ServiceProvider>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("providers")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ServiceProvider::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "providers")
        )
    }

    suspend fun registerProvider(
        businessName: String,
        ownerName: String,
        categoryId: String,
        categoryName: String,
        bio: String,
        city: String,
        serviceArea: String,
        latitude: Double,
        longitude: Double,
        baseRate: Long,
        experienceYears: Long,
        workingHours: String,
        photoKey: String,
        verificationDocName: String,
        services: List<ProviderServiceOffering>
    ): Result<String> {
        var path = "providers"
        return try {
            val uid = requireUserId()
            require(businessName.trim().length >= 2) { "Business name must be at least 2 characters." }
            require(ownerName.trim().length >= 2) { "Owner name must be at least 2 characters." }
            val docRef = db.collection("providers").document()
            path = docRef.path
            val payload = mapOf(
                "ownerUid" to uid,
                "businessName" to businessName.trim().take(80),
                "ownerName" to ownerName.trim().take(80),
                "categoryId" to categoryId.ifBlank { "cat_electricians" },
                "categoryName" to categoryName.trim().ifBlank { "General" }.take(60),
                "bio" to bio.trim().take(500),
                "city" to city.trim().ifBlank { "Bengaluru" }.take(80),
                "serviceArea" to serviceArea.trim().take(120),
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "baseRate" to baseRate.coerceIn(0L, 500000L),
                "experienceYears" to experienceYears.coerceIn(0L, 80L),
                "workingHours" to workingHours.trim().ifBlank { "09:00 AM - 08:00 PM" }.take(120),
                "available" to true,
                "approvalStatus" to "pending",
                "ratingAvg" to 0.0,
                "reviewCount" to 0L,
                "completedJobs" to 0L,
                "photoKey" to photoKey.take(200),
                "verificationDocName" to verificationDocName.take(200),
                "verificationSubmitted" to verificationDocName.isNotBlank(),
                "services" to services.take(20).map { it.toMap() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            sendNotification(
                targetUid = uid,
                title = "Provider Application Received",
                body = "${businessName.trim()} is submitted for admin verification.",
                type = "system",
                relatedId = docRef.id
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProviderDetails(
        providerId: String,
        workingHours: String? = null,
        available: Boolean? = null,
        bio: String? = null,
        photoKey: String? = null,
        verificationDocName: String? = null,
        services: List<ProviderServiceOffering>? = null
    ): Result<Unit> {
        val path = "providers/$providerId"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            workingHours?.let { updates["workingHours"] = it.trim().take(120) }
            available?.let { updates["available"] = it }
            bio?.let { updates["bio"] = it.trim().take(500) }
            photoKey?.let { updates["photoKey"] = it.take(200) }
            verificationDocName?.let {
                updates["verificationDocName"] = it.take(200)
                updates["verificationSubmitted"] = it.isNotBlank()
            }
            services?.let { list ->
                updates["services"] = list.take(20).map { it.toMap() }
                list.minOfOrNull { it.price }?.let { minPrice ->
                    updates["baseRate"] = minPrice.coerceIn(0L, 500000L)
                }
            }
            db.collection("providers").document(providerId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetProviderApproval(provider: ServiceProvider, status: String): Result<Unit> {
        val path = "providers/${provider.id}"
        return try {
            requireUserId()
            db.collection("providers").document(provider.id).update(
                mapOf("approvalStatus" to status, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            sendNotification(
                targetUid = provider.ownerUid,
                title = "Provider Verification: ${status.replaceFirstChar { it.uppercase() }}",
                body = "${provider.businessName} status updated to $status.",
                type = "system",
                relatedId = provider.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Bookings & Payments
    // -------------------------------------------------------------------------

    fun observeCustomerBookings(userId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("bookings")
                .whereEqualTo("customerUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "bookings")
        )
    }

    fun observeProviderBookings(userId: String): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("bookings")
                .whereEqualTo("providerOwnerUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "bookings")
        )
    }

    fun observeAllBookingsForAdmin(): Flow<List<Booking>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("bookings")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Booking::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "bookings")
        )
    }

    suspend fun createBooking(
        provider: ServiceProvider,
        customerName: String,
        customerPhone: String,
        serviceAddress: String,
        serviceName: String,
        serviceAmount: Long,
        scheduledDate: String,
        scheduledTime: String,
        notes: String,
        commissionRate: Double,
        paymentMethod: String,
        paymentStatus: String,
        paymentReference: String
    ): Result<String> {
        var path = "bookings"
        return try {
            val uid = requireUserId()
            require(serviceAddress.trim().length >= 2) { "Service address is required." }
            val safeAmount = serviceAmount.coerceIn(0L, 500000L)
            val safeRate = commissionRate.coerceIn(0.0, 50.0)
            val commission = ((safeAmount * safeRate) / 100.0).roundToLong().coerceIn(0L, 250000L)
            val payout = (safeAmount - commission).coerceAtLeast(0L)
            val docRef = db.collection("bookings").document()
            path = docRef.path
            val payload = mapOf(
                "customerUid" to uid,
                "customerName" to customerName.trim().ifBlank { "Customer" }.take(80),
                "customerPhone" to customerPhone.trim().take(30),
                "serviceAddress" to serviceAddress.trim().take(220),
                "providerId" to provider.id,
                "providerOwnerUid" to provider.ownerUid,
                "providerName" to provider.businessName.take(80),
                "categoryName" to provider.categoryName.take(60),
                "serviceName" to serviceName.trim().take(100),
                "scheduledDate" to scheduledDate.trim().take(30),
                "scheduledTime" to scheduledTime.trim().take(30),
                "notes" to notes.trim().take(400),
                "status" to "pending",
                "serviceAmount" to safeAmount,
                "commissionRate" to safeRate,
                "platformCommission" to commission,
                "providerPayout" to payout,
                "paymentMethod" to paymentMethod,
                "paymentStatus" to paymentStatus,
                "paymentReference" to paymentReference.take(80),
                "reviewed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            sendNotification(
                targetUid = uid,
                title = "Booking Requested",
                body = "$serviceName with ${provider.businessName} on $scheduledDate at $scheduledTime.",
                type = "booking",
                relatedId = docRef.id
            )
            if (provider.ownerUid != uid) {
                sendNotification(
                    targetUid = provider.ownerUid,
                    title = "New Booking Request",
                    body = "${customerName.ifBlank { "A customer" }} booked $serviceName for $scheduledDate ($scheduledTime).",
                    type = "booking",
                    relatedId = docRef.id
                )
            }
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelBooking(booking: Booking): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            val nextPaymentStatus = if (booking.paymentStatus == "paid") "refund_requested" else booking.paymentStatus
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "status" to "cancelled",
                    "paymentStatus" to nextPaymentStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotification(
                targetUid = uid,
                title = "Booking Cancelled",
                body = if (nextPaymentStatus == "refund_requested") {
                    "${booking.serviceName} cancelled. Refund request sent to admin."
                } else {
                    "${booking.serviceName} with ${booking.providerName} was cancelled."
                },
                type = "booking",
                relatedId = booking.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun payBooking(
        booking: Booking,
        paymentMethod: String,
        paymentReference: String
    ): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "paymentMethod" to paymentMethod,
                    "paymentStatus" to "paid",
                    "paymentReference" to paymentReference.take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotification(
                targetUid = uid,
                title = "Payment Confirmed",
                body = "Paid ${com.example.util.Formatters.formatInr(booking.serviceAmount)} via ${paymentMethod.uppercase()} (Ref: $paymentReference).",
                type = "payment",
                relatedId = booking.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun providerUpdateBookingStatus(booking: Booking, newStatus: String): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            requireUserId()
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newStatus == "completed" && booking.paymentMethod == "cod" && booking.paymentStatus == "unpaid") {
                updates["paymentStatus"] = "paid"
            }
            db.collection("bookings").document(booking.id).update(updates).await()
            if (newStatus == "completed") {
                runCatching {
                    db.collection("providers").document(booking.providerId).update(
                        mapOf(
                            "completedJobs" to FieldValue.increment(1),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            sendNotification(
                targetUid = booking.customerUid,
                title = "Booking ${com.example.util.Formatters.bookingStatusLabel(newStatus)}",
                body = "${booking.providerName} updated ${booking.serviceName} to ${com.example.util.Formatters.bookingStatusLabel(newStatus)}.",
                type = "booking",
                relatedId = booking.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminProcessRefund(booking: Booking): Result<Unit> {
        val path = "bookings/${booking.id}"
        return try {
            requireUserId()
            db.collection("bookings").document(booking.id).update(
                mapOf(
                    "paymentStatus" to "refunded",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotification(
                targetUid = booking.customerUid,
                title = "Refund Processed",
                body = "Refund of ${com.example.util.Formatters.formatInr(booking.serviceAmount)} for ${booking.serviceName} has been issued.",
                type = "payment",
                relatedId = booking.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Booking Chat Messages
    // -------------------------------------------------------------------------

    fun observeBookingMessages(booking: Booking, currentUserId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "bookings/${booking.id}/messages"
        val filterField = if (booking.customerUid == currentUserId) "customerUid" else "providerOwnerUid"
        emitAll(
            db.collection("bookings").document(booking.id).collection("messages")
                .whereEqualTo(filterField, currentUserId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun sendChatMessage(
        booking: Booking,
        senderName: String,
        senderRole: String,
        text: String
    ): Result<Unit> {
        val cleanText = text.trim().take(1000)
        val path = "bookings/${booking.id}/messages"
        return try {
            val uid = requireUserId()
            require(cleanText.isNotEmpty()) { "Message cannot be empty." }
            val docRef = db.collection("bookings").document(booking.id).collection("messages").document()
            val payload = mapOf(
                "senderUid" to uid,
                "senderName" to senderName.trim().ifBlank { "User" }.take(80),
                "senderRole" to senderRole,
                "customerUid" to booking.customerUid,
                "providerOwnerUid" to booking.providerOwnerUid,
                "text" to cleanText,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Reviews
    // -------------------------------------------------------------------------

    fun observeVisibleReviews(): Flow<List<Review>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("reviews")
                .whereEqualTo("visible", true)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "reviews")
        )
    }

    suspend fun submitReview(
        booking: Booking,
        provider: ServiceProvider?,
        customerName: String,
        rating: Long,
        comment: String
    ): Result<Unit> {
        var path = "reviews"
        return try {
            val uid = requireUserId()
            val safeRating = rating.coerceIn(1L, 5L)
            val docRef = db.collection("reviews").document()
            path = docRef.path
            val payload = mapOf(
                "bookingId" to booking.id,
                "providerId" to booking.providerId,
                "providerName" to booking.providerName.take(80),
                "customerUid" to uid,
                "customerName" to customerName.trim().ifBlank { "Verified Customer" }.take(80),
                "rating" to safeRating,
                "comment" to comment.trim().take(600),
                "visible" to true,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()

            // Mark booking as reviewed
            db.collection("bookings").document(booking.id).update(
                mapOf("reviewed" to true, "updatedAt" to FieldValue.serverTimestamp())
            ).await()

            // Update provider rating average & count
            if (provider != null) {
                val newCount = provider.reviewCount + 1
                val newAvg = (((provider.ratingAvg * provider.reviewCount) + safeRating) / newCount)
                    .coerceIn(1.0, 5.0)
                runCatching {
                    db.collection("providers").document(provider.id).update(
                        mapOf(
                            "ratingAvg" to (Math.round(newAvg * 10.0) / 10.0),
                            "reviewCount" to newCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Notifications
    // -------------------------------------------------------------------------

    fun observeNotifications(userId: String): Flow<List<NotificationItem>> = flow {
        val uid = requireUserId()
        val path = "users/$userId/notifications"
        emitAll(
            db.collection("users").document(userId).collection("notifications")
                .snapshots()
                .map { snap ->
                    snap.toObjects(NotificationItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun sendNotification(
        targetUid: String,
        title: String,
        body: String,
        type: String = "system",
        relatedId: String = ""
    ): Result<Unit> {
        val path = "users/$targetUid/notifications"
        return try {
            val senderUid = requireUserId()
            val docRef = db.collection("users").document(targetUid).collection("notifications").document()
            val payload = mapOf(
                "senderUid" to senderUid,
                "title" to title.trim().take(100),
                "body" to body.trim().take(300),
                "type" to type,
                "relatedId" to relatedId.take(128),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var path = "users/unknown/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/notifications/$notificationId"
            db.collection("users").document(uid).collection("notifications")
                .document(notificationId)
                .update(mapOf("read" to true))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> {
        var path = "users/unknown/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            path = "users/$uid/notifications/$notificationId"
            db.collection("users").document(uid).collection("notifications")
                .document(notificationId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Complaints & Support
    // -------------------------------------------------------------------------

    fun observeUserComplaints(userId: String): Flow<List<Complaint>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("complaints")
                .whereEqualTo("userUid", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "complaints")
        )
    }

    fun observeAllComplaintsForAdmin(): Flow<List<Complaint>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("complaints")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "complaints")
        )
    }

    suspend fun submitComplaint(
        userName: String,
        bookingId: String,
        subject: String,
        description: String,
        category: String
    ): Result<Unit> {
        var path = "complaints"
        return try {
            val uid = requireUserId()
            require(subject.trim().length >= 2) { "Subject must be at least 2 characters." }
            require(description.trim().length >= 5) { "Please provide at least 5 characters of details." }
            val docRef = db.collection("complaints").document()
            path = docRef.path
            val payload = mapOf(
                "userUid" to uid,
                "userName" to userName.trim().ifBlank { "Customer" }.take(80),
                "bookingId" to bookingId.trim().take(128),
                "subject" to subject.trim().take(120),
                "description" to description.trim().take(1000),
                "category" to category,
                "status" to "open",
                "adminResponse" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            sendNotification(
                targetUid = uid,
                title = "Support Ticket Opened",
                body = "We received your ticket: ${subject.trim().take(60)}.",
                type = "support",
                relatedId = docRef.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveComplaint(
        complaint: Complaint,
        status: String,
        adminResponse: String
    ): Result<Unit> {
        val path = "complaints/${complaint.id}"
        return try {
            requireUserId()
            db.collection("complaints").document(complaint.id).update(
                mapOf(
                    "status" to status,
                    "adminResponse" to adminResponse.trim().take(600),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            sendNotification(
                targetUid = complaint.userUid,
                title = "Support Update: ${status.replaceFirstChar { it.uppercase() }}",
                body = adminResponse.trim().ifBlank { "Your support ticket status was updated." }.take(200),
                type = "support",
                relatedId = complaint.id
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // -------------------------------------------------------------------------
    // Admin Users & Platform Settings & Demo Seeding
    // -------------------------------------------------------------------------

    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection("users")
                .snapshots()
                .map { snap ->
                    snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .logFirestoreErrors(uid, OperationType.LIST, "users")
        )
    }

    suspend fun adminSetUserStatus(userId: String, accountStatus: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            requireUserId()
            db.collection("users").document(userId).update(
                mapOf("accountStatus" to accountStatus, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observePlatformSettings(): Flow<PlatformSettings> = flow {
        val uid = requireUserId()
        val path = "platform_settings/config"
        emitAll(
            db.collection("platform_settings").document("config")
                .snapshots()
                .map { snap ->
                    snap.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        ?: PlatformSettings()
                }
                .logFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun adminUpdatePlatformSettings(
        commissionPercent: Double,
        supportPhone: String,
        supportEmail: String,
        upiMerchantId: String
    ): Result<Unit> {
        val path = "platform_settings/config"
        return try {
            requireUserId()
            val payload = mapOf(
                "commissionPercent" to commissionPercent.coerceIn(0.0, 50.0),
                "supportPhone" to supportPhone.trim().take(30),
                "supportEmail" to supportEmail.trim().take(100),
                "upiMerchantId" to upiMerchantId.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("platform_settings").document("config").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedDemoMarketplace(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val batch = db.batch()
            // 1. Platform Settings
            batch.set(
                db.collection("platform_settings").document("config"),
                mapOf(
                    "commissionPercent" to 12.0,
                    "supportPhone" to "+91 1800-120-5500",
                    "supportEmail" to "support@localpro.app",
                    "upiMerchantId" to "localpro.pay@icici",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            // 2. All 12 Service Categories
            SeedData.defaultCategories.forEach { cat ->
                batch.set(db.collection("categories").document(cat.id), SeedData.categoryToMap(cat))
            }
            // 3. 10 Verified Service Providers
            SeedData.defaultProviders(uid).forEach { prov ->
                batch.set(db.collection("providers").document(prov.id), SeedData.providerToMap(prov))
            }
            // 4. Sample completed booking & verified review for analytics + testing
            val demoBookingId = "demo_booking_completed_1"
            batch.set(
                db.collection("bookings").document(demoBookingId),
                mapOf(
                    "customerUid" to uid,
                    "customerName" to (auth.currentUser?.displayName ?: "Demo Customer").take(80),
                    "customerPhone" to "+91 9876543210",
                    "serviceAddress" to "42 100ft Road, Indiranagar, Bengaluru",
                    "providerId" to "prov_arcticair",
                    "providerOwnerUid" to "demo_prov_ac",
                    "providerName" to "ArcticAir Climate Care",
                    "categoryName" to "AC Repair",
                    "serviceName" to "Foam-Jet Split AC Service",
                    "scheduledDate" to "2026-12-06",
                    "scheduledTime" to "11:00 AM",
                    "notes" to "Master bedroom split AC",
                    "status" to "completed",
                    "serviceAmount" to 599L,
                    "commissionRate" to 12.0,
                    "platformCommission" to 72L,
                    "providerPayout" to 527L,
                    "paymentMethod" to "upi",
                    "paymentStatus" to "paid",
                    "paymentReference" to "UPI-LP-884210",
                    "reviewed" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("bookings").document("demo_booking_active_2"),
                mapOf(
                    "customerUid" to uid,
                    "customerName" to (auth.currentUser?.displayName ?: "Demo Customer").take(80),
                    "customerPhone" to "+91 9876543210",
                    "serviceAddress" to "42 100ft Road, Indiranagar, Bengaluru",
                    "providerId" to "prov_sparkfix",
                    "providerOwnerUid" to uid,
                    "providerName" to "SparkFix Electricals",
                    "categoryName" to "Electricians",
                    "serviceName" to "Ceiling Fan Installation",
                    "scheduledDate" to "2026-12-10",
                    "scheduledTime" to "02:30 PM",
                    "notes" to "New BLDC fan in living room",
                    "status" to "accepted",
                    "serviceAmount" to 349L,
                    "commissionRate" to 12.0,
                    "platformCommission" to 42L,
                    "providerPayout" to 307L,
                    "paymentMethod" to "cod",
                    "paymentStatus" to "unpaid",
                    "paymentReference" to "",
                    "reviewed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection("reviews").document("demo_review_1"),
                mapOf(
                    "bookingId" to demoBookingId,
                    "providerId" to "prov_arcticair",
                    "providerName" to "ArcticAir Climate Care",
                    "customerUid" to uid,
                    "customerName" to (auth.currentUser?.displayName ?: "Verified Customer").take(80),
                    "rating" to 5L,
                    "comment" to "Arrived right on time with foam jet kit. AC cools like brand new!",
                    "visible" to true,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            sendNotification(
                targetUid = uid,
                title = "Welcome to LocalPro!",
                body = "12 service categories and 10 verified nearby professionals are ready to book.",
                type = "system",
                relatedId = ""
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seedDemoMarketplace")
            Result.failure(e)
        }
    }
}
