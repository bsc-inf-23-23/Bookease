package com.example.bookease.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.bookease.data.BookEaseRepository
import com.example.bookease.model.AuthScreen
import com.example.bookease.model.Booking
import com.example.bookease.model.BookingStatus
import com.example.bookease.model.Business
import com.example.bookease.model.BusinessCategory
import com.example.bookease.model.NotificationItem
import com.example.bookease.model.Payment
import com.example.bookease.model.PaymentMethod
import com.example.bookease.model.PaymentStatus
import com.example.bookease.model.Service
import com.example.bookease.model.UserProfile
import com.example.bookease.model.UserRole
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BookEaseUiState(
    val authScreen: AuthScreen = AuthScreen.SPLASH,
    val currentUser: UserProfile? = null,
    val userRole: UserRole = UserRole.CUSTOMER,
    val selectedCategory: BusinessCategory = BusinessCategory.ALL,
    val searchQuery: String = "",
    val businesses: List<Business> = emptyList(),
    val filteredBusinesses: List<Business> = emptyList(),
    val selectedBusiness: Business? = null,
    val selectedService: Service? = null,
    val selectedDate: String = "2025-03-01",
    val selectedTimeSlot: String? = null,
    val availableTimeSlots: List<String> = emptyList(),
    val customerBookings: List<Booking> = emptyList(),
    val payments: List<Payment> = emptyList(),
    val notifications: List<NotificationItem> = emptyList(),
    val unreadNotificationCount: Int = 0,
    val adminBusiness: Business? = null,
    val adminBookings: List<Booking> = emptyList(),
    val isPaymentSuccess: Boolean = false,
    val lastPaymentRef: String? = null,
    val errorMessage: String? = null,
    val successMessage: String? = null,
    val isLoading: Boolean = false
)

class BookEaseViewModel(
    private val repository: BookEaseRepository = BookEaseRepository()
) : ViewModel() {

    private val _selectedCategory = MutableStateFlow(BusinessCategory.ALL)
    private val _searchQuery = MutableStateFlow("")
    private val _selectedBusiness = MutableStateFlow<Business?>(null)
    private val _selectedService = MutableStateFlow<Service?>(null)
    private val todayStr = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    private val _selectedDate = MutableStateFlow(todayStr)
    private val _selectedTimeSlot = MutableStateFlow<String?>(null)
    private val _isPaymentSuccess = MutableStateFlow(false)
    private val _lastPaymentRef = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _successMessage = MutableStateFlow<String?>(null)
    private val _isLoading = MutableStateFlow(false)

    val uiState: StateFlow<BookEaseUiState> = combine(
        combine(
            repository.authScreen,
            repository.currentUser,
            repository.userRole,
            _selectedCategory,
            _searchQuery
        ) { screen, user, role, category, query ->
            FiveParams(screen, user, role, category, query)
        },
        combine(
            repository.businesses,
            _selectedBusiness,
            _selectedService,
            _selectedDate,
            _selectedTimeSlot
        ) { businesses, selBiz, service, date, slot ->
            FiveParams2(businesses, selBiz, service, date, slot)
        },
        combine(
            repository.bookings,
            repository.payments,
            repository.notifications,
            repository.adminBusinessId,
            _isPaymentSuccess
        ) { bookings, payments, notices, adminBizId, isPaySuccess ->
            FiveParams3(bookings, payments, notices, adminBizId, isPaySuccess)
        },
        combine(
            _errorMessage,
            _successMessage,
            _isLoading
        ) { err, succ, loading ->
            Triple(err, succ, loading)
        }
    ) { p1, p2, p3, p4 ->
        val screen = p1.screen
        val user = p1.user
        val role = p1.role
        val category = p1.category
        val query = p1.query

        val allBusinesses = p2.businesses
        val selBiz = p2.selBiz
        val selService = p2.service
        val date = p2.date
        val slot = p2.slot

        val allBookings = p3.bookings
        val allPayments = p3.payments
        val notices = p3.notices
        val adminBizId = p3.adminBizId
        val isPaySuccess = p3.isPaySuccess
        val payRef = _lastPaymentRef.value

        val err = p4.first
        val succ = p4.second
        val loading = p4.third

        val filtered = allBusinesses.filter { b ->
            val matchCategory = (category == BusinessCategory.ALL || b.category == category)
            val matchQuery = (query.isBlank() || b.name.contains(query, ignoreCase = true) ||
                    b.description.contains(query, ignoreCase = true) ||
                    b.services.any { s -> s.name.contains(query, ignoreCase = true) })
            matchCategory && matchQuery
        }

        val availableSlots = if (selBiz != null) {
            repository.getAvailableTimeSlots(selBiz.id, date)
        } else emptyList()

        val activeNoticeList = notices.filter { it.forRole == role }
        val unreadCount = activeNoticeList.count { !it.isRead }

        val adminBiz = allBusinesses.find { it.id == adminBizId }
        val adminBookings = allBookings.filter { it.businessId == adminBizId }

        BookEaseUiState(
            authScreen = screen,
            currentUser = user,
            userRole = role,
            selectedCategory = category,
            searchQuery = query,
            businesses = allBusinesses,
            filteredBusinesses = filtered,
            selectedBusiness = selBiz,
            selectedService = selService,
            selectedDate = date,
            selectedTimeSlot = slot,
            availableTimeSlots = availableSlots,
            customerBookings = allBookings,
            payments = allPayments,
            notifications = activeNoticeList,
            unreadNotificationCount = unreadCount,
            adminBusiness = adminBiz,
            adminBookings = adminBookings,
            isPaymentSuccess = isPaySuccess,
            lastPaymentRef = payRef,
            errorMessage = err,
            successMessage = succ,
            isLoading = loading
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BookEaseUiState()
    )

    fun clearMessages() {
        _errorMessage.value = null
        _successMessage.value = null
    }

    fun setError(msg: String) {
        _errorMessage.value = msg
    }

    fun setSuccess(msg: String) {
        _successMessage.value = msg
    }

    fun navigateToAuthScreen(screen: AuthScreen) {
        repository.navigateToAuthScreen(screen)
    }

    fun loginUser(email: String, role: UserRole): Boolean {
        if (email.isBlank()) {
            _errorMessage.value = "Email is required"
            return false
        }
        if (!email.contains("@") || !email.contains(".")) {
            _errorMessage.value = "Invalid email format"
            return false
        }
        return repository.loginUser(email, role)
    }

    fun loginUserWithFirebase(email: String, password: String, onResult: (Boolean) -> Unit = {}) {
        if (email.isBlank()) {
            _errorMessage.value = "Email is required"
            onResult(false)
            return
        }
        if (password.isBlank()) {
            _errorMessage.value = "Password is required"
            onResult(false)
            return
        }
        if (!email.contains("@") || !email.contains(".")) {
            _errorMessage.value = "Invalid email format"
            onResult(false)
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.loginUserWithFirebase(email, password)
            _isLoading.value = false
            if (result.isSuccess) {
                _errorMessage.value = null
                onResult(true)
            } else {
                _errorMessage.value = result.exceptionOrNull()?.message ?: "Invalid email or password"
                onResult(false)
            }
        }
    }

    fun registerUser(name: String, email: String, phone: String, role: UserRole, businessName: String?): Boolean {
        if (name.isBlank()) {
            _errorMessage.value = "Full name is required"
            return false
        }
        if (email.isBlank()) {
            _errorMessage.value = "Email address is required"
            return false
        }
        if (!email.contains("@") || !email.contains(".")) {
            _errorMessage.value = "Invalid email format"
            return false
        }
        if (phone.isBlank()) {
            _errorMessage.value = "Phone number is required"
            return false
        }
        return repository.registerUser(name, email, phone, role, businessName)
    }

    fun registerUserWithFirebase(
        name: String,
        email: String,
        phone: String,
        role: UserRole,
        businessName: String?,
        password: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        if (name.isBlank()) {
            _errorMessage.value = "Full name is required"
            onResult(false)
            return
        }
        if (email.isBlank()) {
            _errorMessage.value = "Email address is required"
            onResult(false)
            return
        }
        if (!email.contains("@") || !email.contains(".")) {
            _errorMessage.value = "Invalid email format"
            onResult(false)
            return
        }
        if (phone.isBlank()) {
            _errorMessage.value = "Phone number is required"
            onResult(false)
            return
        }
        if (password.isBlank()) {
            _errorMessage.value = "Password is required"
            onResult(false)
            return
        }
        if (password.length < 6) {
            _errorMessage.value = "Password must be at least 6 characters"
            onResult(false)
            return
        }

        _isLoading.value = true
        viewModelScope.launch {
            val result = repository.registerUserInFirebase(name, email, phone, role, businessName, password)
            _isLoading.value = false
            if (result.isSuccess) {
                _successMessage.value = "Registration completed successfully!"
                _errorMessage.value = null
                onResult(true)
            } else {
                _errorMessage.value = result.exceptionOrNull()?.message ?: "Registration failed"
                onResult(false)
            }
        }
    }

    fun logout() {
        repository.logout()
    }

    fun toggleRole() {
        val current = uiState.value.userRole
        val newRole = if (current == UserRole.CUSTOMER) UserRole.BUSINESS_ADMIN else UserRole.CUSTOMER
        repository.setRole(newRole)
    }

    fun selectCategory(category: BusinessCategory) {
        _selectedCategory.value = category
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectBusiness(business: Business?) {
        _selectedBusiness.value = business
        _selectedService.value = null
        _selectedTimeSlot.value = null
    }

    fun selectService(service: Service?) {
        _selectedService.value = service
        _selectedTimeSlot.value = null
    }

    fun selectDate(date: String) {
        _selectedDate.value = date
        _selectedTimeSlot.value = null
    }

    fun selectTimeSlot(slot: String?) {
        _selectedTimeSlot.value = slot
    }

    fun createBooking(
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        notes: String
    ): Booking? {
        if (customerName.isBlank()) {
            _errorMessage.value = "Customer name is required"
            return null
        }
        if (customerPhone.isBlank()) {
            _errorMessage.value = "Phone number is required"
            return null
        }
        if (customerEmail.isBlank()) {
            _errorMessage.value = "Email is required"
            return null
        }
        if (!customerEmail.contains("@") || !customerEmail.contains(".")) {
            _errorMessage.value = "Invalid email address"
            return null
        }

        val biz = uiState.value.selectedBusiness ?: return null
        val srv = uiState.value.selectedService ?: return null
        val date = uiState.value.selectedDate
        val slot = uiState.value.selectedTimeSlot
            ?: run {
                _errorMessage.value = "Please select a time slot"
                return null
            }

        val booking = repository.createBooking(
            businessId = biz.id,
            serviceId = srv.id,
            customerName = customerName,
            customerPhone = customerPhone,
            customerEmail = customerEmail,
            date = date,
            timeSlot = slot,
            notes = notes
        )

        if (booking == null) {
            _errorMessage.value = "Slot is no longer available"
        }
        return booking
    }

    fun processPayChanguPayment(
        bookingId: String,
        paymentMethod: PaymentMethod,
        accountNumber: String
    ): Boolean {
        if (accountNumber.isBlank()) {
            _errorMessage.value = "Account number is required"
            return false
        }
        val cleanAcc = accountNumber.replace(" ", "").replace("-", "")
        if (cleanAcc.length < 9 || !cleanAcc.all { it.isDigit() || it == '+' }) {
            _errorMessage.value = "Invalid account number"
            return false
        }

        val booking = uiState.value.customerBookings.find { it.id == bookingId }
            ?: repository.bookings.value.find { it.id == bookingId }

        if (booking != null && booking.paymentStatus == PaymentStatus.PAID) {
            _errorMessage.value = "Booking is already paid"
            return false
        }

        val payment = repository.processPayChanguPayment(bookingId, paymentMethod, accountNumber)
        if (payment != null) {
            _isPaymentSuccess.value = true
            _lastPaymentRef.value = payment.reference
            _errorMessage.value = null
            return true
        } else {
            if (booking != null && booking.paymentStatus == PaymentStatus.PAID) {
                _errorMessage.value = "Booking is already paid"
            } else {
                _errorMessage.value = "Payment failed"
            }
            return false
        }
    }

    fun dismissPaymentSuccess() {
        _isPaymentSuccess.value = false
        _lastPaymentRef.value = null
    }

    fun cancelBooking(bookingId: String): Boolean {
        val booking = uiState.value.customerBookings.find { it.id == bookingId }
            ?: repository.bookings.value.find { it.id == bookingId }

        if (booking != null && booking.status == BookingStatus.CANCELLED) {
            _errorMessage.value = "Booking is already cancelled"
            return false
        }

        val success = repository.cancelBooking(bookingId)
        if (!success) {
            _errorMessage.value = "Booking is already cancelled"
        }
        return success
    }

    fun rescheduleBooking(bookingId: String, newDate: String, newTimeSlot: String): Boolean {
        val booking = uiState.value.customerBookings.find { it.id == bookingId }
            ?: repository.bookings.value.find { it.id == bookingId }

        if (booking != null && booking.status == BookingStatus.CANCELLED) {
            _errorMessage.value = "Cannot reschedule a cancelled booking"
            return false
        }

        val success = repository.rescheduleBooking(bookingId, newDate, newTimeSlot)
        if (!success) {
            if (booking != null && booking.status == BookingStatus.CANCELLED) {
                _errorMessage.value = "Cannot reschedule a cancelled booking"
            } else {
                _errorMessage.value = "Selected slot is already booked"
            }
        }
        return success
    }

    fun adminAddService(name: String, description: String, price: Double, duration: Int, category: String): Boolean {
        if (name.isBlank()) {
            _errorMessage.value = "Service name cannot be empty"
            return false
        }
        if (price < 0) {
            _errorMessage.value = "Price cannot be negative"
            return false
        }

        val bizId = uiState.value.adminBusiness?.id ?: return false
        val service = Service(
            id = "s_${System.currentTimeMillis().toString().takeLast(6)}",
            businessId = bizId,
            name = name,
            description = description,
            price = price,
            durationMinutes = duration,
            category = category
        )
        val res = repository.adminAddService(bizId, service)
        if (res.isFailure) {
            _errorMessage.value = res.exceptionOrNull()?.message
            return false
        }
        _errorMessage.value = null
        return true
    }

    fun adminUpdateService(service: Service): Boolean {
        if (service.name.isBlank()) {
            _errorMessage.value = "Service name cannot be empty"
            return false
        }
        if (service.price < 0) {
            _errorMessage.value = "Price cannot be negative"
            return false
        }

        val bizId = uiState.value.adminBusiness?.id ?: return false
        val res = repository.adminUpdateService(bizId, service)
        if (res.isFailure) {
            _errorMessage.value = res.exceptionOrNull()?.message
            return false
        }
        _errorMessage.value = null
        return true
    }

    fun adminDeleteService(serviceId: String) {
        val bizId = uiState.value.adminBusiness?.id ?: return
        repository.adminDeleteService(bizId, serviceId)
    }

    fun adminUpdateBookingStatus(bookingId: String, status: BookingStatus) {
        repository.adminUpdateBookingStatus(bookingId, status)
    }

    fun adminAddUnavailableDate(date: String) {
        val bizId = uiState.value.adminBusiness?.id ?: return
        repository.adminAddUnavailableDate(bizId, date)
    }

    fun adminRemoveUnavailableDate(date: String) {
        val bizId = uiState.value.adminBusiness?.id ?: return
        repository.adminRemoveUnavailableDate(bizId, date)
    }

    fun adminUpdateProfile(name: String, phone: String, address: String, operatingHours: String, description: String) {
        val bizId = uiState.value.adminBusiness?.id ?: return
        repository.adminUpdateBusinessProfile(bizId, name, phone, address, operatingHours, description)
    }

    fun markNotificationRead(id: String) {
        repository.markNotificationRead(id)
    }
}

private data class FiveParams(
    val screen: AuthScreen,
    val user: UserProfile?,
    val role: UserRole,
    val category: BusinessCategory,
    val query: String
)

private data class FiveParams2(
    val businesses: List<Business>,
    val selBiz: Business?,
    val service: Service?,
    val date: String,
    val slot: String?
)

private data class FiveParams3(
    val bookings: List<Booking>,
    val payments: List<Payment>,
    val notices: List<NotificationItem>,
    val adminBizId: String,
    val isPaySuccess: Boolean
)
