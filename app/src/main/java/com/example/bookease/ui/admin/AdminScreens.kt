package com.example.bookease.ui.admin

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bookease.model.*
import com.example.bookease.ui.components.StatusBadge

@Composable
fun AdminDashboardScreen(
    business: Business?,
    bookings: List<Booking>,
    payments: List<Payment>,
    onAddService: (String, String, Double, Int, String) -> Unit,
    onEditService: (Service) -> Unit,
    onDeleteService: (ServiceId: String) -> Unit,
    onUpdateBookingStatus: (String, BookingStatus) -> Unit,
    onAddUnavailableDate: (String) -> Unit,
    onRemoveUnavailableDate: (String) -> Unit,
    onUpdateProfile: (String, String, String, String, String) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    if (business == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No business assigned to Admin.")
        }
        return
    }

    val totalRevenue = bookings.filter { it.paymentStatus == PaymentStatus.PAID }.sumOf { it.servicePrice }
    val pendingBookings = bookings.count { it.status == BookingStatus.PENDING }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("BUSINESS ADMIN DASHBOARD", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                Text(business.name, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                Text(business.address, fontSize = 12.sp)

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("Total Revenue", fontSize = 11.sp)
                        Text("MWK ${totalRevenue.toInt()}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                    }
                    Column {
                        Text("Bookings", fontSize = 11.sp)
                        Text("${bookings.size}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Column {
                        Text("Pending", fontSize = 11.sp)
                        Text("$pendingBookings", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Bookings", fontSize = 12.sp) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Services", fontSize = 12.sp) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Profile & Hours", fontSize = 12.sp) })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Finances", fontSize = 12.sp) })
        }

        when (selectedTab) {
            0 -> AdminBookingsList(bookings = bookings, onUpdateBookingStatus = onUpdateBookingStatus)
            1 -> AdminServicesList(
                services = business.services,
                onAddService = onAddService,
                onEditService = onEditService,
                onDeleteService = onDeleteService
            )
            2 -> AdminProfileView(
                business = business,
                onAddUnavailableDate = onAddUnavailableDate,
                onRemoveUnavailableDate = onRemoveUnavailableDate,
                onUpdateProfile = onUpdateProfile
            )
            3 -> AdminFinancesView(payments = payments, bookings = bookings)
        }
    }
}

@Composable
fun AdminBookingsList(
    bookings: List<Booking>,
    onUpdateBookingStatus: (String, BookingStatus) -> Unit
) {
    if (bookings.isEmpty()) {
        Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
            Text("No customer bookings received yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    } else {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(bookings) { booking ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(booking.customerName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            StatusBadge(status = booking.status)
                        }

                        Text("Service: ${booking.serviceName}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("Phone: ${booking.customerPhone}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("Date: ${booking.date} at ${booking.timeSlot}", fontSize = 12.sp)

                        if (booking.notes.isNotBlank()) {
                            Text("Notes: ${booking.notes}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusBadge(status = booking.paymentStatus)

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (booking.status == BookingStatus.PENDING) {
                                    Button(
                                        onClick = { onUpdateBookingStatus(booking.id, BookingStatus.CONFIRMED) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Approve", fontSize = 11.sp)
                                    }
                                }
                                if (booking.status == BookingStatus.CONFIRMED) {
                                    Button(
                                        onClick = { onUpdateBookingStatus(booking.id, BookingStatus.COMPLETED) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Complete", fontSize = 11.sp)
                                    }
                                }
                                if (booking.status != BookingStatus.CANCELLED && booking.status != BookingStatus.COMPLETED) {
                                    OutlinedButton(
                                        onClick = { onUpdateBookingStatus(booking.id, BookingStatus.CANCELLED) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                    ) {
                                        Text("Cancel", fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminServicesList(
    services: List<Service>,
    onAddService: (String, String, Double, Int, String) -> Unit,
    onEditService: (Service) -> Unit,
    onDeleteService: (String) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Service Catalog (${services.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Button(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Service", fontSize = 12.sp)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(services) { service ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(service.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(service.description, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Duration: ${service.durationMinutes} mins | Price: MWK ${service.price.toInt()}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        }
                        IconButton(onClick = { onDeleteService(service.id) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddServiceDialog(
            onDismiss = { showAddDialog = false },
            onConfirm = { name, desc, price, dur, cat ->
                onAddService(name, desc, price, dur, cat)
                showAddDialog = false
            }
        )
    }
}

@Composable
fun AddServiceDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Double, Int, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var priceStr by remember { mutableStateOf("") }
    var durationStr by remember { mutableStateOf("60") }
    var category by remember { mutableStateOf("General") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add New Service", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!validationError.isNullOrBlank()) {
                    val errText = validationError ?: ""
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

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        validationError = null
                    },
                    label = { Text("Service Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceStr,
                    onValueChange = {
                        priceStr = it
                        validationError = null
                    },
                    label = { Text("Price in MWK (Kwacha)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = durationStr,
                    onValueChange = { durationStr = it },
                    label = { Text("Duration (Minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceStr.toDoubleOrNull() ?: -1.0
                    val dur = durationStr.toIntOrNull() ?: 30
                    when {
                        name.isBlank() -> validationError = "Service name cannot be empty"
                        priceStr.isBlank() -> validationError = "Price is required"
                        price < 0 -> validationError = "Price cannot be negative"
                        else -> {
                            validationError = null
                            onConfirm(name.trim(), description.trim(), price, dur, category)
                        }
                    }
                }
            ) { Text("Save Service") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminProfileView(
    business: Business,
    onAddUnavailableDate: (String) -> Unit,
    onRemoveUnavailableDate: (String) -> Unit,
    onUpdateProfile: (String, String, String, String, String) -> Unit
) {
    var name by remember(business) { mutableStateOf(business.name) }
    var phone by remember(business) { mutableStateOf(business.phone) }
    var address by remember(business) { mutableStateOf(business.address) }
    var hours by remember(business) { mutableStateOf(business.operatingHours) }
    var description by remember(business) { mutableStateOf(business.description) }

    var newClosedDate by remember { mutableStateOf("") }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Text("Business Profile Settings", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Business Name") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Physical Address") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Operating Hours") }, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("About Business") }, modifier = Modifier.fillMaxWidth())

            Button(
                onClick = { onUpdateProfile(name, phone, address, hours, description) },
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Text("Save Profile Changes")
            }
        }

        item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
            Text("Manage Unavailable Dates (Holidays / Closed)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = newClosedDate,
                    onValueChange = { newClosedDate = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = newClosedDate.isNotBlank(),
                    onClick = {
                        onAddUnavailableDate(newClosedDate)
                        newClosedDate = ""
                    }
                ) {
                    Text("Add Date")
                }
            }
        }

        items(business.unavailableDates) { date ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Closed Date: $date", fontWeight = FontWeight.Medium, fontSize = 13.sp)
                    IconButton(onClick = { onRemoveUnavailableDate(date) }) {
                        Icon(Icons.Default.Close, contentDescription = "Remove")
                    }
                }
            }
        }
    }
}

@Composable
fun AdminFinancesView(
    payments: List<Payment>,
    bookings: List<Booking>
) {
    val totalPaid = payments.filter { it.status == PaymentStatus.PAID }.sumOf { it.amount }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
            Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                Text("PayChangu Payout Balance", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("MWK ${totalPaid.toInt()}", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = MaterialTheme.colorScheme.tertiary)
                Text("Automatic settlements to business mobile money / bank account.", fontSize = 11.sp)
            }
        }

        Text("PayChangu Verified Transactions", fontWeight = FontWeight.Bold, fontSize = 16.sp)

        if (payments.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("No payment transactions recorded yet.")
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(payments) { payment ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(payment.reference, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                StatusBadge(status = payment.status)
                            }
                            Text("${payment.serviceName} - MWK ${payment.amount.toInt()}", fontSize = 12.sp)
                            Text("Method: ${payment.paymentMethod.displayName} (${payment.accountNumber})", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
