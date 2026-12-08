package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.PlatformSettings
import com.example.data.UiState
import com.example.util.Formatters
import com.example.viewmodel.LocalProViewModel
import kotlin.math.roundToLong

// Screen 8: Booking Page (Date, Time, Address & Notes)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingPageScreen(
    viewModel: LocalProViewModel,
    onProceedToPayment: () -> Unit,
    onBack: () -> Unit
) {
    val draft by viewModel.bookingDraft.collectAsStateWithLifecycle()
    val provider = draft.provider

    val availableDates = listOf("2026-12-09", "2026-12-10", "2026-12-11", "2026-12-12", "2026-12-13")
    val availableTimes = listOf("09:00 AM", "11:00 AM", "01:30 PM", "03:30 PM", "05:30 PM", "07:00 PM")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Schedule Appointment") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("booking_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { padding ->
        if (provider == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("Select a service provider first to schedule an appointment.")
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(provider.businessName, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${draft.serviceName} • ${Formatters.formatInr(draft.serviceAmount)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Switch service offering if provider has multiple
            if (provider.services.size > 1) {
                item {
                    Text("Choose Service Package", style = MaterialTheme.typography.titleSmall)
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(provider.services) { svc ->
                            FilterChip(
                                selected = draft.serviceName == svc.name,
                                onClick = {
                                    viewModel.updateBookingDraft {
                                        it.copy(serviceName = svc.name, serviceAmount = svc.price)
                                    }
                                },
                                label = { Text("${svc.name} (${Formatters.formatInr(svc.price)})") }
                            )
                        }
                    }
                }
            }

            // Select Date
            item {
                Text("Select Date", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableDates) { date ->
                        FilterChip(
                            selected = draft.scheduledDate == date,
                            onClick = { viewModel.updateBookingDraft { it.copy(scheduledDate = date) } },
                            label = { Text(date) }
                        )
                    }
                }
            }

            // Select Time Slot
            item {
                Text("Select Time Slot", style = MaterialTheme.typography.titleSmall)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(availableTimes) { slot ->
                        FilterChip(
                            selected = draft.scheduledTime == slot,
                            onClick = { viewModel.updateBookingDraft { it.copy(scheduledTime = slot) } },
                            label = { Text(slot) }
                        )
                    }
                }
            }

            // Contact & Service Address
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Service Details", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = draft.customerName,
                        onValueChange = { v -> viewModel.updateBookingDraft { it.copy(customerName = v) } },
                        label = { Text("Your Full Name") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.customerPhone,
                        onValueChange = { v -> viewModel.updateBookingDraft { it.copy(customerPhone = v) } },
                        label = { Text("Contact Phone Number") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.serviceAddress,
                        onValueChange = { v -> viewModel.updateBookingDraft { it.copy(serviceAddress = v) } },
                        label = { Text("Complete Service Address") },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("booking_address_input")
                    )
                    OutlinedTextField(
                        value = draft.notes,
                        onValueChange = { v -> viewModel.updateBookingDraft { it.copy(notes = v) } },
                        label = { Text("Special Instructions (Optional)") },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                Button(
                    onClick = {
                        if (draft.serviceAddress.trim().length < 4) {
                            viewModel.showMessage("Please enter a valid service address.")
                        } else {
                            onProceedToPayment()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("proceed_to_payment_button")
                ) {
                    Text(
                        "Continue to Payment • ${Formatters.formatInr(draft.serviceAmount)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

// Screen 9: Payment Page (COD, UPI, Razorpay Online Gateway — Zero Raw Card Storage)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaymentPageScreen(
    viewModel: LocalProViewModel,
    onBookingConfirmed: (String) -> Unit,
    onBack: () -> Unit
) {
    val draft by viewModel.bookingDraft.collectAsStateWithLifecycle()
    val settingsState by viewModel.platformSettings.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val settings = (settingsState as? UiState.Success)?.data ?: PlatformSettings()
    val commission = ((draft.serviceAmount * settings.commissionPercent) / 100.0).roundToLong()
    val providerPayout = (draft.serviceAmount - commission).coerceAtLeast(0L)

    var selectedMethod by remember { mutableStateOf("upi") }
    var upiHandle by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Secure Payment") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("payment_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Order Summary
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Booking Summary", style = MaterialTheme.typography.titleMedium)
                        SummaryRow("Service", draft.serviceName)
                        SummaryRow("Professional", draft.provider?.businessName ?: "-")
                        SummaryRow("Slot", "${draft.scheduledDate} • ${draft.scheduledTime}")
                        HorizontalDivider()
                        SummaryRow("Service Charge", Formatters.formatInr(draft.serviceAmount))
                        SummaryRow(
                            "Platform Commission (${settings.commissionPercent.toInt()}% incl.)",
                            Formatters.formatInr(commission)
                        )
                        SummaryRow("Provider Net Payout", Formatters.formatInr(providerPayout))
                        HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Payable", style = MaterialTheme.typography.titleMedium)
                            Text(
                                Formatters.formatInr(draft.serviceAmount),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Payment Method Selection
            item {
                Text("Choose Payment Method", style = MaterialTheme.typography.titleMedium)
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    PaymentOptionCard(
                        selected = selectedMethod == "upi",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        title = "UPI Payment (GPay / PhonePe / Paytm)",
                        subtitle = "Merchant VPA: ${settings.upiMerchantId}",
                        onClick = { selectedMethod = "upi" }
                    )
                    if (selectedMethod == "upi") {
                        OutlinedTextField(
                            value = upiHandle,
                            onValueChange = { upiHandle = it },
                            label = { Text("Your UPI ID (optional, e.g. name@okaxis)") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    PaymentOptionCard(
                        selected = selectedMethod == "online",
                        icon = Icons.Rounded.CreditCard,
                        title = "Online Gateway (Razorpay Tokenized)",
                        subtitle = "NetBanking / Wallets / Tokenized Checkout",
                        onClick = { selectedMethod = "online" }
                    )
                    PaymentOptionCard(
                        selected = selectedMethod == "cod",
                        icon = Icons.Rounded.Payments,
                        title = "Cash on Delivery (Pay After Service)",
                        subtitle = "Pay directly once your job is completed",
                        onClick = { selectedMethod = "cod" }
                    )
                }
            }

            // PCI Security Notice
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "PCI-DSS Compliant Flow: LocalPro never collects or stores raw credit/debit card numbers or CVVs. Only tokenized payment references are stored.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            // Confirm Button
            item {
                Button(
                    onClick = {
                        val ref = when (selectedMethod) {
                            "upi" -> "UPI-${System.currentTimeMillis().toString().takeLast(6)}"
                            "online" -> "RZP-ORD-${System.currentTimeMillis().toString().takeLast(6)}"
                            else -> ""
                        }
                        viewModel.confirmBookingWithPayment(
                            paymentMethod = selectedMethod,
                            paymentReference = ref,
                            onCreated = onBookingConfirmed
                        )
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("confirm_pay_booking_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Processing Booking...")
                    } else {
                        val label = if (selectedMethod == "cod") {
                            "Confirm COD Booking"
                        } else {
                            "Pay ${Formatters.formatInr(draft.serviceAmount)} & Confirm"
                        }
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun PaymentOptionCard(
    selected: Boolean,
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            RadioButton(selected = selected, onClick = onClick)
        }
    }
}
