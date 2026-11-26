package com.example.bookease.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.example.bookease.model.*
import com.example.bookease.ui.admin.AdminDashboardScreen
import com.example.bookease.ui.auth.LoginScreen
import com.example.bookease.ui.auth.SignUpScreen
import com.example.bookease.ui.auth.SplashScreen
import com.example.bookease.ui.components.NotificationsSheet
import com.example.bookease.ui.components.PayChanguPaymentDialog
import com.example.bookease.ui.components.RescheduleDialog
import com.example.bookease.ui.components.TopAppBarWithRole
import com.example.bookease.ui.customer.*
import com.example.bookease.viewmodel.BookEaseUiState
import com.example.bookease.viewmodel.BookEaseViewModel

enum class CustomerTab(val title: String) {
    EXPLORE("Explore"),
    BOOKINGS("My Bookings"),
    PAYMENTS("Payments")
}

@Composable
fun BookEaseMainApp(
    viewModel: BookEaseViewModel
) {
    val uiState by viewModel.uiState.collectAsState()

    when (uiState.authScreen) {
        AuthScreen.SPLASH -> {
            SplashScreen(
                onProceedToLogin = { viewModel.navigateToAuthScreen(AuthScreen.LOGIN) }
            )
        }
        AuthScreen.LOGIN -> {
            LoginScreen(
                errorMessage = uiState.errorMessage,
                isLoading = uiState.isLoading,
                onLoginSubmit = { email, password, role ->
                    viewModel.loginUserWithFirebase(email, password)
                },
                onNavigateToSignUp = {
                    viewModel.clearMessages()
                    viewModel.navigateToAuthScreen(AuthScreen.SIGN_UP)
                }
            )
        }
        AuthScreen.SIGN_UP -> {
            SignUpScreen(
                errorMessage = uiState.errorMessage,
                successMessage = uiState.successMessage,
                isLoading = uiState.isLoading,
                onSignUpSubmit = { name, email, phone, password, role, bizName ->
                    viewModel.registerUserWithFirebase(name, email, phone, role, bizName, password)
                },
                onNavigateToLogin = {
                    viewModel.clearMessages()
                    viewModel.navigateToAuthScreen(AuthScreen.LOGIN)
                }
            )
        }
        AuthScreen.MAIN_APP -> {
            MainAppScaffold(viewModel = viewModel, uiState = uiState)
        }
    }
}

@Composable
private fun MainAppScaffold(
    viewModel: BookEaseViewModel,
    uiState: BookEaseUiState
) {
    var activeCustomerTab by remember { mutableStateOf(CustomerTab.EXPLORE) }
    var currentCustomerScreen by remember { mutableStateOf("home") }

    var showNotificationsSheet by remember { mutableStateOf(false) }
    var pendingPaymentBooking by remember { mutableStateOf<Booking?>(null) }
    var pendingRescheduleBooking by remember { mutableStateOf<Booking?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.errorMessage) {
        uiState.errorMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessages()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBarWithRole(
                userRole = uiState.userRole,
                unreadNotificationCount = uiState.unreadNotificationCount,
                onOpenNotifications = { showNotificationsSheet = true },
                onLogout = { viewModel.logout() }
            )
        },
        bottomBar = {
            if (uiState.userRole == UserRole.CUSTOMER) {
                NavigationBar {
                    NavigationBarItem(
                        selected = activeCustomerTab == CustomerTab.EXPLORE,
                        onClick = {
                            activeCustomerTab = CustomerTab.EXPLORE
                            currentCustomerScreen = "home"
                        },
                        icon = { Icon(Icons.Default.Storefront, contentDescription = null) },
                        label = { Text(CustomerTab.EXPLORE.title) }
                    )
                    NavigationBarItem(
                        selected = activeCustomerTab == CustomerTab.BOOKINGS,
                        onClick = { activeCustomerTab = CustomerTab.BOOKINGS },
                        icon = { Icon(Icons.Default.Event, contentDescription = null) },
                        label = { Text(CustomerTab.BOOKINGS.title) }
                    )
                    NavigationBarItem(
                        selected = activeCustomerTab == CustomerTab.PAYMENTS,
                        onClick = { activeCustomerTab = CustomerTab.PAYMENTS },
                        icon = { Icon(Icons.Default.Receipt, contentDescription = null) },
                        label = { Text(CustomerTab.PAYMENTS.title) }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            if (uiState.userRole == UserRole.ADMIN || uiState.userRole == UserRole.BUSINESS_ADMIN) {
                AdminDashboardScreen(
                    business = uiState.adminBusiness,
                    bookings = uiState.adminBookings,
                    payments = uiState.payments.filter { it.businessName == uiState.adminBusiness?.name },
                    onAddService = { name, desc, price, dur, cat ->
                        viewModel.adminAddService(name, desc, price, dur, cat)
                    },
                    onEditService = { service ->
                        viewModel.adminUpdateService(service)
                    },
                    onDeleteService = { serviceId ->
                        viewModel.adminDeleteService(serviceId)
                    },
                    onUpdateBookingStatus = { bookingId, status ->
                        viewModel.adminUpdateBookingStatus(bookingId, status)
                    },
                    onAddUnavailableDate = { date ->
                        viewModel.adminAddUnavailableDate(date)
                    },
                    onRemoveUnavailableDate = { date ->
                        viewModel.adminRemoveUnavailableDate(date)
                    },
                    onUpdateProfile = { name, phone, addr, hours, desc ->
                        viewModel.adminUpdateProfile(name, phone, addr, hours, desc)
                    }
                )
            } else {
                when (activeCustomerTab) {
                    CustomerTab.EXPLORE -> {
                        when (currentCustomerScreen) {
                            "home" -> {
                                CustomerHomeScreen(
                                    selectedCategory = uiState.selectedCategory,
                                    searchQuery = uiState.searchQuery,
                                    businesses = uiState.filteredBusinesses,
                                    onSelectCategory = { viewModel.selectCategory(it) },
                                    onUpdateSearchQuery = { viewModel.updateSearchQuery(it) },
                                    onSelectBusiness = { biz ->
                                        viewModel.selectBusiness(biz)
                                        currentCustomerScreen = "detail"
                                    }
                                )
                            }
                            "detail" -> {
                                uiState.selectedBusiness?.let { biz ->
                                    BusinessDetailScreen(
                                        business = biz,
                                        onBack = { currentCustomerScreen = "home" },
                                        onSelectServiceToBook = { srv ->
                                            viewModel.selectService(srv)
                                            currentCustomerScreen = "booking"
                                        }
                                    )
                                }
                            }
                            "booking" -> {
                                val biz = uiState.selectedBusiness
                                val srv = uiState.selectedService
                                if (biz != null && srv != null) {
                                    BookingScreen(
                                        business = biz,
                                        service = srv,
                                        selectedDate = uiState.selectedDate,
                                        selectedSlot = uiState.selectedTimeSlot,
                                        availableSlots = uiState.availableTimeSlots,
                                        errorMessage = uiState.errorMessage,
                                        currentUser = uiState.currentUser,
                                        onSelectDate = { viewModel.selectDate(it) },
                                        onSelectSlot = { viewModel.selectTimeSlot(it) },
                                        onBack = { currentCustomerScreen = "detail" },
                                        onSubmitBooking = { name, phone, email, notes ->
                                            val booking = viewModel.createBooking(name, phone, email, notes)
                                            if (booking != null) {
                                                pendingPaymentBooking = booking
                                                activeCustomerTab = CustomerTab.BOOKINGS
                                                currentCustomerScreen = "home"
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                    CustomerTab.BOOKINGS -> {
                        CustomerBookingsScreen(
                            bookings = uiState.customerBookings,
                            onPayNow = { booking ->
                                pendingPaymentBooking = booking
                            },
                            onReschedule = { booking ->
                                pendingRescheduleBooking = booking
                            },
                            onCancel = { booking ->
                                viewModel.cancelBooking(booking.id)
                            }
                        )
                    }
                    CustomerTab.PAYMENTS -> {
                        CustomerPaymentsScreen(
                            payments = uiState.payments
                        )
                    }
                }
            }
        }

        if (showNotificationsSheet) {
            NotificationsSheet(
                notifications = uiState.notifications,
                onDismiss = { showNotificationsSheet = false },
                onMarkRead = { viewModel.markNotificationRead(it) }
            )
        }

        pendingPaymentBooking?.let { booking ->
            PayChanguPaymentDialog(
                booking = booking,
                errorMessage = uiState.errorMessage,
                onDismiss = { pendingPaymentBooking = null },
                onConfirmPayment = { method, account ->
                    val success = viewModel.processPayChanguPayment(booking.id, method, account)
                    if (success) {
                        pendingPaymentBooking = null
                    }
                }
            )
        }

        pendingRescheduleBooking?.let { booking ->
            RescheduleDialog(
                booking = booking,
                availableSlots = uiState.availableTimeSlots,
                errorMessage = uiState.errorMessage,
                onDismiss = { pendingRescheduleBooking = null },
                onConfirmReschedule = { newDate, newSlot ->
                    val success = viewModel.rescheduleBooking(booking.id, newDate, newSlot)
                    if (success) {
                        pendingRescheduleBooking = null
                    }
                }
            )
        }

        if (uiState.isPaymentSuccess) {
            AlertDialog(
                onDismissRequest = { viewModel.dismissPaymentSuccess() },
                title = { Text("Payment Confirmed! 💳🎉") },
                text = {
                    Text("Your PayChangu payment was processed successfully.\n\nTransaction Reference:\n${uiState.lastPaymentRef}")
                },
                confirmButton = {
                    Button(onClick = { viewModel.dismissPaymentSuccess() }) {
                        Text("Great!")
                    }
                }
            )
        }
    }
}
