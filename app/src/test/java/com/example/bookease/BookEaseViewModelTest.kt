package com.example.bookease

import com.example.bookease.data.BookEaseRepository
import com.example.bookease.model.*
import com.example.bookease.viewmodel.BookEaseViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class BookEaseViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: BookEaseRepository
    private lateinit var viewModel: BookEaseViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = BookEaseRepository()
        // Inject test business
        repository.addBusiness(
            Business(
                id = "biz_salon_1",
                name = "Glow Hair & Beauty Salon",
                category = BusinessCategory.SALON,
                rating = 4.8,
                reviewCount = 124,
                address = "Victoria Avenue, Blantyre CBD",
                phone = "+265 999 123 456",
                email = "contact@glowhair.mw",
                description = "Premier hair styling salon.",
                services = listOf(
                    Service("s1", "biz_salon_1", "Knotless Braids", "Braids", 25000.0, 180),
                    Service("s2", "biz_salon_1", "Silk Press", "Styling", 18000.0, 90)
                )
            )
        )
        viewModel = BookEaseViewModel(repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // BE_AUTH_001 – Successful Customer Login
    @Test
    fun testBE_AUTH_001_SuccessfulCustomerLogin() = runTest {
        val success = viewModel.loginUser("customer@bookease.com", UserRole.CUSTOMER)
        assertTrue(success)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals(UserRole.CUSTOMER, state.userRole)
        assertEquals(AuthScreen.MAIN_APP, state.authScreen)
    }

    // BE_AUTH_002 – Successful Logout
    @Test
    fun testBE_AUTH_002_SuccessfulLogout() = runTest {
        viewModel.loginUser("customer@bookease.com", UserRole.CUSTOMER)
        viewModel.logout()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertNull(state.currentUser)
        assertEquals(AuthScreen.LOGIN, state.authScreen)
    }

    // BE_AUTH_003 – Login with Empty Username
    @Test
    fun testBE_AUTH_003_LoginWithEmptyUsername() = runTest {
        val success = viewModel.loginUser("", UserRole.CUSTOMER)
        assertFalse(success)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Email is required", state.errorMessage)
    }

    // BE_AUTH_004 – Login with Unregistered Username
    @Test
    fun testBE_AUTH_004_LoginWithUnregisteredUsername() = runTest {
        viewModel.loginUserWithFirebase("unregistered_user_999@test.com", "password123")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertNotNull(state.errorMessage)
    }

    // BE_BOOK_001 – Create a Booking with Valid Details
    @Test
    fun testBE_BOOK_001_CreateBookingValidDetails() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("08:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking(
            customerName = "Customer Name",
            customerPhone = "+265999123456",
            customerEmail = "cust@example.com",
            notes = "Note"
        )

        assertNotNull(booking)
        assertEquals("Customer Name", booking?.customerName)
    }

    // BE_BOOK_002 – Create a Booking Without Notes
    @Test
    fun testBE_BOOK_002_CreateBookingWithoutNotes() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("09:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking(
            customerName = "Customer Name",
            customerPhone = "+265999123456",
            customerEmail = "cust@example.com",
            notes = ""
        )

        assertNotNull(booking)
        assertEquals("", booking?.notes)
    }

    // BE_BOOK_003 – Booking with a Missing Name
    @Test
    fun testBE_BOOK_003_BookingWithMissingName() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("10:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking(
            customerName = "",
            customerPhone = "+265999123456",
            customerEmail = "test@example.com",
            notes = ""
        )

        assertNull(booking)
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.uiState.first()
        assertEquals("Customer name is required", state.errorMessage)
    }

    // BE_BOOK_004 – Booking with an Invalid Email
    @Test
    fun testBE_BOOK_004_BookingWithInvalidEmail() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("10:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking(
            customerName = "Valid Name",
            customerPhone = "+265999123456",
            customerEmail = "invalid-email-no-at-symbol",
            notes = ""
        )

        assertNull(booking)
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.uiState.first()
        assertEquals("Invalid email address", state.errorMessage)
    }

    // BE_BOOK_005 – Booking an Already Booked Slot
    @Test
    fun testBE_BOOK_005_BookingAlreadyBookedSlot() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("10:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val b1 = viewModel.createBooking("Cust 1", "+265999111222", "c1@test.com", "")
        assertNotNull(b1)

        val b2 = viewModel.createBooking("Cust 2", "+265999333444", "c2@test.com", "")
        assertNull(b2)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Slot is no longer available", state.errorMessage)
    }

    // BE_PAY_001 – Pay for a Booking with Airtel Money
    @Test
    fun testBE_PAY_001_PayWithAirtelMoney() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("08:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking("Pay User", "+265999111222", "pay@test.com", "")
        assertNotNull(booking)

        val paid = viewModel.processPayChanguPayment(booking!!.id, PaymentMethod.AIRTEL_MONEY, "+265999111222")
        assertTrue(paid)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertTrue(state.isPaymentSuccess)
    }

    // BE_PAY_002 – Payment with an Empty Account Number
    @Test
    fun testBE_PAY_002_PaymentWithEmptyAccountNumber() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("08:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking("Pay User", "+265999111222", "pay@test.com", "")
        assertNotNull(booking)

        val paid = viewModel.processPayChanguPayment(booking!!.id, PaymentMethod.AIRTEL_MONEY, "")
        assertFalse(paid)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Account number is required", state.errorMessage)
    }

    // BE_PAY_003 – Payment with an Invalid Account Number
    @Test
    fun testBE_PAY_003_PaymentWithInvalidAccountNumber() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("08:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking("Pay User", "+265999111222", "pay@test.com", "")
        assertNotNull(booking)

        val paid = viewModel.processPayChanguPayment(booking!!.id, PaymentMethod.AIRTEL_MONEY, "123")
        assertFalse(paid)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Invalid account number", state.errorMessage)
    }

    // BE_PAY_004 – Pay for an Already Paid Booking
    @Test
    fun testBE_PAY_004_PayAlreadyPaidBooking() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("08:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking("Pay User", "+265999111222", "pay@test.com", "")
        assertNotNull(booking)

        val p1 = viewModel.processPayChanguPayment(booking!!.id, PaymentMethod.AIRTEL_MONEY, "+265999111222")
        assertTrue(p1)

        val p2 = viewModel.processPayChanguPayment(booking.id, PaymentMethod.AIRTEL_MONEY, "+265999111222")
        assertFalse(p2)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Booking is already paid", state.errorMessage)
    }

    // BE_CANCEL_001 – Cancel a Pending Booking
    @Test
    fun testBE_CANCEL_001_CancelPendingBooking() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("08:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking("Cancel User", "+265999111222", "cancel@test.com", "")
        assertNotNull(booking)

        val c1 = viewModel.cancelBooking(booking!!.id)
        assertTrue(c1)
    }

    // BE_CANCEL_002 – Cancel an Already Cancelled Booking
    @Test
    fun testBE_CANCEL_002_CancelAlreadyCancelledBooking() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("08:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking("Cancel User", "+265999111222", "cancel@test.com", "")
        assertNotNull(booking)

        val c1 = viewModel.cancelBooking(booking!!.id)
        assertTrue(c1)

        val c2 = viewModel.cancelBooking(booking.id)
        assertFalse(c2)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Booking is already cancelled", state.errorMessage)
    }

    // BE_RESCH_001 – Reschedule a Booking
    @Test
    fun testBE_RESCH_001_RescheduleBooking() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("08:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking("User", "+265999111222", "u@test.com", "")
        assertNotNull(booking)

        val res = viewModel.rescheduleBooking(booking!!.id, "2025-03-05", "02:00 PM")
        assertTrue(res)
    }

    // BE_RESCH_002 – Reschedule to an Already Booked Slot
    @Test
    fun testBE_RESCH_002_RescheduleToAlreadyBookedSlot() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())

        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("08:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val b1 = viewModel.createBooking("User 1", "+265999111222", "u1@test.com", "")
        assertNotNull(b1)

        viewModel.selectTimeSlot("09:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val b2 = viewModel.createBooking("User 2", "+265999333444", "u2@test.com", "")
        assertNotNull(b2)

        val res = viewModel.rescheduleBooking(b2!!.id, "2025-03-01", "08:00 AM")
        assertFalse(res)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Selected slot is already booked", state.errorMessage)
    }

    // BE_RESCH_003 – Reschedule a Cancelled Booking
    @Test
    fun testBE_RESCH_003_RescheduleCancelledBooking() = runTest {
        val biz = repository.businesses.value.first()
        viewModel.selectBusiness(biz)
        viewModel.selectService(biz.services.first())
        viewModel.selectDate("2025-03-01")
        viewModel.selectTimeSlot("10:00 AM")
        testDispatcher.scheduler.advanceUntilIdle()

        val booking = viewModel.createBooking("Resch User", "+265999111222", "resch@test.com", "")
        assertNotNull(booking)

        viewModel.cancelBooking(booking!!.id)

        val res = viewModel.rescheduleBooking(booking.id, "2025-03-05", "02:00 PM")
        assertFalse(res)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Cannot reschedule a cancelled booking", state.errorMessage)
    }

    // BE_SVC_001 – Admin Adds a Service
    @Test
    fun testBE_SVC_001_AdminAddsService() = runTest {
        viewModel.loginUser("admin@glow.mw", UserRole.BUSINESS_ADMIN)
        testDispatcher.scheduler.advanceUntilIdle()

        val success = viewModel.adminAddService("Valid Lash Treatment", "Custom extension", 20000.0, 60, "Lashes")
        assertTrue(success)
        testDispatcher.scheduler.advanceUntilIdle()

        val adminBiz = viewModel.uiState.first().adminBusiness
        assertTrue(adminBiz?.services?.any { it.name == "Valid Lash Treatment" } == true)
    }

    // BE_SVC_002 – Admin Updates a Service Price
    @Test
    fun testBE_SVC_002_AdminUpdatesServicePrice() = runTest {
        viewModel.loginUser("admin@glow.mw", UserRole.BUSINESS_ADMIN)
        testDispatcher.scheduler.advanceUntilIdle()

        val adminBiz = viewModel.uiState.first().adminBusiness
        assertNotNull(adminBiz)
        val srv = adminBiz!!.services.first()

        val updated = srv.copy(price = 35000.0)
        val success = viewModel.adminUpdateService(updated)
        assertTrue(success)
        testDispatcher.scheduler.advanceUntilIdle()

        val newPrice = viewModel.uiState.first().adminBusiness?.services?.find { it.id == srv.id }?.price
        assertEquals(35000.0, newPrice)
    }

    // BE_SVC_003 – Admin Deletes a Service
    @Test
    fun testBE_SVC_003_AdminDeletesService() = runTest {
        viewModel.loginUser("admin@glow.mw", UserRole.BUSINESS_ADMIN)
        testDispatcher.scheduler.advanceUntilIdle()

        val adminBiz = viewModel.uiState.first().adminBusiness
        assertNotNull(adminBiz)
        val srv = adminBiz!!.services.first()

        viewModel.adminDeleteService(srv.id)
        testDispatcher.scheduler.advanceUntilIdle()

        val exists = viewModel.uiState.first().adminBusiness?.services?.any { it.id == srv.id }
        assertFalse(exists == true)
    }

    // BE_SVC_004 – Add a Service with an Empty Name
    @Test
    fun testBE_SVC_004_AddServiceEmptyName() = runTest {
        viewModel.loginUser("admin@glow.mw", UserRole.BUSINESS_ADMIN)
        testDispatcher.scheduler.advanceUntilIdle()

        val success = viewModel.adminAddService("", "Desc", 10000.0, 30, "General")
        assertFalse(success)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Service name cannot be empty", state.errorMessage)
    }

    // BE_SVC_005 – Add a Service with a Negative Price
    @Test
    fun testBE_SVC_005_AddServiceNegativePrice() = runTest {
        viewModel.loginUser("admin@glow.mw", UserRole.BUSINESS_ADMIN)
        testDispatcher.scheduler.advanceUntilIdle()

        val success = viewModel.adminAddService("Negative Service", "Desc", -5000.0, 30, "General")
        assertFalse(success)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals("Price cannot be negative", state.errorMessage)
    }

    // BE_SVC_006 – Customer Cannot Access Admin Functions
    @Test
    fun testBE_SVC_006_CustomerCannotAccessAdminFunctions() = runTest {
        viewModel.loginUser("customer@test.com", UserRole.CUSTOMER)
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.first()
        assertEquals(UserRole.CUSTOMER, state.userRole)
        assertNotEquals(UserRole.BUSINESS_ADMIN, state.userRole)
        assertNotEquals(UserRole.ADMIN, state.userRole)
    }
}
