package com.example.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Carpenter
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.FormatPaint
import androidx.compose.material.icons.rounded.HomeRepairService
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.ElectricCobalt
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.RoyalIndigo
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object Formatters {
    private val inrFormat = NumberFormat.getCurrencyInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = 0
    }

    fun formatInr(amount: Long): String = inrFormat.format(amount)

    fun formatTimestamp(ts: Timestamp?): String {
        val date = ts?.toDate() ?: Date()
        return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(date)
    }

    fun formatShortDate(ts: Timestamp?): String {
        val date = ts?.toDate() ?: Date()
        return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
    }

    fun categoryIcon(iconKey: String): ImageVector = when (iconKey.lowercase(Locale.ROOT)) {
        "bolt" -> Icons.Rounded.Bolt
        "water_drop" -> Icons.Rounded.WaterDrop
        "ac_unit" -> Icons.Rounded.AcUnit
        "carpenter" -> Icons.Rounded.Carpenter
        "format_paint" -> Icons.Rounded.FormatPaint
        "cleaning_services" -> Icons.Rounded.CleaningServices
        "build" -> Icons.Rounded.Build
        "kitchen" -> Icons.Rounded.Kitchen
        "computer" -> Icons.Rounded.Computer
        "school" -> Icons.Rounded.School
        "spa" -> Icons.Rounded.Spa
        "local_shipping" -> Icons.Rounded.LocalShipping
        else -> Icons.Rounded.HomeRepairService
    }

    fun bookingStatusLabel(status: String): String = when (status) {
        "pending" -> "Pending"
        "accepted" -> "Accepted"
        "in_progress" -> "In Progress"
        "completed" -> "Completed"
        "cancelled" -> "Cancelled"
        "rejected" -> "Rejected"
        else -> status.replaceFirstChar { it.uppercase() }
    }

    fun bookingStatusColor(status: String): Color = when (status) {
        "pending" -> AmberWarning
        "accepted" -> ElectricCobalt
        "in_progress" -> RoyalIndigo
        "completed" -> EmeraldSuccess
        "cancelled", "rejected" -> CrimsonError
        else -> RoyalIndigo
    }

    fun paymentStatusLabel(status: String): String = when (status) {
        "unpaid" -> "Unpaid"
        "paid" -> "Paid"
        "refund_requested" -> "Refund Requested"
        "refunded" -> "Refunded"
        else -> status.replaceFirstChar { it.uppercase() }
    }

    fun paymentMethodLabel(method: String): String = when (method) {
        "cod" -> "Cash on Delivery"
        "upi" -> "UPI Payment"
        "online" -> "Online Gateway (Razorpay)"
        else -> method.uppercase()
    }
}
