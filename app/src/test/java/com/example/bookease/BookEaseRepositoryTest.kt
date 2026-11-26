package com.example.bookease

import com.example.bookease.data.BookEaseRepository
import com.example.bookease.model.*
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test

class BookEaseRepositoryTest {

    private lateinit var repository: BookEaseRepository

    private val testBiz1 = Business(
        id = "biz_salon_1",
        name = "Glow Hair & Beauty Salon",
        category = BusinessCategory.SALON,
        rating = 4.8,
        reviewCount = 124,
        address = "Victoria Avenue, Blantyre CBD",
        phone = "+265 999 123 456",
        email = "contact@glowhair.mw",
        description = "Premier hair styling, braiding, and treatment salon offering top-tier customer care.",
        operatingHours = "08:00 AM - 06:00 PM",
        services = listOf(
            Service("s1", "biz_salon_1", "Knotless Braids", "Neat, lightweight knotless braids with premium extensions", 25000.0, 180, "Braids"),
            Service("s2", "biz_salon_1", "Silk Press & Trim", "Deep conditioning treatment, blow-out, and silk press finish", 18000.0, 90, "Styling"),
            Service("s3", "biz_salon_1", "Wig Install & Styling", "Custom lace frontal / closure customization and secure installation", 20000.0, 120, "Wigs"),
            Service("s4", "biz_salon_1", "Wash & Blowout", "Relaxing scalp wash, deep moisture treatment and professional blowout", 10000.0, 45, "Wash")
        )
    )

    private val testBiz2 = Business(
        id = "biz_nail_1",
        name = "Polished & Pretty Nail Studio",
        category = BusinessCategory.NAILS,
        rating = 4.9,
        reviewCount = 98,
        address = "Area 10, Lilongwe",
        phone = "+265 888 234 567",
        email = "info@polishedpretty.mw",
        description = "Specialist nail studio offering luxury manicures.",
        operatingHours = "08:30 AM - 05:30 PM",
        services = listOf(
            Service("s5", "biz_nail_1", "Acrylic Full Set with Gel", "Full set of acrylic extensions", 22000.0, 90, "Acrylics")
        )
    )

    @Before
    fun setUp() {
        repository = BookEaseRepository()
        // Inject test business data dynamically
        repository.addBusiness(testBiz1)
        repository.addBusiness(testBiz2)
    }

    // BE_AUTH_001 – Successful Customer Login
    @Test
    fun testBE_AUTH_001_SuccessfulCustomerLogin() {
        val success = repository.loginUser("customer@bookease.com", UserRole.CUSTOMER)
        assertTrue(success)
        assertEquals(UserRole.CUSTOMER, repository.userRole.value)
        assertEquals(AuthScreen.MAIN_APP, repository.authScreen.value)
    }

    // BE_AUTH_002 – Successful Logout
    @Test
    fun testBE_AUTH_002_SuccessfulLogout() {
        repository.loginUser("customer@bookease.com", UserRole.CUSTOMER)
        repository.logout()
        assertNull(repository.currentUser.value)
        assertEquals(AuthScreen.LOGIN, repository.authScreen.value)
    }

    // BE_DATA_001 – Businesses Loaded on Launch
    @Test
    fun testBE_DATA_001_BusinessesLoadedOnLaunch() {
        val businesses = repository.businesses.value
        assertFalse(businesses.isEmpty())
        assertTrue(businesses.any { it.id == "biz_salon_1" })
    }

    // BE_DATA_002 – View Business Services
    @Test
    fun testBE_DATA_002_ViewBusinessServices() {
        val glowSalon = repository.businesses.value.find { it.id == "biz_salon_1" }
        assertNotNull(glowSalon)
        assertEquals(4, glowSalon?.services?.size)
    }

    // BE_DATA_003 – Services Belong to the Selected Business
    @Test
    fun testBE_DATA_003_ServicesBelongToSelectedBusiness() {
        val glowSalon = repository.businesses.value.find { it.id == "biz_salon_1" }
        val nailStudio = repository.businesses.value.find { it.id == "biz_nail_1" }

        assertTrue(glowSalon!!.services.all { it.businessId == "biz_salon_1" })
        assertTrue(nailStudio!!.services.all { it.businessId == "biz_nail_1" })

        val glowServiceIds = glowSalon.services.map { it.id }
        val nailServiceIds = nailStudio.services.map { it.id }
        assertTrue(glowServiceIds.none { nailServiceIds.contains(it) })
    }

    // BE_SLOT_001 – Booked Slot Excluded from Available Slots
    @Test
    fun testBE_SLOT_001_BookedSlotExcludedFromAvailableSlots() {
        repository.createBooking(
            businessId = "biz_salon_1",
            serviceId = "s1",
            customerName = "Existing Customer",
            customerPhone = "+265999111222",
            customerEmail = "cust@example.com",
            date = "2025-03-01",
            timeSlot = "10:00 AM",
            notes = ""
        )

        val slots = repository.getAvailableTimeSlots("biz_salon_1", "2025-03-01")
        assertFalse(slots.contains("10:00 AM"))
        assertTrue(slots.contains("08:00 AM"))
    }

    // BE_SLOT_002 – Admin Marks a Date as Unavailable
    @Test
    fun testBE_SLOT_002_AdminMarksDateAsUnavailable() {
        repository.adminAddUnavailableDate("biz_salon_1", "2025-12-25")
        val biz = repository.businesses.value.find { it.id == "biz_salon_1" }
        assertTrue(biz?.unavailableDates?.contains("2025-12-25") == true)
    }

    // BE_SLOT_003 – No Slots on an Unavailable Date
    @Test
    fun testBE_SLOT_003_NoSlotsOnUnavailableDate() {
        repository.adminAddUnavailableDate("biz_salon_1", "2025-12-25")
        val slots = repository.getAvailableTimeSlots("biz_salon_1", "2025-12-25")
        assertTrue(slots.isEmpty())
    }

    // BE_BOOK_001 – Create a Booking with Valid Details
    @Test
    fun testBE_BOOK_001_CreateBookingValidDetails() {
        val booking = repository.createBooking(
            businessId = "biz_salon_1",
            serviceId = "s1",
            customerName = "Customer Name",
            customerPhone = "+265999123456",
            customerEmail = "cust@example.com",
            date = "2025-03-01",
            timeSlot = "02:00 PM",
            notes = "Size 30 length extensions"
        )

        assertNotNull(booking)
        assertEquals("Customer Name", booking?.customerName)
        assertEquals(BookingStatus.PENDING, booking?.status)
        assertEquals(PaymentStatus.UNPAID, booking?.paymentStatus)
    }

    // BE_BOOK_002 – Create a Booking Without Notes
    @Test
    fun testBE_BOOK_002_CreateBookingWithoutNotes() {
        val booking = repository.createBooking(
            businessId = "biz_salon_1",
            serviceId = "s2",
            customerName = "John Doe",
            customerPhone = "+265888123456",
            customerEmail = "john@example.com",
            date = "2025-03-02",
            timeSlot = "11:00 AM",
            notes = ""
        )

        assertNotNull(booking)
        assertEquals("", booking?.notes)
    }

    // BE_PAY_001 – Pay for a Booking with Airtel Money
    @Test
    fun testBE_PAY_001_PayWithAirtelMoney() {
        val booking = repository.createBooking(
            businessId = "biz_salon_1",
            serviceId = "s1",
            customerName = "Alice",
            customerPhone = "+265999111222",
            customerEmail = "alice@example.com",
            date = "2025-03-03",
            timeSlot = "01:00 PM",
            notes = ""
        )

        val payment = repository.processPayChanguPayment(
            bookingId = booking!!.id,
            paymentMethod = PaymentMethod.AIRTEL_MONEY,
            accountNumber = "+265999111222"
        )

        assertNotNull(payment)
        assertEquals(PaymentStatus.PAID, payment?.status)
        assertTrue(payment?.reference?.startsWith("PAY-CHG-") == true)

        val updated = repository.bookings.value.find { it.id == booking.id }
        assertEquals(BookingStatus.CONFIRMED, updated?.status)
        assertEquals(PaymentStatus.PAID, updated?.paymentStatus)
    }

    // BE_CANCEL_001 – Cancel a Pending Booking
    @Test
    fun testBE_CANCEL_001_CancelPendingBooking() {
        val booking = repository.createBooking(
            businessId = "biz_salon_1",
            serviceId = "s1",
            customerName = "Bob",
            customerPhone = "+265999222333",
            customerEmail = "bob@example.com",
            date = "2025-03-04",
            timeSlot = "03:00 PM",
            notes = ""
        )

        val cancelled = repository.cancelBooking(booking!!.id)
        assertTrue(cancelled)

        val updated = repository.bookings.value.find { it.id == booking.id }
        assertEquals(BookingStatus.CANCELLED, updated?.status)
    }

    // BE_RESCH_001 – Reschedule a Booking
    @Test
    fun testBE_RESCH_001_RescheduleBooking() {
        val booking = repository.createBooking(
            businessId = "biz_salon_1",
            serviceId = "s1",
            customerName = "Charlie",
            customerPhone = "+265999333444",
            customerEmail = "charlie@example.com",
            date = "2025-03-05",
            timeSlot = "04:00 PM",
            notes = ""
        )

        val rescheduled = repository.rescheduleBooking(booking!!.id, "2025-03-06", "02:00 PM")
        assertTrue(rescheduled)

        val updated = repository.bookings.value.find { it.id == booking.id }
        assertEquals("2025-03-06", updated?.date)
        assertEquals("02:00 PM", updated?.timeSlot)
    }

    // BE_SVC_001 – Admin Adds a Service
    @Test
    fun testBE_SVC_001_AdminAddsService() {
        val bizId = "biz_salon_1"
        val newSrv = Service(
            id = "s_test_1",
            businessId = bizId,
            name = "Deep Conditioning Treatment",
            description = "Scalp therapy & moisture treatment",
            price = 15000.0,
            durationMinutes = 45,
            category = "Treatment"
        )

        repository.adminAddService(bizId, newSrv)
        val biz = repository.businesses.value.find { it.id == bizId }
        assertTrue(biz?.services?.any { it.name == "Deep Conditioning Treatment" } == true)
    }

    // BE_SVC_002 – Admin Updates a Service Price
    @Test
    fun testBE_SVC_002_AdminUpdatesServicePrice() {
        val bizId = "biz_salon_1"
        val existingSrv = repository.businesses.value.find { it.id == bizId }!!.services.first { it.id == "s1" }
        val updatedSrv = existingSrv.copy(price = 28000.0)

        repository.adminUpdateService(bizId, updatedSrv)
        val biz = repository.businesses.value.find { it.id == bizId }
        assertEquals(28000.0, biz?.services?.find { it.id == "s1" }?.price)
    }

    // BE_SVC_003 – Admin Deletes a Service
    @Test
    fun testBE_SVC_003_AdminDeletesService() {
        val bizId = "biz_salon_1"
        repository.adminDeleteService(bizId, "s4")

        val biz = repository.businesses.value.find { it.id == bizId }
        assertFalse(biz?.services?.any { it.id == "s4" } == true)
    }
}
