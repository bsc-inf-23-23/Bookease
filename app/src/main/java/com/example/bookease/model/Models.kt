package com.example.bookease.model

enum class UserRole(val displayName: String) {
    CUSTOMER("Customer"),
    BUSINESS_ADMIN("Business Admin"),
    ADMIN("Business Admin");

    companion object {
        fun fromString(roleStr: String?): UserRole {
            return when (roleStr?.uppercase()) {
                "BUSINESS_ADMIN", "ADMIN" -> BUSINESS_ADMIN
                else -> CUSTOMER
            }
        }
    }
}

enum class AuthScreen {
    SPLASH,
    LOGIN,
    SIGN_UP,
    MAIN_APP
}

data class UserProfile(
    val id: String = "",
    val name: String = "",
    val email: String = "",
    val phone: String = "",
    val role: UserRole = UserRole.CUSTOMER,
    val businessId: String? = null,
    val businessName: String? = null,
)

enum class BusinessCategory(val displayName: String) {
    ALL("All"),
    SALON("Hair Salons"),
    NAILS("Nail Tech"),
    BARBER("Barbershops"),
    BEAUTY("Beauty & Spa");

    companion object {
        fun fromString(valStr: String?): BusinessCategory {
            if (valStr == null) return ALL
            return entries.firstOrNull {
                it.name.equals(valStr, ignoreCase = true) || it.displayName.equals(valStr, ignoreCase = true)
            } ?: ALL
        }
    }
}

data class Business(
    val id: String = "",
    val name: String = "",
    val category: BusinessCategory = BusinessCategory.ALL,
    val rating: Double = 5.0,
    val reviewCount: Int = 0,
    val address: String = "",
    val phone: String = "",
    val email: String = "",
    val description: String = "",
    val operatingHours: String = "08:00 AM - 06:00 PM",
    val services: List<Service> = emptyList(),
    val unavailableDates: List<String> = emptyList()
)

data class Service(
    val id: String = "",
    val businessId: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val durationMinutes: Int = 30,
    val category: String = "General"
)

enum class BookingStatus(val displayName: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    companion object {
        fun fromString(str: String?): BookingStatus {
            return entries.firstOrNull { it.name.equals(str, ignoreCase = true) || it.displayName.equals(str, ignoreCase = true) } ?: PENDING
        }
    }
}

enum class PaymentStatus(val displayName: String) {
    UNPAID("Unpaid"),
    PENDING_VERIFICATION("Processing"),
    PAID("Paid"),
    REFUNDED("Refunded");

    companion object {
        fun fromString(str: String?): PaymentStatus {
            return entries.firstOrNull { it.name.equals(str, ignoreCase = true) || it.displayName.equals(str, ignoreCase = true) } ?: UNPAID
        }
    }
}

enum class PaymentMethod(val displayName: String) {
    AIRTEL_MONEY("Airtel Money"),
    TNM_MPAMBA("TNM Mpamba"),
    PAYCHANGU_CARD("PayChangu Card / Bank");

    companion object {
        fun fromString(str: String?): PaymentMethod {
            return entries.firstOrNull { it.name.equals(str, ignoreCase = true) || it.displayName.equals(str, ignoreCase = true) } ?: AIRTEL_MONEY
        }
    }
}

data class Booking(
    val id: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val serviceId: String = "",
    val serviceName: String = "",
    val servicePrice: Double = 0.0,
    val customerUserId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val customerEmail: String = "",
    val date: String = "",
    val timeSlot: String = "",
    val status: BookingStatus = BookingStatus.PENDING,
    val paymentStatus: PaymentStatus = PaymentStatus.UNPAID,
    val paymentRef: String? = null,
    val notes: String = "",
    val createdAt: String = ""
)

data class Payment(
    val id: String = "",
    val bookingId: String = "",
    val businessName: String = "",
    val serviceName: String = "",
    val amount: Double = 0.0,
    val bookingFee: Double = 500.0,
    val paymentMethod: PaymentMethod = PaymentMethod.AIRTEL_MONEY,
    val accountNumber: String = "",
    val reference: String = "",
    val status: PaymentStatus = PaymentStatus.PAID,
    val timestamp: String = ""
)

data class NotificationItem(
    val id: String = "",
    val title: String = "",
    val message: String = "",
    val timestamp: String = "",
    val isRead: Boolean = false,
    val forRole: UserRole = UserRole.CUSTOMER,
    val forUserId: String? = null
)
