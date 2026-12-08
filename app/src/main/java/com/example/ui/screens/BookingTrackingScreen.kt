package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.Booking
import com.example.data.ChatMessage
import com.example.data.UiState
import com.example.ui.components.CenteredLoading
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.util.Formatters
import com.example.viewmodel.LocalProViewModel

// Customer Bookings History List
@Composable
fun CustomerBookingsListScreen(
    viewModel: LocalProViewModel,
    onSelectBooking: (Booking) -> Unit
) {
    val bookingsState by viewModel.customerBookings.collectAsStateWithLifecycle()
    var filterTab by remember { mutableStateOf("all") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Text(
            text = "My Bookings",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("all" to "All", "active" to "Active", "completed" to "Completed", "cancelled" to "Cancelled").forEach { (key, label) ->
                FilterChip(
                    selected = filterTab == key,
                    onClick = { filterTab = key },
                    label = { Text(label) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        when (val state = bookingsState) {
            is UiState.Loading -> CenteredLoading("Loading your bookings...")
            is UiState.Error -> EmptyStateView(Icons.Rounded.CalendarMonth, "Unable to load bookings", state.message)
            is UiState.Success -> {
                val filtered = state.data.filter { b ->
                    when (filterTab) {
                        "active" -> b.status in listOf("pending", "accepted", "in_progress")
                        "completed" -> b.status == "completed"
                        "cancelled" -> b.status in listOf("cancelled", "rejected")
                        else -> true
                    }
                }
                if (filtered.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Rounded.CalendarMonth,
                        title = "No Bookings Found",
                        subtitle = "Book a verified professional to track live status and chat here."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(filtered, key = { it.id }) { booking ->
                            BookingSummaryCard(booking = booking, onClick = { onSelectBooking(booking) })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingSummaryCard(booking: Booking, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("booking_card_${booking.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
            Text(
                text = "${booking.providerName} • ${booking.categoryName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = "${booking.scheduledDate} at ${booking.scheduledTime}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${Formatters.formatInr(booking.serviceAmount)} • ${Formatters.paymentMethodLabel(booking.paymentMethod)}",
                    style = MaterialTheme.typography.labelLarge
                )
                StatusPill(
                    label = Formatters.paymentStatusLabel(booking.paymentStatus),
                    color = if (booking.paymentStatus == "paid") EmeraldSuccess else AmberWarning
                )
            }
        }
    }
}

// Screen 10: Live Booking Tracking + Real-Time Chat + Rating/Review
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingTrackingScreen(
    bookingId: String,
    viewModel: LocalProViewModel,
    onBack: () -> Unit
) {
    val customerBookingsState by viewModel.customerBookings.collectAsStateWithLifecycle()
    val providerBookingsState by viewModel.providerBookings.collectAsStateWithLifecycle()
    val adminBookingsState by viewModel.adminAllBookings.collectAsStateWithLifecycle()

    val booking = ((customerBookingsState as? UiState.Success)?.data.orEmpty() +
        (providerBookingsState as? UiState.Success)?.data.orEmpty() +
        (adminBookingsState as? UiState.Success)?.data.orEmpty())
        .firstOrNull { it.id == bookingId }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showPayDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Booking Tracking") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("tracking_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { padding ->
        if (booking == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CenteredLoading("Syncing booking details...")
            }
            return@Scaffold
        }

        val isCustomer = booking.customerUid == viewModel.currentUserId

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Live Status") }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Provider Chat") },
                    icon = { Icon(Icons.Rounded.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Status Stepper
                    item {
                        BookingStepperCard(status = booking.status)
                    }

                    // Appointment & Payment Info
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(booking.serviceName, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "${booking.providerName} • ${booking.categoryName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                HorizontalDivider()
                                DetailLine("Schedule", "${booking.scheduledDate} at ${booking.scheduledTime}")
                                DetailLine("Address", booking.serviceAddress)
                                if (booking.notes.isNotBlank()) DetailLine("Notes", booking.notes)
                                HorizontalDivider()
                                DetailLine("Amount", Formatters.formatInr(booking.serviceAmount))
                                DetailLine("Payment Method", Formatters.paymentMethodLabel(booking.paymentMethod))
                                DetailLine("Payment Status", Formatters.paymentStatusLabel(booking.paymentStatus))
                                if (booking.paymentReference.isNotBlank()) {
                                    DetailLine("Reference", booking.paymentReference)
                                }
                            }
                        }
                    }

                    // Action Buttons
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (isCustomer && booking.paymentStatus == "unpaid" &&
                                booking.status in listOf("pending", "accepted", "in_progress")
                            ) {
                                Button(
                                    onClick = { showPayDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("pay_now_booking_button")
                                ) {
                                    Text("Pay Now via UPI / Online (${Formatters.formatInr(booking.serviceAmount)})")
                                }
                            }

                            if (isCustomer && booking.status == "completed" && !booking.reviewed) {
                                Button(
                                    onClick = { showReviewDialog = true },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("leave_review_button")
                                ) {
                                    Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Rate & Review Provider")
                                }
                            }

                            if (isCustomer && booking.status in listOf("pending", "accepted")) {
                                OutlinedButton(
                                    onClick = { viewModel.cancelBooking(booking) },
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                    border = BorderStroke(1.dp, CrimsonError),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("cancel_booking_button")
                                ) {
                                    Text(
                                        if (booking.paymentStatus == "paid") "Cancel & Request Refund" else "Cancel Booking"
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                BookingChatPanel(booking = booking, viewModel = viewModel)
            }
        }
    }

    if (showReviewDialog && booking != null) {
        var rating by remember { mutableLongStateOf(5L) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate ${booking.providerName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1L..5L).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                    contentDescription = "$star stars",
                                    tint = AmberWarning,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Share your experience") },
                        minLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitReview(booking, rating, comment)
                        showReviewDialog = false
                    },
                    modifier = Modifier.testTag("submit_review_dialog_button")
                ) { Text("Submit Review") }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showPayDialog && booking != null) {
        var method by remember { mutableStateOf("upi") }
        AlertDialog(
            onDismissRequest = { showPayDialog = false },
            title = { Text("Complete Payment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pay ${Formatters.formatInr(booking.serviceAmount)} securely (no raw card details stored).")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = method == "upi",
                            onClick = { method = "upi" },
                            label = { Text("UPI") }
                        )
                        FilterChip(
                            selected = method == "online",
                            onClick = { method = "online" },
                            label = { Text("Razorpay Online") }
                        )
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val ref = "${method.uppercase()}-${System.currentTimeMillis().toString().takeLast(6)}"
                    viewModel.payExistingBooking(booking, method, ref)
                    showPayDialog = false
                }) { Text("Confirm Payment") }
            },
            dismissButton = {
                TextButton(onClick = { showPayDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun BookingStepperCard(status: String) {
    val steps = listOf("pending" to "Requested", "accepted" to "Accepted", "in_progress" to "In Progress", "completed" to "Completed")
    val activeIdx = steps.indexOfFirst { it.first == status }
    val isCancelled = status in listOf("cancelled", "rejected")

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Order Progress", style = MaterialTheme.typography.titleMedium)
                StatusPill(
                    label = Formatters.bookingStatusLabel(status),
                    color = Formatters.bookingStatusColor(status)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            if (isCancelled) {
                Text(
                    text = "This booking was ${status}. Contact support if you need assistance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = CrimsonError
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    steps.forEachIndexed { idx, (_, label) ->
                        val reached = idx <= activeIdx
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (reached) EmeraldSuccess else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (reached) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                } else {
                                    Text("${idx + 1}", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookingChatPanel(booking: Booking, viewModel: LocalProViewModel) {
    val messagesFlow = remember(booking.id) { viewModel.observeMessagesForBooking(booking) }
    val messagesState by messagesFlow.collectAsStateWithLifecycle(initialValue = UiState.Loading)
    var draftMessage by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            when (val state = messagesState) {
                is UiState.Loading -> CenteredLoading("Loading chat...")
                is UiState.Error -> EmptyStateView(Icons.Rounded.ChatBubbleOutline, "Chat unavailable", state.message)
                is UiState.Success -> {
                    val messages: List<ChatMessage> = state.data
                    if (messages.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            title = "Start a Conversation",
                            subtitle = "Coordinate arrival time, gate entry, or spare parts directly."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                val isMine = msg.senderUid == viewModel.currentUserId
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isMine) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                        modifier = Modifier.fillMaxWidth(0.78f)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                text = "${msg.senderName} (${msg.senderRole})",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                                else MaterialTheme.colorScheme.primary
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isMine) MaterialTheme.colorScheme.onPrimary
                                                else MaterialTheme.colorScheme.onSurface
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = Formatters.formatTimestamp(msg.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isMine) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f)
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Surface(
            shadowElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = draftMessage,
                    onValueChange = { draftMessage = it },
                    placeholder = { Text("Type a message...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input")
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (draftMessage.isNotBlank()) {
                            viewModel.sendChatMessage(booking, draftMessage)
                            draftMessage = ""
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("send_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Send message",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(modifier = Modifier.width(12.dp))
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}
