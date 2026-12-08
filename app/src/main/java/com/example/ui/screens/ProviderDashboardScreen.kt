package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.Booking
import com.example.data.ProviderServiceOffering
import com.example.data.ServiceCategory
import com.example.data.ServiceProvider
import com.example.data.UiState
import com.example.ui.components.CenteredLoading
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KpiCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCobalt
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalIndigo
import com.example.util.Formatters
import com.example.viewmodel.LocalProViewModel

// Screen 12: Dedicated Service Provider Dashboard & Onboarding
@Composable
fun ProviderDashboardScreen(
    viewModel: LocalProViewModel,
    onOpenBookingChat: (Booking) -> Unit,
    onSwitchToCustomer: () -> Unit
) {
    val myProvidersState by viewModel.myProviders.collectAsStateWithLifecycle()
    val providerBookingsState by viewModel.providerBookings.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categories.collectAsStateWithLifecycle()
    val reviewsState by viewModel.visibleReviews.collectAsStateWithLifecycle()

    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()

    when (val state = myProvidersState) {
        is UiState.Loading -> CenteredLoading("Loading provider workspace...")
        is UiState.Error -> EmptyStateView(Icons.Rounded.WorkOutline, "Unable to load provider profile", state.message)
        is UiState.Success -> {
            val myProvider = state.data.firstOrNull()
            if (myProvider == null) {
                ProviderOnboardingForm(
                    viewModel = viewModel,
                    categories = categories,
                    onSwitchToCustomer = onSwitchToCustomer
                )
            } else {
                val bookings = (providerBookingsState as? UiState.Success)?.data.orEmpty()
                val myReviews = ((reviewsState as? UiState.Success)?.data.orEmpty())
                    .filter { it.providerId == myProvider.id }
                ProviderActiveWorkspace(
                    provider = myProvider,
                    bookings = bookings,
                    reviews = myReviews,
                    viewModel = viewModel,
                    onOpenBookingChat = onOpenBookingChat,
                    onSwitchToCustomer = onSwitchToCustomer
                )
            }
        }
    }
}

@Composable
private fun ProviderOnboardingForm(
    viewModel: LocalProViewModel,
    categories: List<ServiceCategory>,
    onSwitchToCustomer: () -> Unit
) {
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    var businessName by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf(viewModel.currentUserName) }
    var selectedCategory by remember(categories) { mutableStateOf(categories.firstOrNull()) }
    var bio by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Bengaluru") }
    var serviceArea by remember { mutableStateOf("Central & East City") }
    var baseRate by remember { mutableStateOf("399") }
    var expYears by remember { mutableStateOf("4") }
    var workingHours by remember { mutableStateOf("08:30 AM - 08:00 PM") }
    var initialService by remember { mutableStateOf("") }
    var pickedPhotoUri by remember { mutableStateOf("showcase") }
    var pickedDocName by remember { mutableStateOf("") }

    // Zero-permission Android Photo Picker (Google Play Compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { pickedPhotoUri = it.toString() }
    }
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { pickedDocName = "id_doc_${it.lastPathSegment?.takeLast(12) ?: "uploaded"}.jpg" }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Become a LocalPro Partner", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Register your business, upload ID verification & start receiving bookings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onSwitchToCustomer) { Text("Customer View") }
            }
        }

        item {
            Text("Select Your Primary Category", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(6.dp))
            if (categories.isEmpty()) {
                Text(
                    "Categories are being loaded. Ask an admin to seed categories if empty.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategory?.id == cat.id,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = businessName,
                    onValueChange = { businessName = it },
                    label = { Text("Business / Brand Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().testTag("provider_business_name_input")
                )
                OutlinedTextField(
                    value = ownerName,
                    onValueChange = { ownerName = it },
                    label = { Text("Professional Full Name *") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = initialService,
                    onValueChange = { initialService = it },
                    label = { Text("Primary Service Offering (e.g. AC Deep Clean)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = baseRate,
                        onValueChange = { baseRate = it.filter { c -> c.isDigit() } },
                        label = { Text("Starting Rate (₹)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = expYears,
                        onValueChange = { expYears = it.filter { c -> c.isDigit() } },
                        label = { Text("Exp (Years)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = serviceArea,
                        onValueChange = { serviceArea = it },
                        label = { Text("Areas Served") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = workingHours,
                    onValueChange = { workingHours = it },
                    label = { Text("Working Hours") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("Professional Bio & Certifications") },
                    minLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Photo & Verification Doc Pickers
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("pick_provider_photo_button")
                ) {
                    Icon(Icons.Rounded.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (pickedPhotoUri != "showcase") "Photo Selected" else "Profile Photo")
                }
                OutlinedButton(
                    onClick = {
                        docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("pick_verification_doc_button")
                ) {
                    Icon(Icons.Rounded.Badge, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (pickedDocName.isNotBlank()) "ID Attached" else "Upload ID Doc")
                }
            }
        }

        item {
            Button(
                onClick = {
                    val cat = selectedCategory ?: ServiceCategory(id = "cat_electricians", name = "Electricians")
                    viewModel.registerProviderProfile(
                        businessName = businessName,
                        ownerName = ownerName,
                        category = cat,
                        bio = bio,
                        city = city,
                        serviceArea = serviceArea,
                        baseRate = baseRate.toLongOrNull() ?: 399L,
                        experienceYears = expYears.toLongOrNull() ?: 3L,
                        workingHours = workingHours,
                        photoKey = pickedPhotoUri,
                        verificationDocName = pickedDocName.ifBlank { "pending_id_upload" },
                        initialServiceName = initialService
                    )
                },
                enabled = !isBusy && businessName.trim().length >= 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_provider_registration_button")
            ) {
                Text(if (isBusy) "Submitting..." else "Submit Provider Application")
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ProviderActiveWorkspace(
    provider: ServiceProvider,
    bookings: List<Booking>,
    reviews: List<com.example.data.Review>,
    viewModel: LocalProViewModel,
    onOpenBookingChat: (Booking) -> Unit,
    onSwitchToCustomer: () -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var showAddServiceDialog by remember { mutableStateOf(false) }
    var showHoursDialog by remember { mutableStateOf(false) }

    val completedBookings = bookings.filter { it.status == "completed" }
    val totalNetEarnings = completedBookings.sumOf { it.providerPayout }
    val pendingCount = bookings.count { it.status == "pending" }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { viewModel.updateProviderMedia(provider.id, photoKey = it.toString()) }
    }
    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let {
            viewModel.updateProviderMedia(
                provider.id,
                docName = "verified_doc_${it.lastPathSegment?.takeLast(10) ?: "id"}.jpg"
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header + Availability Switch
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(provider.businessName, style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(
                        label = provider.approvalStatus.replaceFirstChar { it.uppercase() },
                        color = when (provider.approvalStatus) {
                            "approved" -> EmeraldSuccess
                            "pending" -> AmberWarning
                            else -> CrimsonError
                        }
                    )
                    Text(provider.categoryName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(if (provider.available) "Online" else "Away", style = MaterialTheme.typography.labelSmall)
                Spacer(modifier = Modifier.width(6.dp))
                Switch(
                    checked = provider.available,
                    onCheckedChange = { viewModel.updateProviderAvailability(provider.id, it) },
                    modifier = Modifier.testTag("provider_availability_switch")
                )
            }
        }

        TabRow(selectedTabIndex = tabIndex) {
            Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text("Requests ($pendingCount)") })
            Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text("Services") })
            Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text("Reviews") })
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // KPI Row
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    KpiCard(
                        title = "Net Earnings",
                        value = Formatters.formatInr(totalNetEarnings),
                        subtitle = "${completedBookings.size} Done",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        accent = EmeraldSuccess,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Rating",
                        value = "${"%.1f".format(provider.ratingAvg)} ★",
                        subtitle = "${provider.reviewCount} Reviews",
                        icon = Icons.Rounded.Star,
                        accent = RoyalIndigo,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            when (tabIndex) {
                0 -> {
                    if (bookings.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.CalendarMonth,
                                title = "No Incoming Appointments",
                                subtitle = "Customer booking requests for ${provider.businessName} will appear live here."
                            )
                        }
                    } else {
                        items(bookings, key = { it.id }) { booking ->
                            ProviderBookingActionCard(
                                booking = booking,
                                onUpdateStatus = { next -> viewModel.providerAdvanceBooking(booking, next) },
                                onOpenChat = { onOpenBookingChat(booking) }
                            )
                        }
                    }
                }
                1 -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Working Hours", style = MaterialTheme.typography.titleSmall)
                                        Text(provider.workingHours, style = MaterialTheme.typography.bodySmall)
                                    }
                                    TextButton(onClick = { showHoursDialog = true }) { Text("Edit Hours") }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Update Photo") }
                                    OutlinedButton(
                                        onClick = { docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                        modifier = Modifier.weight(1f)
                                    ) { Text(if (provider.verificationSubmitted) "ID Uploaded ✓" else "Upload ID") }
                                }
                            }
                        }
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Your Services & Pricing", style = MaterialTheme.typography.titleMedium)
                            Button(
                                onClick = { showAddServiceDialog = true },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("add_provider_service_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Service")
                            }
                        }
                    }
                    items(provider.services) { svc ->
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(svc.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${Formatters.formatInr(svc.price)} • ${svc.durationMins} mins", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                IconButton(
                                    onClick = {
                                        val remaining = provider.services.filterNot { it == svc }
                                        viewModel.updateProviderServices(provider.id, remaining)
                                    }
                                ) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Remove service", tint = CrimsonError)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (reviews.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Rounded.Star,
                                title = "No Reviews Yet",
                                subtitle = "Ratings submitted by customers after completed jobs appear here."
                            )
                        }
                    } else {
                        items(reviews, key = { it.id }) { rev ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(rev.customerName, style = MaterialTheme.typography.titleSmall)
                                        Text("${rev.rating}.0 ★", color = AmberWarning, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(rev.comment.ifBlank { "Excellent service!" }, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSwitchToCustomer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Switch Back to Customer View")
                }
            }
        }
    }

    if (showAddServiceDialog) {
        var name by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("499") }
        var duration by remember { mutableStateOf("45") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddServiceDialog = false },
            title = { Text("Add Service Offering") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Service Name") }, singleLine = true)
                    OutlinedTextField(value = price, onValueChange = { price = it.filter { c -> c.isDigit() } }, label = { Text("Price (₹)") }, singleLine = true)
                    OutlinedTextField(value = duration, onValueChange = { duration = it.filter { c -> c.isDigit() } }, label = { Text("Duration (mins)") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isNotBlank()) {
                        val updated = provider.services + ProviderServiceOffering(
                            name = name.trim(),
                            price = price.toLongOrNull() ?: 499L,
                            durationMins = duration.toLongOrNull() ?: 45L,
                            description = desc.trim()
                        )
                        viewModel.updateProviderServices(provider.id, updated)
                        showAddServiceDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddServiceDialog = false }) { Text("Cancel") } }
        )
    }

    if (showHoursDialog) {
        var hours by remember { mutableStateOf(provider.workingHours) }
        AlertDialog(
            onDismissRequest = { showHoursDialog = false },
            title = { Text("Update Working Hours") },
            text = {
                OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("e.g. 08:00 AM - 08:00 PM") }, singleLine = true)
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.updateProviderWorkingHours(provider.id, hours)
                    showHoursDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showHoursDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProviderBookingActionCard(
    booking: Booking,
    onUpdateStatus: (String) -> Unit,
    onOpenChat: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(booking.serviceName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                StatusPill(
                    label = Formatters.bookingStatusLabel(booking.status),
                    color = Formatters.bookingStatusColor(booking.status)
                )
            }
            Text("Customer: ${booking.customerName} (${booking.customerPhone.ifBlank { "No phone" }})", style = MaterialTheme.typography.bodySmall)
            Text("Address: ${booking.serviceAddress}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text("Slot: ${booking.scheduledDate} at ${booking.scheduledTime}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Your Net Payout: ${Formatters.formatInr(booking.providerPayout)}", style = MaterialTheme.typography.labelLarge, color = EmeraldSuccess)
                Text("Fee: ${Formatters.formatInr(booking.platformCommission)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                when (booking.status) {
                    "pending" -> {
                        Button(
                            onClick = { onUpdateStatus("accepted") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Accept") }
                        OutlinedButton(
                            onClick = { onUpdateStatus("rejected") },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                            border = BorderStroke(1.dp, CrimsonError),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Reject") }
                    }
                    "accepted" -> {
                        Button(
                            onClick = { onUpdateStatus("in_progress") },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Start Job") }
                    }
                    "in_progress" -> {
                        Button(
                            onClick = { onUpdateStatus("completed") },
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mark Completed")
                        }
                    }
                }
                OutlinedButton(
                    onClick = onOpenChat,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = "Chat", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Chat")
                }
            }
        }
    }
}
