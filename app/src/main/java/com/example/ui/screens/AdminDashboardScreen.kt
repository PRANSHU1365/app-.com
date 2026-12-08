package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import com.example.data.Complaint
import com.example.data.PlatformSettings
import com.example.data.UiState
import com.example.ui.components.CategoryBarChart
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

// Screen 13: Protected Admin Dashboard (Analytics, Approvals, Categories, Refunds, Complaints, Commissions & Reports)
@Composable
fun AdminDashboardScreen(
    viewModel: LocalProViewModel,
    onSwitchToCustomer: () -> Unit
) {
    val usersState by viewModel.adminAllUsers.collectAsStateWithLifecycle()
    val providersState by viewModel.adminAllProviders.collectAsStateWithLifecycle()
    val categoriesState by viewModel.adminAllCategories.collectAsStateWithLifecycle()
    val bookingsState by viewModel.adminAllBookings.collectAsStateWithLifecycle()
    val complaintsState by viewModel.adminAllComplaints.collectAsStateWithLifecycle()
    val settingsState by viewModel.platformSettings.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val users = (usersState as? UiState.Success)?.data.orEmpty()
    val providers = (providersState as? UiState.Success)?.data.orEmpty()
    val categories = (categoriesState as? UiState.Success)?.data.orEmpty()
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val complaints = (complaintsState as? UiState.Success)?.data.orEmpty()
    val settings = (settingsState as? UiState.Success)?.data ?: PlatformSettings()

    val grossRevenue = bookings.filter { it.status != "cancelled" && it.status != "rejected" }.sumOf { it.serviceAmount }
    val platformCommissionTotal = bookings.filter { it.status != "cancelled" && it.status != "rejected" }.sumOf { it.platformCommission }

    var selectedTab by remember { mutableIntStateOf(0) }
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var respondingComplaint by remember { mutableStateOf<Complaint?>(null) }

    val tabs = listOf("Overview", "Providers (${providers.size})", "Categories", "Users", "Bookings", "Complaints (${complaints.count { it.status == "open" }})")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Admin Control Center", style = MaterialTheme.typography.headlineSmall)
                Text("Protected Platform Governance & Analytics", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
            TextButton(onClick = onSwitchToCustomer) { Text("Customer View") }
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 16.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (selectedTab) {
                // 0. Overview, Analytics Charts, Commission & Reports
                0 -> {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiCard(
                                title = "Registered Users",
                                value = users.size.toString(),
                                subtitle = "Customers",
                                icon = Icons.Rounded.Groups,
                                accent = RoyalIndigo,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "Service Pros",
                                value = providers.size.toString(),
                                subtitle = "${providers.count { it.approvalStatus == "pending" }} Pending",
                                icon = Icons.Rounded.Handyman,
                                accent = ElectricCobalt,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            KpiCard(
                                title = "Total Bookings",
                                value = bookings.size.toString(),
                                subtitle = "${bookings.count { it.status == "completed" }} Done",
                                icon = Icons.Rounded.CalendarMonth,
                                accent = AmberWarning,
                                modifier = Modifier.weight(1f)
                            )
                            KpiCard(
                                title = "Gross Volume",
                                value = Formatters.formatInr(grossRevenue),
                                subtitle = "Fee: ${Formatters.formatInr(platformCommissionTotal)}",
                                icon = Icons.Rounded.CurrencyRupee,
                                accent = EmeraldSuccess,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    // Canvas Analytics Chart 1: Bookings by Category
                    item {
                        val catCounts = bookings.groupBy { it.categoryName.ifBlank { "General" } }
                            .map { it.key to it.value.size.toFloat() }
                            .sortedByDescending { it.second }
                            .take(5)
                        CategoryBarChart(title = "Bookings by Service Category", entries = catCounts)
                    }
                    // Canvas Analytics Chart 2: Booking Status Distribution
                    item {
                        val statusData = listOf(
                            "Pending" to bookings.count { it.status == "pending" }.toFloat(),
                            "Accepted" to bookings.count { it.status == "accepted" }.toFloat(),
                            "Active" to bookings.count { it.status == "in_progress" }.toFloat(),
                            "Done" to bookings.count { it.status == "completed" }.toFloat(),
                            "Cancel" to bookings.count { it.status in listOf("cancelled", "rejected") }.toFloat()
                        )
                        CategoryBarChart(title = "Booking Funnel Distribution", entries = statusData)
                    }
                    // Platform Commission & Settings Editor
                    item {
                        var commRate by remember(settings.commissionPercent) { mutableStateOf(settings.commissionPercent.toString()) }
                        var upiId by remember(settings.upiMerchantId) { mutableStateOf(settings.upiMerchantId) }
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Platform Commission & Payment Config", style = MaterialTheme.typography.titleMedium)
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedTextField(
                                        value = commRate,
                                        onValueChange = { commRate = it },
                                        label = { Text("Commission %") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = upiId,
                                        onValueChange = { upiId = it },
                                        label = { Text("UPI Merchant ID") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                }
                                Button(
                                    onClick = {
                                        viewModel.adminUpdateSettings(
                                            commissionPercent = commRate.toDoubleOrNull() ?: 12.0,
                                            phone = settings.supportPhone,
                                            email = settings.supportEmail,
                                            upiId = upiId
                                        )
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("save_commission_button")
                                ) { Text("Save Commission Settings") }
                            }
                        }
                    }
                    // Reports & Demo Data Seeder
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { showReportDialog = true },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("generate_report_button")
                            ) {
                                Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Generate Report")
                            }
                            OutlinedButton(
                                onClick = { viewModel.seedDemoMarketplace() },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).testTag("admin_seed_demo_button")
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Seed Demo Data")
                            }
                        }
                    }
                }

                // 1. Approve / Reject / Suspend Providers
                1 -> {
                    if (providers.isEmpty()) {
                        item { EmptyStateView(Icons.Rounded.Handyman, "No Providers Registered", "Service provider registrations will appear here.") }
                    } else {
                        items(providers, key = { it.id }) { prov ->
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(prov.businessName, style = MaterialTheme.typography.titleMedium)
                                            Text("${prov.ownerName} • ${prov.categoryName} • ${prov.city}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        StatusPill(
                                            label = prov.approvalStatus.uppercase(),
                                            color = when (prov.approvalStatus) {
                                                "approved" -> EmeraldSuccess
                                                "pending" -> AmberWarning
                                                else -> CrimsonError
                                            }
                                        )
                                    }
                                    Text(
                                        "ID Verification: ${if (prov.verificationSubmitted) prov.verificationDocName else "Not uploaded"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (prov.approvalStatus != "approved") {
                                            Button(
                                                onClick = { viewModel.adminSetProviderStatus(prov, "approved") },
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Approve") }
                                        }
                                        if (prov.approvalStatus != "rejected") {
                                            OutlinedButton(
                                                onClick = { viewModel.adminSetProviderStatus(prov, "rejected") },
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Reject") }
                                        }
                                        if (prov.approvalStatus != "suspended") {
                                            OutlinedButton(
                                                onClick = { viewModel.adminSetProviderStatus(prov, "suspended") },
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                                                border = BorderStroke(1.dp, CrimsonError),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.weight(1f)
                                            ) { Text("Suspend") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Manage Categories
                2 -> {
                    item {
                        Button(
                            onClick = { showAddCategoryDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("admin_add_category_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add New Service Category")
                        }
                    }
                    items(categories, key = { it.id }) { cat ->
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(Formatters.categoryIcon(cat.iconKey), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(cat.name, style = MaterialTheme.typography.titleSmall)
                                        Text("Base ${Formatters.formatInr(cat.basePrice)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(checked = cat.active, onCheckedChange = { viewModel.adminToggleCategory(cat) })
                                    IconButton(onClick = { viewModel.adminDeleteCategory(cat) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Delete category", tint = CrimsonError)
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Manage Users & Fraud Suspension
                3 -> {
                    items(users, key = { it.id }) { user ->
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(user.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text("${user.email} • ${user.city}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(modifier = Modifier.height(4.dp))
                                    StatusPill(
                                        label = "${user.role.uppercase()} • ${user.accountStatus.uppercase()}",
                                        color = if (user.accountStatus == "active") EmeraldSuccess else CrimsonError
                                    )
                                }
                                if (user.id != viewModel.currentUserId) {
                                    OutlinedButton(
                                        onClick = { viewModel.adminToggleUserSuspended(user) },
                                        colors = ButtonDefaults.outlinedButtonColors(
                                            contentColor = if (user.accountStatus == "active") CrimsonError else EmeraldSuccess
                                        ),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(if (user.accountStatus == "active") "Suspend" else "Reactivate")
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Manage Bookings & Refunds
                4 -> {
                    if (bookings.isEmpty()) {
                        item { EmptyStateView(Icons.Rounded.CalendarMonth, "No Bookings Yet", "Platform-wide bookings appear here.") }
                    } else {
                        items(bookings, key = { it.id }) { booking ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("${booking.serviceName} (${Formatters.formatInr(booking.serviceAmount)})", style = MaterialTheme.typography.titleSmall)
                                        StatusPill(Formatters.bookingStatusLabel(booking.status), Formatters.bookingStatusColor(booking.status))
                                    }
                                    Text("Customer: ${booking.customerName} → Pro: ${booking.providerName}", style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "Payment: ${Formatters.paymentStatusLabel(booking.paymentStatus)} • Fee: ${Formatters.formatInr(booking.platformCommission)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (booking.paymentStatus == "refund_requested" || (booking.status == "cancelled" && booking.paymentStatus == "paid")) {
                                        Button(
                                            onClick = { viewModel.adminRefundBooking(booking) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ElectricCobalt),
                                            shape = RoundedCornerShape(10.dp)
                                        ) { Text("Approve & Issue Refund") }
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. Handle Complaints
                5 -> {
                    if (complaints.isEmpty()) {
                        item { EmptyStateView(Icons.Rounded.Assessment, "No Complaints Open", "All customer support tickets are clear.") }
                    } else {
                        items(complaints, key = { it.id }) { comp ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(comp.subject, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                        StatusPill(
                                            label = comp.status.uppercase(),
                                            color = if (comp.status == "resolved") EmeraldSuccess else AmberWarning
                                        )
                                    }
                                    Text("From: ${comp.userName} • ${comp.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                    Text(comp.description, style = MaterialTheme.typography.bodySmall)
                                    if (comp.adminResponse.isNotBlank()) {
                                        Text("Admin Note: ${comp.adminResponse}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = EmeraldSuccess)
                                    }
                                    Button(
                                        onClick = { respondingComplaint = comp },
                                        shape = RoundedCornerShape(10.dp)
                                    ) { Text("Respond & Resolve") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCategoryDialog) {
        var name by remember { mutableStateOf("") }
        var desc by remember { mutableStateOf("") }
        var basePrice by remember { mutableStateOf("399") }
        AlertDialog(
            onDismissRequest = { showAddCategoryDialog = false },
            title = { Text("Add Service Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Category Name") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Short Description") }, singleLine = true)
                    OutlinedTextField(value = basePrice, onValueChange = { basePrice = it.filter { c -> c.isDigit() } }, label = { Text("Starting Price (₹)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.trim().length >= 2) {
                        viewModel.adminAddCategory(name, desc, "build", basePrice.toLongOrNull() ?: 399L)
                        showAddCategoryDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showAddCategoryDialog = false }) { Text("Cancel") } }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("LocalPro Executive Report") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Platform Snapshot", style = MaterialTheme.typography.titleSmall)
                    HorizontalDivider()
                    Text("Total Registered Customers: ${users.size}")
                    Text("Total Service Providers: ${providers.size} (${providers.count { it.approvalStatus == "approved" }} approved)")
                    Text("Active Service Categories: ${categories.count { it.active }} / ${categories.size}")
                    Text("Total Bookings: ${bookings.size} (${bookings.count { it.status == "completed" }} completed)")
                    Text("Gross Marketplace GMV: ${Formatters.formatInr(grossRevenue)}")
                    Text("Platform Commission (${settings.commissionPercent}%): ${Formatters.formatInr(platformCommissionTotal)}")
                    Text("Open Support Tickets: ${complaints.count { it.status == "open" }}")
                }
            },
            confirmButton = {
                Button(onClick = { showReportDialog = false }) { Text("Done") }
            }
        )
    }

    respondingComplaint?.let { comp ->
        var response by remember { mutableStateOf(comp.adminResponse) }
        AlertDialog(
            onDismissRequest = { respondingComplaint = null },
            title = { Text("Resolve Ticket") },
            text = {
                OutlinedTextField(
                    value = response,
                    onValueChange = { response = it },
                    label = { Text("Resolution Message to Customer") },
                    minLines = 3
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.adminResolveComplaint(comp, "resolved", response.ifBlank { "Resolved by LocalPro Support." })
                    respondingComplaint = null
                }) { Text("Mark Resolved") }
            },
            dismissButton = { TextButton(onClick = { respondingComplaint = null }) { Text("Cancel") } }
        )
    }
}
