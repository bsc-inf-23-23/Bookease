package com.example.bookease.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bookease.model.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopAppBarWithRole(
    userRole: UserRole,
    unreadNotificationCount: Int,
    onOpenNotifications: () -> Unit,
    onLogout: () -> Unit
) {
    TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Event,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "BookEase",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                    Text(
                        text = if (userRole == UserRole.CUSTOMER) "Customer Portal" else "Business Admin",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                }
            }
        },
        actions = {
            IconButton(onClick = onOpenNotifications) {
                BadgedBox(
                    badge = {
                        if (unreadNotificationCount > 0) {
                            Badge {
                                Text("$unreadNotificationCount")
                            }
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = "Notifications"
                    )
                }
            }

            IconButton(onClick = onLogout) {
                Icon(
                    imageVector = Icons.Default.ExitToApp,
                    contentDescription = "Logout"
                )
            }
        }
    )
}

@Composable
fun StatusBadge(
    status: Any,
    modifier: Modifier = Modifier
) {
    val (label, containerColor, contentColor) = when (status) {
        BookingStatus.CONFIRMED -> Triple("Confirmed", Color(0xFFD1E7DD), Color(0xFF0F5132))
        BookingStatus.PENDING -> Triple("Pending", Color(0xFFFFF3CD), Color(0xFF664D03))
        BookingStatus.COMPLETED -> Triple("Completed", Color(0xFFCFE2FF), Color(0xFF084298))
        BookingStatus.CANCELLED -> Triple("Cancelled", Color(0xFFF8D7DA), Color(0xFF842029))

        PaymentStatus.PAID -> Triple("Paid (PayChangu)", Color(0xFFD1E7DD), Color(0xFF0F5132))
        PaymentStatus.UNPAID -> Triple("Unpaid", Color(0xFFF8D7DA), Color(0xFF842029))
        PaymentStatus.PENDING_VERIFICATION -> Triple("Processing", Color(0xFFFFF3CD), Color(0xFF664D03))
        PaymentStatus.REFUNDED -> Triple("Refunded", Color(0xFFE2E3E5), Color(0xFF41464B))

        else -> Triple(status.toString(), Color.LightGray, Color.Black)
    }

    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PayChanguPaymentDialog(
    booking: Booking,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirmPayment: (PaymentMethod, String) -> Unit
) {
    var selectedMethod by remember { mutableStateOf(PaymentMethod.AIRTEL_MONEY) }
    var accountNumber by remember { mutableStateOf(booking.customerPhone) }
    var isProcessing by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val displayError = errorMessage ?: validationError

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Payment,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text("PayChangu Payment Gateway", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!displayError.isNullOrBlank()) {
                    val errText = displayError ?: ""
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errText,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = booking.serviceName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = booking.businessName,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Service Cost:", fontSize = 12.sp)
                            Text("MWK ${booking.servicePrice.toInt()}", fontWeight = FontWeight.Medium, fontSize = 12.sp)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("PayChangu Fee:", fontSize = 12.sp)
                            Text("MWK 500", fontWeight = FontWeight.Medium, fontSize = 12.sp)
                        }
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Total Payable:", fontWeight = FontWeight.Bold)
                            Text(
                                "MWK ${(booking.servicePrice + 500.0).toInt()}",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Text("Select Payment Method:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = selectedMethod == method,
                            onClick = { selectedMethod = method },
                            label = { Text(method.displayName) },
                            leadingIcon = {
                                Icon(
                                    imageVector = when (method) {
                                        PaymentMethod.AIRTEL_MONEY -> Icons.Default.PhoneAndroid
                                        PaymentMethod.TNM_MPAMBA -> Icons.Default.Smartphone
                                        PaymentMethod.PAYCHANGU_CARD -> Icons.Default.CreditCard
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = {
                        accountNumber = it
                        validationError = null
                    },
                    label = {
                        Text(
                            if (selectedMethod == PaymentMethod.PAYCHANGU_CARD) "Card / Account Number" else "Mobile Money Account Number"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isProcessing) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Verifying PayChangu Transaction...", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isProcessing,
                onClick = {
                    val cleanAcc = accountNumber.replace(" ", "").replace("-", "")
                    when {
                        booking.paymentStatus == PaymentStatus.PAID -> {
                            validationError = "Booking is already paid"
                        }
                        accountNumber.isBlank() -> {
                            validationError = "Account number is required"
                        }
                        cleanAcc.length < 9 || !cleanAcc.all { it.isDigit() || it == '+' } -> {
                            validationError = "Invalid account number"
                        }
                        else -> {
                            validationError = null
                            isProcessing = true
                            onConfirmPayment(selectedMethod, accountNumber.trim())
                        }
                    }
                }
            ) {
                Text("Pay Now")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                enabled = !isProcessing
            ) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun RescheduleDialog(
    booking: Booking,
    availableSlots: List<String>,
    errorMessage: String? = null,
    onDismiss: () -> Unit,
    onConfirmReschedule: (String, String) -> Unit
) {
    var newDate by remember(booking) { mutableStateOf(booking.date) }
    var selectedSlot by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val displayError = errorMessage ?: validationError

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Reschedule Appointment", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!displayError.isNullOrBlank()) {
                    val errText = displayError ?: ""
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errText,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                Text(
                    text = "${booking.serviceName} at ${booking.businessName}",
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )

                OutlinedTextField(
                    value = newDate,
                    onValueChange = {
                        newDate = it
                        validationError = null
                    },
                    label = { Text("New Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Available Time Slots:", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)

                if (availableSlots.isEmpty()) {
                    Text(
                        "No time slots available for this date. Try another date.",
                        color = MaterialTheme.colorScheme.error,
                        fontSize = 12.sp
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        availableSlots.take(4).forEach { slot ->
                            FilterChip(
                                selected = selectedSlot == slot,
                                onClick = {
                                    selectedSlot = slot
                                    validationError = null
                                },
                                label = { Text(slot, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        booking.status == BookingStatus.CANCELLED -> {
                            validationError = "Cannot reschedule a cancelled booking"
                        }
                        selectedSlot == null -> {
                            validationError = "Selected slot is already booked"
                        }
                        else -> {
                            validationError = null
                            selectedSlot?.let { slot ->
                                onConfirmReschedule(newDate, slot)
                            }
                        }
                    }
                }
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun NotificationsSheet(
    notifications: List<NotificationItem>,
    onDismiss: () -> Unit,
    onMarkRead: (String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            if (notifications.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No notifications yet", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 350.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(notifications) { item ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (item.isRead) MaterialTheme.colorScheme.surface
                                else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                            ),
                            onClick = { onMarkRead(item.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(item.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(
                                        item.timestamp,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(item.message, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
