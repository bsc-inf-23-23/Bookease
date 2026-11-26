package com.example.bookease.data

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
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.util.UUID

class BookEaseRepository(
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.IO)
) {

    private val firebaseAuth: FirebaseAuth?
        get() = try {
            FirebaseAuth.getInstance()
        } catch (e: Exception) {
            println("FirebaseAuth not available: ${e.message}")
            null
        }

    private val firebaseFirestore: FirebaseFirestore?
        get() = try {
            FirebaseFirestore.getInstance()
        } catch (e: Exception) {
            println("FirebaseFirestore not available: ${e.message}")
            null
        }

    private var businessesListener: ListenerRegistration? = null
    private var bookingsListener: ListenerRegistration? = null
    private var paymentsListener: ListenerRegistration? = null

    private val defaultTimeSlots = listOf(
        "08:00 AM", "09:00 AM", "10:00 AM", "11:00 AM",
        "01:00 PM", "02:00 PM", "03:00 PM", "04:00 PM", "05:00 PM"
    )

    private val _businesses = MutableStateFlow<List<Business>>(emptyList())
    val businesses: StateFlow<List<Business>> = _businesses.asStateFlow()

    private val _bookings = MutableStateFlow<List<Booking>>(emptyList())
    val bookings: StateFlow<List<Booking>> = _bookings.asStateFlow()

    private val _payments = MutableStateFlow<List<Payment>>(emptyList())
    val payments: StateFlow<List<Payment>> = _payments.asStateFlow()

    private val _notifications = MutableStateFlow<List<NotificationItem>>(emptyList())
    val notifications: StateFlow<List<NotificationItem>> = _notifications.asStateFlow()

    private val _userRole = MutableStateFlow(UserRole.CUSTOMER)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    private val _adminBusinessId = MutableStateFlow("")
    val adminBusinessId: StateFlow<String> = _adminBusinessId.asStateFlow()

    private val _authScreen = MutableStateFlow(AuthScreen.SPLASH)
    val authScreen: StateFlow<AuthScreen> = _authScreen.asStateFlow()

    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    init {
        initFirebaseListeners()
    }

    private fun initFirebaseListeners() {
        val firestore = firebaseFirestore ?: return
        val auth = firebaseAuth ?: return

        businessesListener = firestore.collection("businesses").addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener

            scope.launch {
                val list = mutableListOf<Business>()
                for (doc in snapshot.documents) {
                    val id = doc.getString("id") ?: doc.id
                    val name = doc.getString("name") ?: ""
                    val categoryStr = doc.getString("category") ?: "ALL"
                    val category = BusinessCategory.fromString(categoryStr)
                    val rating = doc.getDouble("rating") ?: 5.0
                    val reviewCount = doc.getLong("reviewCount")?.toInt() ?: 0
                    val address = doc.getString("address") ?: ""
                    val phone = doc.getString("phone") ?: ""
                    val email = doc.getString("email") ?: ""
                    val description = doc.getString("description") ?: ""
                    val operatingHours = doc.getString("operatingHours") ?: "08:00 AM - 06:00 PM"
                    @Suppress("UNCHECKED_CAST")
                    val unavailableDates = (doc.get("unavailableDates") as? List<String>) ?: emptyList()

                    val servicesSnapshot = firestore.collection("businesses")
                        .document(id)
                        .collection("services")
                        .get().await()

                    val servicesList = servicesSnapshot.documents.map { sDoc ->
                        Service(
                            id = sDoc.getString("id") ?: sDoc.id,
                            businessId = sDoc.getString("businessId") ?: id,
                            name = sDoc.getString("name") ?: "",
                            description = sDoc.getString("description") ?: "",
                            price = sDoc.getDouble("price") ?: 0.0,
                            durationMinutes = sDoc.getLong("durationMinutes")?.toInt() ?: 30,
                            category = sDoc.getString("category") ?: "General"
                        )
                    }

                    list.add(
                        Business(
                            id = id,
                            name = name,
                            category = category,
                            rating = rating,
                            reviewCount = reviewCount,
                            address = address,
                            phone = phone,
                            email = email,
                            description = description,
                            operatingHours = operatingHours,
                            services = servicesList,
                            unavailableDates = unavailableDates
                        )
                    )
                }
                _businesses.value = list
            }
        }

        bookingsListener = firestore.collection("bookings").addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener
            val list = snapshot.documents.mapNotNull { doc ->
                val id = doc.getString("id") ?: doc.id
                val businessId = doc.getString("businessId") ?: ""
                val businessName = doc.getString("businessName") ?: ""
                val serviceId = doc.getString("serviceId") ?: ""
                val serviceName = doc.getString("serviceName") ?: ""
                val servicePrice = doc.getDouble("servicePrice") ?: 0.0
                val customerUserId = doc.getString("customerUserId") ?: ""
                val customerName = doc.getString("customerName") ?: ""
                val customerPhone = doc.getString("customerPhone") ?: ""
                val customerEmail = doc.getString("customerEmail") ?: ""
                val date = doc.getString("date") ?: ""
                val timeSlot = doc.getString("timeSlot") ?: ""
                val statusStr = doc.getString("status")
                val paymentStatusStr = doc.getString("paymentStatus")
                val paymentRef = doc.getString("paymentRef")
                val notes = doc.getString("notes") ?: ""
                val createdAt = doc.getString("createdAt") ?: ""

                Booking(
                    id = id,
                    businessId = businessId,
                    businessName = businessName,
                    serviceId = serviceId,
                    serviceName = serviceName,
                    servicePrice = servicePrice,
                    customerUserId = customerUserId,
                    customerName = customerName,
                    customerPhone = customerPhone,
                    customerEmail = customerEmail,
                    date = date,
                    timeSlot = timeSlot,
                    status = BookingStatus.fromString(statusStr),
                    paymentStatus = PaymentStatus.fromString(paymentStatusStr),
                    paymentRef = paymentRef,
                    notes = notes,
                    createdAt = createdAt
                )
            }
            _bookings.value = list
        }

        paymentsListener = firestore.collection("payments").addSnapshotListener { snapshot, error ->
            if (error != null || snapshot == null) return@addSnapshotListener
            val list = snapshot.documents.mapNotNull { doc ->
                val id = doc.getString("id") ?: doc.id
                val bookingId = doc.getString("bookingId") ?: ""
                val businessName = doc.getString("businessName") ?: ""
                val serviceName = doc.getString("serviceName") ?: ""
                val amount = doc.getDouble("amount") ?: 0.0
                val bookingFee = doc.getDouble("bookingFee") ?: 500.0
                val methodStr = doc.getString("paymentMethod")
                val accountNumber = doc.getString("accountNumber") ?: ""
                val reference = doc.getString("reference") ?: ""
                val statusStr = doc.getString("status")
                val timestamp = doc.getString("timestamp") ?: ""

                Payment(
                    id = id,
                    bookingId = bookingId,
                    businessName = businessName,
                    serviceName = serviceName,
                    amount = amount,
                    bookingFee = bookingFee,
                    paymentMethod = PaymentMethod.fromString(methodStr),
                    accountNumber = accountNumber,
                    reference = reference,
                    status = PaymentStatus.fromString(statusStr),
                    timestamp = timestamp
                )
            }
            _payments.value = list
        }

        auth.addAuthStateListener { firebaseAuthInstance ->
            val firebaseUser = firebaseAuthInstance.currentUser
            if (firebaseUser != null) {
                val uid = firebaseUser.uid
                scope.launch {
                    try {
                        val doc = firestore.collection("users").document(uid).get().await()
                        if (doc.exists()) {
                            val roleStr = doc.getString("role")
                            val role = UserRole.fromString(roleStr)
                            val profile = UserProfile(
                                id = uid,
                                name = doc.getString("name") ?: (firebaseUser.displayName ?: ""),
                                email = firebaseUser.email ?: "",
                                phone = doc.getString("phone") ?: "",
                                role = role,
                                businessId = doc.getString("businessId"),
                                businessName = doc.getString("businessName")
                            )
                            _currentUser.value = profile
                            _userRole.value = role
                            if (role == UserRole.BUSINESS_ADMIN || role == UserRole.ADMIN) {
                                profile.businessId?.let { _adminBusinessId.value = it }
                            }
                        }
                    } catch (e: Exception) {
                        println("Error loading user profile: ${e.message}")
                    }
                }
            } else {
                _currentUser.value = null
            }
        }
    }

    fun navigateToAuthScreen(screen: AuthScreen) {
        _authScreen.value = screen
    }

    suspend fun registerUserInFirebase(
        name: String,
        email: String,
        phone: String,
        role: UserRole,
        businessName: String?,
        password: String
    ): Result<String> {
        if (name.isBlank()) return Result.failure(Exception("Full name is required"))
        if (email.isBlank()) return Result.failure(Exception("Email address is required"))
        if (!isValidEmail(email)) return Result.failure(Exception("Invalid email format"))
        if (phone.isBlank()) return Result.failure(Exception("Phone number is required"))
        if (password.isBlank()) return Result.failure(Exception("Password is required"))
        if (password.length < 6) return Result.failure(Exception("Password must be at least 6 characters"))
        if ((role == UserRole.BUSINESS_ADMIN || role == UserRole.ADMIN) && businessName.isNull_or_blank()) {
            return Result.failure(Exception("Business name is required for Business Admin"))
        }

        val auth = firebaseAuth ?: return Result.failure(Exception("Firebase Authentication is not initialized."))
        val firestore = firebaseFirestore ?: return Result.failure(Exception("Cloud Firestore is not initialized."))

        return try {
            val authResult = auth.createUserWithEmailAndPassword(email.trim(), password).await()
            val uid = authResult.user?.uid ?: throw Exception("User registration failed")

            var bizId: String? = null
            if (role == UserRole.BUSINESS_ADMIN || role == UserRole.ADMIN) {
                bizId = "biz_${UUID.randomUUID().toString().take(6)}"
                val newBiz = Business(
                    id = bizId,
                    name = businessName ?: "My Business",
                    category = BusinessCategory.SALON,
                    phone = phone,
                    email = email,
                    description = "Newly registered appointment business on BookEase."
                )
                val bizMap = mapOf(
                    "id" to newBiz.id,
                    "name" to newBiz.name,
                    "category" to newBiz.category.name,
                    "rating" to newBiz.rating,
                    "reviewCount" to newBiz.reviewCount,
                    "address" to newBiz.address,
                    "phone" to newBiz.phone,
                    "email" to newBiz.email,
                    "description" to newBiz.description,
                    "operatingHours" to newBiz.operatingHours,
                    "unavailableDates" to emptyList<String>()
                )
                firestore.collection("businesses").document(bizId).set(bizMap).await()
            }

            val userMap = mapOf(
                "id" to uid,
                "name" to name.trim(),
                "email" to email.trim(),
                "phone" to phone.trim(),
                "role" to role.name,
                "businessId" to bizId,
                "businessName" to businessName
            )
            firestore.collection("users").document(uid).set(userMap).await()

            auth.signOut()
            _authScreen.value = AuthScreen.LOGIN
            Result.success("Registration completed successfully!")
        } catch (e: Exception) {
            println("Firebase registration error: ${e.message}")
            val msg = when {
                e.message?.contains("network", ignoreCase = true) == true ->
                    "Network error connecting to Firebase. Please verify device internet and ensure Email/Password sign-in is enabled in Firebase Console (project bookease-da321)."
                e.message?.contains("already in use", ignoreCase = true) == true || e.message?.contains("email-already-in-use", ignoreCase = true) == true ->
                    "This email address is already registered. Please Log In."
                e.message?.contains("weak-password", ignoreCase = true) == true ->
                    "Password is too weak. Please use at least 6 characters."
                else -> e.localizedMessage ?: e.message ?: "Registration failed in Firebase"
            }
            Result.failure(Exception(msg))
        }
    }

    suspend fun loginUserWithFirebase(email: String, password: String): Result<UserProfile> {
        if (email.isBlank()) return Result.failure(Exception("Email is required"))
        if (password.isBlank()) return Result.failure(Exception("Password is required"))
        if (!isValidEmail(email)) return Result.failure(Exception("Invalid email format"))

        val auth = firebaseAuth ?: return Result.failure(Exception("Firebase Authentication is not initialized."))
        val firestore = firebaseFirestore ?: return Result.failure(Exception("Cloud Firestore is not initialized."))

        return try {
            val authResult = auth.signInWithEmailAndPassword(email.trim(), password).await()
            val uid = authResult.user?.uid ?: throw Exception("Authentication failed")

            val doc = firestore.collection("users").document(uid).get().await()
            val roleStr = if (doc.exists()) doc.getString("role") else null
            val role = UserRole.fromString(roleStr)

            val profile = UserProfile(
                id = uid,
                name = if (doc.exists()) (doc.getString("name") ?: "") else "User",
                email = authResult.user?.email ?: email,
                phone = if (doc.exists()) (doc.getString("phone") ?: "") else "",
                role = role,
                businessId = if (doc.exists()) doc.getString("businessId") else null,
                businessName = if (doc.exists()) doc.getString("businessName") else null
            )

            _currentUser.value = profile
            _userRole.value = role
            if (role == UserRole.BUSINESS_ADMIN || role == UserRole.ADMIN) {
                profile.businessId?.let { _adminBusinessId.value = it }
            }
            _authScreen.value = AuthScreen.MAIN_APP

            Result.success(profile)
        } catch (e: Exception) {
            println("Firebase sign-in error: ${e.message}")
            val msg = when {
                e.message?.contains("network", ignoreCase = true) == true ->
                    "Network error connecting to Firebase. Please verify device internet and ensure Email/Password sign-in is enabled in Firebase Console (project bookease-da321)."
                e.message?.contains("no user record", ignoreCase = true) == true || e.message?.contains("user-not-found", ignoreCase = true) == true ->
                    "Account not found. Please Sign Up first."
                e.message?.contains("invalid-credential", ignoreCase = true) == true || e.message?.contains("wrong-password", ignoreCase = true) == true ->
                    "Incorrect password. Please try again."
                else -> e.localizedMessage ?: e.message ?: "Invalid email or password"
            }
            Result.failure(Exception(msg))
        }
    }

    fun loginUser(email: String, role: UserRole): Boolean {
        if (email.isBlank()) return false
        val user = UserProfile("usr_${UUID.randomUUID().toString().take(6)}", "User", email, "", role, businessId = "biz_salon_1")
        _currentUser.value = user
        _userRole.value = role
        if (role == UserRole.BUSINESS_ADMIN || role == UserRole.ADMIN) {
            _adminBusinessId.value = "biz_salon_1"
        }
        _authScreen.value = AuthScreen.MAIN_APP
        return true
    }

    fun registerUser(name: String, email: String, phone: String, role: UserRole, businessName: String?): Boolean {
        _currentUser.value = null
        _authScreen.value = AuthScreen.LOGIN
        return true
    }

    fun logout() {
        firebaseAuth?.signOut()
        _currentUser.value = null
        _authScreen.value = AuthScreen.LOGIN
    }

    fun setRole(role: UserRole) {
        _userRole.value = role
    }

    fun setAdminBusiness(businessId: String) {
        _adminBusinessId.value = businessId
    }

    fun addBusiness(business: Business) {
        _businesses.update { list ->
            if (list.any { it.id == business.id }) {
                list.map { if (it.id == business.id) business else it }
            } else {
                list + business
            }
        }
    }

    fun getAvailableTimeSlots(businessId: String, date: String): List<String> {
        val business = _businesses.value.find { it.id == businessId } ?: return defaultTimeSlots
        if (business.unavailableDates.contains(date)) {
            return emptyList()
        }

        val bookedSlots = _bookings.value
            .filter { it.businessId == businessId && it.date == date && it.status != BookingStatus.CANCELLED }
            .map { it.timeSlot }

        return defaultTimeSlots.filter { !bookedSlots.contains(it) }
    }

    suspend fun createBookingInFirebase(
        businessId: String,
        serviceId: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        date: String,
        timeSlot: String,
        notes: String
    ): Result<Booking> {
        if (customerName.isBlank()) return Result.failure(Exception("Customer name is required"))
        if (customerPhone.isBlank()) return Result.failure(Exception("Phone number is required"))
        if (customerEmail.isBlank()) return Result.failure(Exception("Email is required"))
        if (!isValidEmail(customerEmail)) return Result.failure(Exception("Invalid email address"))

        val business = _businesses.value.find { it.id == businessId }
            ?: return Result.failure(Exception("Selected business not found"))

        if (business.unavailableDates.contains(date)) {
            return Result.failure(Exception("Business is closed on selected date"))
        }

        val service = business.services.find { it.id == serviceId }
            ?: return Result.failure(Exception("Selected service not found"))

        val isAlreadyBooked = _bookings.value.any {
            it.businessId == businessId && it.date == date && it.timeSlot == timeSlot && it.status != BookingStatus.CANCELLED
        }
        if (isAlreadyBooked) {
            return Result.failure(Exception("Slot is no longer available"))
        }

        val bookingId = "bk_${UUID.randomUUID().toString().take(6)}"
        val newBooking = Booking(
            id = bookingId,
            businessId = business.id,
            businessName = business.name,
            serviceId = service.id,
            serviceName = service.name,
            servicePrice = service.price,
            customerUserId = _currentUser.value?.id ?: "",
            customerName = customerName.trim(),
            customerPhone = customerPhone.trim(),
            customerEmail = customerEmail.trim(),
            date = date,
            timeSlot = timeSlot,
            status = BookingStatus.PENDING,
            paymentStatus = PaymentStatus.UNPAID,
            notes = notes
        )

        val firestore = firebaseFirestore
        if (firestore != null) {
            try {
                val map = mapOf(
                    "id" to newBooking.id,
                    "businessId" to newBooking.businessId,
                    "businessName" to newBooking.businessName,
                    "serviceId" to newBooking.serviceId,
                    "serviceName" to newBooking.serviceName,
                    "servicePrice" to newBooking.servicePrice,
                    "customerUserId" to newBooking.customerUserId,
                    "customerName" to newBooking.customerName,
                    "customerPhone" to newBooking.customerPhone,
                    "customerEmail" to newBooking.customerEmail,
                    "date" to newBooking.date,
                    "timeSlot" to newBooking.timeSlot,
                    "status" to newBooking.status.name,
                    "paymentStatus" to newBooking.paymentStatus.name,
                    "notes" to newBooking.notes,
                    "createdAt" to newBooking.createdAt
                )
                firestore.collection("bookings").document(bookingId).set(map).await()
            } catch (e: Exception) {
                _bookings.update { listOf(newBooking) + it }
            }
        } else {
            _bookings.update { listOf(newBooking) + it }
        }

        return Result.success(newBooking)
    }

    fun createBooking(
        businessId: String,
        serviceId: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        date: String,
        timeSlot: String,
        notes: String
    ): Booking? {
        if (customerName.isBlank() || customerPhone.isBlank() || customerEmail.isBlank()) return null
        if (!isValidEmail(customerEmail)) return null

        val business = _businesses.value.find { it.id == businessId } ?: return null
        if (business.unavailableDates.contains(date)) return null

        val service = business.services.find { it.id == serviceId } ?: return null

        val isAlreadyBooked = _bookings.value.any {
            it.businessId == businessId && it.date == date && it.timeSlot == timeSlot && it.status != BookingStatus.CANCELLED
        }
        if (isAlreadyBooked) return null

        val newBooking = Booking(
            id = "bk_${UUID.randomUUID().toString().take(6)}",
            businessId = business.id,
            businessName = business.name,
            serviceId = service.id,
            serviceName = service.name,
            servicePrice = service.price,
            customerUserId = _currentUser.value?.id ?: "",
            customerName = customerName,
            customerPhone = customerPhone,
            customerEmail = customerEmail,
            date = date,
            timeSlot = timeSlot,
            status = BookingStatus.PENDING,
            paymentStatus = PaymentStatus.UNPAID,
            notes = notes
        )

        _bookings.update { listOf(newBooking) + it }
        return newBooking
    }

    suspend fun processPayChanguPaymentInFirebase(
        bookingId: String,
        paymentMethod: PaymentMethod,
        accountNumber: String
    ): Result<Payment> {
        if (accountNumber.isBlank()) return Result.failure(Exception("Account number is required"))
        if (!isValidMalawiPhoneOrAccount(accountNumber)) return Result.failure(Exception("Invalid account number"))

        val booking = _bookings.value.find { it.id == bookingId }
            ?: return Result.failure(Exception("Booking not found"))

        if (booking.paymentStatus == PaymentStatus.PAID) {
            return Result.failure(Exception("Booking is already paid"))
        }

        val ref = "PAY-CHG-${(100000..999999).random()}"
        val paymentId = "pm_${UUID.randomUUID().toString().take(6)}"

        val payment = Payment(
            id = paymentId,
            bookingId = bookingId,
            businessName = booking.businessName,
            serviceName = booking.serviceName,
            amount = booking.servicePrice,
            bookingFee = 500.0,
            paymentMethod = paymentMethod,
            accountNumber = accountNumber,
            reference = ref,
            status = PaymentStatus.PAID,
            timestamp = "Just now"
        )

        val firestore = firebaseFirestore
        if (firestore != null) {
            try {
                val pMap = mapOf(
                    "id" to payment.id,
                    "bookingId" to payment.bookingId,
                    "businessName" to payment.businessName,
                    "serviceName" to payment.serviceName,
                    "amount" to payment.amount,
                    "bookingFee" to payment.bookingFee,
                    "paymentMethod" to payment.paymentMethod.name,
                    "accountNumber" to payment.accountNumber,
                    "reference" to payment.reference,
                    "status" to payment.status.name,
                    "timestamp" to payment.timestamp
                )
                firestore.collection("payments").document(paymentId).set(pMap).await()

                firestore.collection("bookings").document(bookingId).update(
                    mapOf(
                        "status" to BookingStatus.CONFIRMED.name,
                        "paymentStatus" to PaymentStatus.PAID.name,
                        "paymentRef" to ref
                    )
                ).await()
            } catch (e: Exception) {
                updateLocalPaymentAndBooking(bookingId, payment, ref)
            }
        } else {
            updateLocalPaymentAndBooking(bookingId, payment, ref)
        }

        return Result.success(payment)
    }

    private fun updateLocalPaymentAndBooking(bookingId: String, payment: Payment, ref: String) {
        _bookings.update { list ->
            list.map {
                if (it.id == bookingId) {
                    it.copy(
                        status = BookingStatus.CONFIRMED,
                        paymentStatus = PaymentStatus.PAID,
                        paymentRef = ref
                    )
                } else it
            }
        }
        _payments.update { listOf(payment) + it }
    }

    fun processPayChanguPayment(
        bookingId: String,
        paymentMethod: PaymentMethod,
        accountNumber: String
    ): Payment? {
        if (accountNumber.isBlank() || !isValidMalawiPhoneOrAccount(accountNumber)) return null
        val booking = _bookings.value.find { it.id == bookingId } ?: return null
        if (booking.paymentStatus == PaymentStatus.PAID) return null

        val ref = "PAY-CHG-${(100000..999999).random()}"
        val payment = Payment(
            id = "pm_${UUID.randomUUID().toString().take(6)}",
            bookingId = bookingId,
            businessName = booking.businessName,
            serviceName = booking.serviceName,
            amount = booking.servicePrice,
            bookingFee = 500.0,
            paymentMethod = paymentMethod,
            accountNumber = accountNumber,
            reference = ref,
            status = PaymentStatus.PAID,
            timestamp = "Just now"
        )

        updateLocalPaymentAndBooking(bookingId, payment, ref)
        return payment
    }

    suspend fun cancelBookingInFirebase(bookingId: String): Result<Boolean> {
        val booking = _bookings.value.find { it.id == bookingId }
            ?: return Result.failure(Exception("Booking not found"))

        if (booking.status == BookingStatus.CANCELLED) {
            return Result.failure(Exception("Booking is already cancelled"))
        }

        val firestore = firebaseFirestore
        if (firestore != null) {
            try {
                firestore.collection("bookings").document(bookingId)
                    .update("status", BookingStatus.CANCELLED.name).await()
            } catch (e: Exception) {
                cancelBookingLocal(bookingId)
            }
        } else {
            cancelBookingLocal(bookingId)
        }
        return Result.success(true)
    }

    fun cancelBooking(bookingId: String): Boolean {
        val booking = _bookings.value.find { it.id == bookingId } ?: return false
        if (booking.status == BookingStatus.CANCELLED) return false
        return cancelBookingLocal(bookingId)
    }

    private fun cancelBookingLocal(bookingId: String): Boolean {
        var found = false
        _bookings.update { list ->
            list.map {
                if (it.id == bookingId) {
                    found = true
                    it.copy(status = BookingStatus.CANCELLED)
                } else it
            }
        }
        return found
    }

    suspend fun rescheduleBookingInFirebase(
        bookingId: String,
        newDate: String,
        newTimeSlot: String
    ): Result<Boolean> {
        val booking = _bookings.value.find { it.id == bookingId }
            ?: return Result.failure(Exception("Booking not found"))

        if (booking.status == BookingStatus.CANCELLED) {
            return Result.failure(Exception("Cannot reschedule a cancelled booking"))
        }

        val business = _businesses.value.find { it.id == booking.businessId }
        if (business != null && business.unavailableDates.contains(newDate)) {
            return Result.failure(Exception("Business is closed on selected date"))
        }

        val isSlotBooked = _bookings.value.any {
            it.businessId == booking.businessId && it.date == newDate && it.timeSlot == newTimeSlot &&
                    it.id != bookingId && it.status != BookingStatus.CANCELLED
        }
        if (isSlotBooked) {
            return Result.failure(Exception("Selected slot is already booked"))
        }

        val firestore = firebaseFirestore
        if (firestore != null) {
            try {
                firestore.collection("bookings").document(bookingId).update(
                    mapOf(
                        "date" to newDate,
                        "timeSlot" to newTimeSlot
                    )
                ).await()
            } catch (e: Exception) {
                rescheduleBookingLocal(bookingId, newDate, newTimeSlot)
            }
        } else {
            rescheduleBookingLocal(bookingId, newDate, newTimeSlot)
        }

        return Result.success(true)
    }

    fun rescheduleBooking(bookingId: String, newDate: String, newTimeSlot: String): Boolean {
        val booking = _bookings.value.find { it.id == bookingId } ?: return false
        if (booking.status == BookingStatus.CANCELLED) return false

        val business = _businesses.value.find { it.id == booking.businessId }
        if (business != null && business.unavailableDates.contains(newDate)) return false

        val isSlotBooked = _bookings.value.any {
            it.businessId == booking.businessId && it.date == newDate && it.timeSlot == newTimeSlot &&
                    it.id != bookingId && it.status != BookingStatus.CANCELLED
        }
        if (isSlotBooked) return false

        return rescheduleBookingLocal(bookingId, newDate, newTimeSlot)
    }

    private fun rescheduleBookingLocal(bookingId: String, newDate: String, newTimeSlot: String): Boolean {
        var updated = false
        _bookings.update { list ->
            list.map {
                if (it.id == bookingId) {
                    updated = true
                    it.copy(date = newDate, timeSlot = newTimeSlot)
                } else it
            }
        }
        return updated
    }

    suspend fun adminAddServiceInFirebase(
        businessId: String,
        name: String,
        description: String,
        price: Double,
        duration: Int,
        category: String
    ): Result<Service> {
        if (name.isBlank()) return Result.failure(Exception("Service name cannot be empty"))
        if (price < 0) return Result.failure(Exception("Price cannot be negative"))
        if (duration <= 0) return Result.failure(Exception("Duration must be valid"))

        val serviceId = "s_${UUID.randomUUID().toString().take(6)}"
        val service = Service(
            id = serviceId,
            businessId = businessId,
            name = name.trim(),
            description = description.trim(),
            price = price,
            durationMinutes = duration,
            category = category
        )

        val firestore = firebaseFirestore
        if (firestore != null) {
            try {
                val map = mapOf(
                    "id" to service.id,
                    "businessId" to service.businessId,
                    "name" to service.name,
                    "description" to service.description,
                    "price" to service.price,
                    "durationMinutes" to service.durationMinutes,
                    "category" to service.category
                )
                firestore.collection("businesses")
                    .document(businessId)
                    .collection("services")
                    .document(serviceId)
                    .set(map).await()
            } catch (e: Exception) {
                adminAddServiceLocal(businessId, service)
            }
        } else {
            adminAddServiceLocal(businessId, service)
        }

        return Result.success(service)
    }

    fun adminAddService(businessId: String, service: Service): Result<Service> {
        if (service.name.isBlank()) return Result.failure(Exception("Service name cannot be empty"))
        if (service.price < 0) return Result.failure(Exception("Price cannot be negative"))
        adminAddServiceLocal(businessId, service)
        return Result.success(service)
    }

    private fun adminAddServiceLocal(businessId: String, service: Service) {
        _businesses.update { list ->
            list.map { b ->
                if (b.id == businessId) {
                    b.copy(services = b.services + service)
                } else b
            }
        }
    }

    suspend fun adminUpdateServiceInFirebase(businessId: String, service: Service): Result<Boolean> {
        if (service.name.isBlank()) return Result.failure(Exception("Service name cannot be empty"))
        if (service.price < 0) return Result.failure(Exception("Price cannot be negative"))

        val firestore = firebaseFirestore
        if (firestore != null) {
            try {
                val map = mapOf(
                    "id" to service.id,
                    "businessId" to service.businessId,
                    "name" to service.name,
                    "description" to service.description,
                    "price" to service.price,
                    "durationMinutes" to service.durationMinutes,
                    "category" to service.category
                )
                firestore.collection("businesses")
                    .document(businessId)
                    .collection("services")
                    .document(service.id)
                    .set(map).await()
            } catch (e: Exception) {
                adminUpdateServiceLocal(businessId, service)
            }
        } else {
            adminUpdateServiceLocal(businessId, service)
        }
        return Result.success(true)
    }

    fun adminUpdateService(businessId: String, service: Service): Result<Boolean> {
        if (service.name.isBlank()) return Result.failure(Exception("Service name cannot be empty"))
        if (service.price < 0) return Result.failure(Exception("Price cannot be negative"))
        adminUpdateServiceLocal(businessId, service)
        return Result.success(true)
    }

    private fun adminUpdateServiceLocal(businessId: String, service: Service) {
        _businesses.update { list ->
            list.map { b ->
                if (b.id == businessId) {
                    b.copy(services = b.services.map { if (it.id == service.id) service else it })
                } else b
            }
        }
    }

    suspend fun adminDeleteServiceInFirebase(businessId: String, serviceId: String): Result<Boolean> {
        val firestore = firebaseFirestore
        if (firestore != null) {
            try {
                firestore.collection("businesses")
                    .document(businessId)
                    .collection("services")
                    .document(serviceId)
                    .delete().await()
            } catch (e: Exception) {
                adminDeleteServiceLocal(businessId, serviceId)
            }
        } else {
            adminDeleteServiceLocal(businessId, serviceId)
        }
        return Result.success(true)
    }

    fun adminDeleteService(businessId: String, serviceId: String) {
        adminDeleteServiceLocal(businessId, serviceId)
    }

    private fun adminDeleteServiceLocal(businessId: String, serviceId: String) {
        _businesses.update { list ->
            list.map { b ->
                if (b.id == businessId) {
                    b.copy(services = b.services.filter { it.id != serviceId })
                } else b
            }
        }
    }

    fun adminUpdateBookingStatus(bookingId: String, newStatus: BookingStatus) {
        _bookings.update { list ->
            list.map {
                if (it.id == bookingId) it.copy(status = newStatus) else it
            }
        }
    }

    suspend fun adminAddUnavailableDateInFirebase(businessId: String, date: String): Result<Boolean> {
        val business = _businesses.value.find { it.id == businessId }
            ?: return Result.failure(Exception("Business not found"))
        if (business.unavailableDates.contains(date)) return Result.success(true)

        val updatedDates = business.unavailableDates + date
        val firestore = firebaseFirestore
        if (firestore != null) {
            try {
                firestore.collection("businesses").document(businessId)
                    .update("unavailableDates", updatedDates).await()
            } catch (e: Exception) {
                adminAddUnavailableDateLocal(businessId, date)
            }
        } else {
            adminAddUnavailableDateLocal(businessId, date)
        }
        return Result.success(true)
    }

    fun adminAddUnavailableDate(businessId: String, date: String) {
        adminAddUnavailableDateLocal(businessId, date)
    }

    private fun adminAddUnavailableDateLocal(businessId: String, date: String) {
        _businesses.update { list ->
            list.map { b ->
                if (b.id == businessId && !b.unavailableDates.contains(date)) {
                    b.copy(unavailableDates = b.unavailableDates + date)
                } else b
            }
        }
    }

    fun adminRemoveUnavailableDate(businessId: String, date: String) {
        _businesses.update { list ->
            list.map { b ->
                if (b.id == businessId) {
                    b.copy(unavailableDates = b.unavailableDates.filter { it != date })
                } else b
            }
        }
    }

    fun adminUpdateBusinessProfile(businessId: String, name: String, phone: String, address: String, operatingHours: String, description: String) {
        _businesses.update { list ->
            list.map { b ->
                if (b.id == businessId) {
                    b.copy(
                        name = name,
                        phone = phone,
                        address = address,
                        operatingHours = operatingHours,
                        description = description
                    )
                } else b
            }
        }
    }

    fun markNotificationRead(id: String) {
        _notifications.update { list ->
            list.map { if (it.id == id) it.copy(isRead = true) else it }
        }
    }

    private fun isValidEmail(email: String): Boolean {
        return email.contains("@") && email.contains(".") && email.trim().length >= 5
    }

    private fun isValidMalawiPhoneOrAccount(account: String): Boolean {
        val clean = account.replace(" ", "").replace("-", "")
        return clean.length >= 9 && clean.all { it.isDigit() || it == '+' }
    }
}

private fun String?.isNull_or_blank(): Boolean = this == null || this.trim().isEmpty()
