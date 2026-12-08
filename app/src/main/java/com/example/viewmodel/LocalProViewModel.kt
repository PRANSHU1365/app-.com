package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.Booking
import com.example.data.ChatMessage
import com.example.data.Complaint
import com.example.data.LocalProRepository
import com.example.data.NotificationItem
import com.example.data.PlatformSettings
import com.example.data.ProviderServiceOffering
import com.example.data.Review
import com.example.data.ServiceCategory
import com.example.data.ServiceProvider
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WorkspaceMode
import com.example.util.DetectedLocation
import com.example.util.LocationHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ProviderSortMode(val label: String) {
    RATING("Top Rated"),
    PRICE_LOW("Price: Low to High"),
    DISTANCE("Nearest"),
    JOBS("Most Booked")
}

data class SearchFilterState(
    val query: String = "",
    val categoryId: String? = null,
    val maxPrice: Long = 10000L,
    val minRating: Double = 0.0,
    val availableOnly: Boolean = false,
    val sortMode: ProviderSortMode = ProviderSortMode.RATING
)

data class BookingDraft(
    val provider: ServiceProvider? = null,
    val serviceName: String = "",
    val serviceAmount: Long = 0L,
    val scheduledDate: String = "2026-12-10",
    val scheduledTime: String = "10:00 AM",
    val customerName: String = "",
    val customerPhone: String = "",
    val serviceAddress: String = "",
    val notes: String = ""
)

class LocalProViewModel(
    private val repository: LocalProRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserName: String,
    val isAdminUser: Boolean
) : ViewModel() {

    private companion object {
        const val TAG = "LocalProVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    private val _workspaceMode = MutableStateFlow(WorkspaceMode.CUSTOMER)
    val workspaceMode: StateFlow<WorkspaceMode> = _workspaceMode.asStateFlow()

    private val _searchFilter = MutableStateFlow(SearchFilterState())
    val searchFilter: StateFlow<SearchFilterState> = _searchFilter.asStateFlow()

    private val _bookingDraft = MutableStateFlow(BookingDraft())
    val bookingDraft: StateFlow<BookingDraft> = _bookingDraft.asStateFlow()

    private val _selectedLocation = MutableStateFlow(LocationHelper.popularCities.first())
    val selectedLocation: StateFlow<DetectedLocation> = _selectedLocation.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    // Core Real-Time Firestore Streams
    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    val categories: StateFlow<UiState<List<ServiceCategory>>> =
        repository.observeActiveCategories().toUiState("categories")

    val approvedProviders: StateFlow<UiState<List<ServiceProvider>>> =
        repository.observeApprovedProviders().toUiState("providers")

    val myProviders: StateFlow<UiState<List<ServiceProvider>>> =
        repository.observeMyProviders(currentUserId).toUiState("my provider listing")

    val customerBookings: StateFlow<UiState<List<Booking>>> =
        repository.observeCustomerBookings(currentUserId).toUiState("bookings")

    val providerBookings: StateFlow<UiState<List<Booking>>> =
        repository.observeProviderBookings(currentUserId).toUiState("provider bookings")

    val visibleReviews: StateFlow<UiState<List<Review>>> =
        repository.observeVisibleReviews().toUiState("reviews")

    val notifications: StateFlow<UiState<List<NotificationItem>>> =
        repository.observeNotifications(currentUserId).toUiState("notifications")

    val userComplaints: StateFlow<UiState<List<Complaint>>> =
        repository.observeUserComplaints(currentUserId).toUiState("support tickets")

    val platformSettings: StateFlow<UiState<PlatformSettings>> =
        repository.observePlatformSettings().toUiState("platform settings")

    // Admin Streams (only attached when authenticated user is verified admin)
    val adminAllUsers: StateFlow<UiState<List<UserProfile>>> =
        (if (isAdminUser) repository.observeAllUsersForAdmin() else flowOf(emptyList()))
            .toUiState("all users")

    val adminAllCategories: StateFlow<UiState<List<ServiceCategory>>> =
        (if (isAdminUser) repository.observeAllCategoriesForAdmin() else flowOf(emptyList()))
            .toUiState("all categories")

    val adminAllProviders: StateFlow<UiState<List<ServiceProvider>>> =
        (if (isAdminUser) repository.observeAllProvidersForAdmin() else flowOf(emptyList()))
            .toUiState("all providers")

    val adminAllBookings: StateFlow<UiState<List<Booking>>> =
        (if (isAdminUser) repository.observeAllBookingsForAdmin() else flowOf(emptyList()))
            .toUiState("all bookings")

    val adminAllComplaints: StateFlow<UiState<List<Complaint>>> =
        (if (isAdminUser) repository.observeAllComplaintsForAdmin() else flowOf(emptyList()))
            .toUiState("all complaints")

    // Filtered & Sorted Search Results
    val filteredProviders: StateFlow<List<ServiceProvider>> = combine(
        approvedProviders,
        searchFilter,
        selectedLocation
    ) { provState, filter, location ->
        val list = (provState as? UiState.Success)?.data ?: emptyList()
        val q = filter.query.trim().lowercase()
        val filtered = list.filter { p ->
            val matchesQuery = q.isBlank() ||
                p.businessName.lowercase().contains(q) ||
                p.ownerName.lowercase().contains(q) ||
                p.categoryName.lowercase().contains(q) ||
                p.bio.lowercase().contains(q) ||
                p.city.lowercase().contains(q) ||
                p.serviceArea.lowercase().contains(q) ||
                p.services.any { it.name.lowercase().contains(q) }
            val matchesCat = filter.categoryId.isNullOrBlank() || p.categoryId == filter.categoryId
            val matchesPrice = p.baseRate <= filter.maxPrice
            val matchesRating = p.ratingAvg >= filter.minRating
            val matchesAvail = !filter.availableOnly || p.available
            matchesQuery && matchesCat && matchesPrice && matchesRating && matchesAvail
        }
        when (filter.sortMode) {
            ProviderSortMode.RATING -> filtered.sortedByDescending { it.ratingAvg }
            ProviderSortMode.PRICE_LOW -> filtered.sortedBy { it.baseRate }
            ProviderSortMode.DISTANCE -> filtered.sortedBy {
                LocationHelper.distanceKm(location.latitude, location.longitude, it.latitude, it.longitude)
            }
            ProviderSortMode.JOBS -> filtered.sortedByDescending { it.completedJobs }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(
                displayName = currentUserName,
                email = currentUserEmail,
                isBootstrappedAdmin = isAdminUser
            )
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setWorkspaceMode(mode: WorkspaceMode) {
        if (mode == WorkspaceMode.ADMIN && !isAdminUser) {
            showMessage("Admin dashboard requires authorized administrator credentials.")
            return
        }
        _workspaceMode.value = mode
    }

    fun setSelectedLocation(location: DetectedLocation) {
        _selectedLocation.value = location
        viewModelScope.launch {
            val profile = (userProfile.value as? UiState.Success)?.data
            if (profile != null) {
                repository.updateUserProfile(
                    displayName = profile.displayName.ifBlank { currentUserName },
                    phone = profile.phone,
                    city = location.city,
                    address = profile.address.ifBlank { location.addressLine },
                    latitude = location.latitude,
                    longitude = location.longitude
                )
            }
        }
    }

    // Search & Filter Mutators
    fun updateSearchQuery(query: String) {
        _searchFilter.update { it.copy(query = query) }
    }

    fun selectCategoryFilter(categoryId: String?) {
        _searchFilter.update { it.copy(categoryId = categoryId) }
    }

    fun updateFilters(
        maxPrice: Long,
        minRating: Double,
        availableOnly: Boolean,
        sortMode: ProviderSortMode
    ) {
        _searchFilter.update {
            it.copy(
                maxPrice = maxPrice,
                minRating = minRating,
                availableOnly = availableOnly,
                sortMode = sortMode
            )
        }
    }

    fun resetFilters() {
        _searchFilter.value = SearchFilterState()
    }

    // Profile & Favorites
    fun saveProfile(displayName: String, phone: String, city: String, address: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateUserProfile(displayName, phone, city, address)
            _isBusy.value = false
            showMessage(res.fold({ "Profile updated successfully." }, { it.localizedMessage ?: "Failed to update profile." }))
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.toggleDarkMode(enabled)
        }
    }

    fun toggleFavoriteProvider(providerId: String) {
        viewModelScope.launch {
            val current = (userProfile.value as? UiState.Success)?.data?.favoriteProviderIds ?: emptyList()
            val updated = if (providerId in current) current - providerId else current + providerId
            val res = repository.updateFavoriteProviders(updated)
            res.onFailure { showMessage(it.localizedMessage ?: "Could not update favorites.") }
        }
    }

    // Booking Draft & Checkout
    fun startBookingDraft(provider: ServiceProvider, service: ProviderServiceOffering? = null) {
        val profile = (userProfile.value as? UiState.Success)?.data
        val chosenService = service ?: provider.services.firstOrNull()
        _bookingDraft.value = BookingDraft(
            provider = provider,
            serviceName = chosenService?.name ?: "${provider.categoryName} Standard Visit",
            serviceAmount = chosenService?.price ?: provider.baseRate,
            scheduledDate = "2026-12-10",
            scheduledTime = "10:00 AM",
            customerName = profile?.displayName?.ifBlank { currentUserName } ?: currentUserName,
            customerPhone = profile?.phone ?: "",
            serviceAddress = profile?.address?.ifBlank { _selectedLocation.value.addressLine }
                ?: _selectedLocation.value.addressLine,
            notes = ""
        )
    }

    fun updateBookingDraft(updater: (BookingDraft) -> BookingDraft) {
        _bookingDraft.update(updater)
    }

    fun confirmBookingWithPayment(
        paymentMethod: String,
        paymentReference: String,
        onCreated: (String) -> Unit
    ) {
        val draft = _bookingDraft.value
        val provider = draft.provider ?: return
        val commissionRate = (platformSettings.value as? UiState.Success)?.data?.commissionPercent ?: 12.0
        val paymentStatus = if (paymentMethod == "cod") "unpaid" else "paid"
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.createBooking(
                provider = provider,
                customerName = draft.customerName,
                customerPhone = draft.customerPhone,
                serviceAddress = draft.serviceAddress,
                serviceName = draft.serviceName,
                serviceAmount = draft.serviceAmount,
                scheduledDate = draft.scheduledDate,
                scheduledTime = draft.scheduledTime,
                notes = draft.notes,
                commissionRate = commissionRate,
                paymentMethod = paymentMethod,
                paymentStatus = paymentStatus,
                paymentReference = paymentReference
            )
            _isBusy.value = false
            res.fold(
                onSuccess = { id ->
                    showMessage("Booking confirmed!")
                    onCreated(id)
                },
                onFailure = { e ->
                    showMessage(e.localizedMessage ?: "Could not create booking.")
                }
            )
        }
    }

    fun cancelBooking(booking: Booking) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.cancelBooking(booking)
            _isBusy.value = false
            showMessage(res.fold({ "Booking cancelled." }, { it.localizedMessage ?: "Unable to cancel booking." }))
        }
    }

    fun payExistingBooking(booking: Booking, method: String, reference: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.payBooking(booking, method, reference)
            _isBusy.value = false
            showMessage(res.fold({ "Payment recorded successfully!" }, { it.localizedMessage ?: "Payment failed." }))
        }
    }

    fun observeMessagesForBooking(booking: Booking): Flow<UiState<List<ChatMessage>>> =
        repository.observeBookingMessages(booking, currentUserId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(UiState.Error((firestoreError ?: error).message ?: "Failed to load chat"))
            }

    fun sendChatMessage(booking: Booking, text: String) {
        val role = if (booking.providerOwnerUid == currentUserId && booking.customerUid != currentUserId) {
            "provider"
        } else if (workspaceMode.value == WorkspaceMode.PROVIDER && booking.providerOwnerUid == currentUserId) {
            "provider"
        } else {
            "customer"
        }
        val senderName = (userProfile.value as? UiState.Success)?.data?.displayName?.ifBlank { currentUserName }
            ?: currentUserName
        viewModelScope.launch {
            val res = repository.sendChatMessage(booking, senderName, role, text)
            res.onFailure { showMessage(it.localizedMessage ?: "Failed to send message.") }
        }
    }

    fun submitReview(booking: Booking, rating: Long, comment: String) {
        val provider = (approvedProviders.value as? UiState.Success)?.data?.firstOrNull { it.id == booking.providerId }
        val name = (userProfile.value as? UiState.Success)?.data?.displayName?.ifBlank { currentUserName }
            ?: currentUserName
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitReview(booking, provider, name, rating, comment)
            _isBusy.value = false
            showMessage(res.fold({ "Thank you for your review!" }, { it.localizedMessage ?: "Could not submit review." }))
        }
    }

    // Notifications & Support
    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { repository.markNotificationRead(notificationId) }
    }

    fun deleteNotification(notificationId: String) {
        viewModelScope.launch { repository.deleteNotification(notificationId) }
    }

    fun submitComplaint(bookingId: String, subject: String, description: String, category: String) {
        val name = (userProfile.value as? UiState.Success)?.data?.displayName?.ifBlank { currentUserName }
            ?: currentUserName
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitComplaint(name, bookingId, subject, description, category)
            _isBusy.value = false
            showMessage(res.fold({ "Support ticket submitted." }, { it.localizedMessage ?: "Failed to submit ticket." }))
        }
    }

    // Provider Dashboard Actions
    fun registerProviderProfile(
        businessName: String,
        ownerName: String,
        category: ServiceCategory,
        bio: String,
        city: String,
        serviceArea: String,
        baseRate: Long,
        experienceYears: Long,
        workingHours: String,
        photoKey: String,
        verificationDocName: String,
        initialServiceName: String
    ) {
        val loc = _selectedLocation.value
        val services = listOf(
            ProviderServiceOffering(
                name = initialServiceName.ifBlank { "${category.name} Standard Service" },
                price = baseRate,
                durationMins = 60L,
                description = "Standard doorstep service visit"
            )
        )
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.registerProvider(
                businessName = businessName,
                ownerName = ownerName,
                categoryId = category.id,
                categoryName = category.name,
                bio = bio,
                city = city,
                serviceArea = serviceArea,
                latitude = loc.latitude,
                longitude = loc.longitude,
                baseRate = baseRate,
                experienceYears = experienceYears,
                workingHours = workingHours,
                photoKey = photoKey,
                verificationDocName = verificationDocName,
                services = services
            )
            _isBusy.value = false
            showMessage(res.fold({ "Provider profile submitted for approval!" }, { it.localizedMessage ?: "Registration failed." }))
        }
    }

    fun updateProviderAvailability(providerId: String, available: Boolean) {
        viewModelScope.launch {
            val res = repository.updateProviderDetails(providerId, available = available)
            res.onFailure { showMessage(it.localizedMessage ?: "Failed to update availability.") }
        }
    }

    fun updateProviderWorkingHours(providerId: String, workingHours: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProviderDetails(providerId, workingHours = workingHours)
            _isBusy.value = false
            showMessage(res.fold({ "Working hours updated." }, { it.localizedMessage ?: "Failed to update hours." }))
        }
    }

    fun updateProviderServices(providerId: String, services: List<ProviderServiceOffering>) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProviderDetails(providerId, services = services)
            _isBusy.value = false
            showMessage(res.fold({ "Service menu updated." }, { it.localizedMessage ?: "Failed to save services." }))
        }
    }

    fun updateProviderMedia(providerId: String, photoKey: String? = null, docName: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProviderDetails(providerId, photoKey = photoKey, verificationDocName = docName)
            _isBusy.value = false
            showMessage(res.fold({ "Document/photo saved." }, { it.localizedMessage ?: "Failed to update media." }))
        }
    }

    fun providerAdvanceBooking(booking: Booking, newStatus: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.providerUpdateBookingStatus(booking, newStatus)
            _isBusy.value = false
            showMessage(res.fold({ "Booking status updated to $newStatus." }, { it.localizedMessage ?: "Could not update booking." }))
        }
    }

    // Admin Actions
    fun adminSetProviderStatus(provider: ServiceProvider, status: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminSetProviderApproval(provider, status)
            _isBusy.value = false
            showMessage(res.fold({ "${provider.businessName} marked $status." }, { it.localizedMessage ?: "Action failed." }))
        }
    }

    fun adminToggleUserSuspended(user: UserProfile) {
        val next = if (user.accountStatus == "suspended") "active" else "suspended"
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminSetUserStatus(user.id, next)
            _isBusy.value = false
            showMessage(res.fold({ "User ${user.displayName} is now $next." }, { it.localizedMessage ?: "Action failed." }))
        }
    }

    fun adminAddCategory(name: String, description: String, iconKey: String, basePrice: Long) {
        val count = ((adminAllCategories.value as? UiState.Success)?.data?.size ?: 12).toLong() + 1L
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.addCategory(name, description, iconKey, basePrice, count)
            _isBusy.value = false
            showMessage(res.fold({ "Category '$name' added." }, { it.localizedMessage ?: "Failed to add category." }))
        }
    }

    fun adminToggleCategory(category: ServiceCategory) {
        viewModelScope.launch {
            val res = repository.toggleCategoryActive(category.id, !category.active)
            res.onFailure { showMessage(it.localizedMessage ?: "Failed to update category.") }
        }
    }

    fun adminDeleteCategory(category: ServiceCategory) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.deleteCategory(category.id)
            _isBusy.value = false
            showMessage(res.fold({ "Category removed." }, { it.localizedMessage ?: "Failed to remove category." }))
        }
    }

    fun adminRefundBooking(booking: Booking) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminProcessRefund(booking)
            _isBusy.value = false
            showMessage(res.fold({ "Refund issued successfully." }, { it.localizedMessage ?: "Refund failed." }))
        }
    }

    fun adminResolveComplaint(complaint: Complaint, status: String, response: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminResolveComplaint(complaint, status, response)
            _isBusy.value = false
            showMessage(res.fold({ "Ticket updated." }, { it.localizedMessage ?: "Update failed." }))
        }
    }

    fun adminUpdateSettings(commissionPercent: Double, phone: String, email: String, upiId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.adminUpdatePlatformSettings(commissionPercent, phone, email, upiId)
            _isBusy.value = false
            showMessage(res.fold({ "Platform settings saved." }, { it.localizedMessage ?: "Save failed." }))
        }
    }

    fun seedDemoMarketplace() {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.seedDemoMarketplace()
            _isBusy.value = false
            showMessage(
                res.fold(
                    { "Demo marketplace populated with 12 categories & 10 pros!" },
                    { it.localizedMessage ?: "Only verified administrators can seed global catalog." }
                )
            )
        }
    }
}
