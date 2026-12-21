package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

const val ADMIN_EMAIL = "malithishan403@gmail.com"

val SRI_LANKA_DISTRICTS = listOf(
    "Colombo", "Gampaha", "Kalutara", "Kandy", "Matale", "Nuwara Eliya",
    "Galle", "Matara", "Hambantota", "Jaffna", "Kilinochchi", "Mannar",
    "Vavuniya", "Mullaitivu", "Batticaloa", "Ampara", "Trincomalee",
    "Kurunegala", "Puttalam", "Anuradhapura", "Polonnaruwa",
    "Badulla", "Monaragala", "Ratnapura", "Kegalle"
)

fun formatLkr(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return "Rs. ${formatter.format(amount)}"
}

fun isValidSriLankanPhone(phone: String): Boolean {
    val cleaned = phone.replace(Regex("[\\s-]"), "")
    return cleaned.matches(Regex("^(?:\\+94|94|0)?7\\d{8}$")) ||
        cleaned.matches(Regex("^(?:\\+94|94|0)?[1-9]\\d{8}$"))
}

enum class UserRole { CUSTOMER, SELLER, ADMIN }
enum class AccountStatus { ACTIVE, SUSPENDED }
enum class SellerApprovalStatus { PENDING, APPROVED, REJECTED, SUSPENDED }
enum class ProductStatus { ACTIVE, PENDING, REJECTED, INACTIVE }
enum class PaymentMethod(val label: String) {
    DEMO_CARD("Demo Card Payment"),
    DEMO_WALLET("Demo Wallet Payment"),
    COD("Cash on Delivery")
}
enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    PAID_DEMO("Paid (DEMO)"),
    FAILED_DEMO("Failed (DEMO)"),
    COD_PENDING("Pay on Delivery"),
    REFUNDED_DEMO("Refunded (DEMO)")
}
enum class OrderStatus(val label: String, val step: Int) {
    PENDING("Pending", 0),
    CONFIRMED("Confirmed", 1),
    PROCESSING("Processing", 2),
    SHIPPED("Shipped", 3),
    OUT_FOR_DELIVERY("Out for Delivery", 4),
    DELIVERED("Delivered", 5),
    CANCELLED("Cancelled", -1),
    REFUNDED("Refunded (DEMO)", -2);

    fun nextPermittedForSeller(): List<OrderStatus> = when (this) {
        PENDING -> listOf(CONFIRMED, PROCESSING, CANCELLED)
        CONFIRMED -> listOf(PROCESSING, SHIPPED, CANCELLED)
        PROCESSING -> listOf(SHIPPED)
        SHIPPED -> listOf(OUT_FOR_DELIVERY)
        OUT_FOR_DELIVERY -> listOf(DELIVERED)
        DELIVERED, CANCELLED, REFUNDED -> emptyList()
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val docId: String = "",
    val uid: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val role: String = UserRole.CUSTOMER.name,
    val photoUrl: String = "",
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val district: String = "Colombo",
    val language: String = "en",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun roleEnum(): UserRole = enumValues<UserRole>().firstOrNull { it.name == role } ?: UserRole.CUSTOMER
    fun activeAccount(): Boolean = accountStatus != AccountStatus.SUSPENDED.name
}

@Keep
@IgnoreExtraProperties
data class SellerProfile(
    @DocumentId val sellerId: String = "",
    val ownerId: String = "",
    val shopName: String = "",
    val description: String = "",
    val email: String = "",
    val phone: String = "",
    val address: String = "",
    val district: String = "Colombo",
    val brNumber: String = "",
    val approvalStatus: String = SellerApprovalStatus.PENDING.name,
    val rating: Double = 4.8,
    val totalSales: Double = 0.0,
    val logoUrl: String = "",
    val demoSeed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun statusEnum(): SellerApprovalStatus =
        enumValues<SellerApprovalStatus>().firstOrNull { it.name == approvalStatus } ?: SellerApprovalStatus.PENDING
}

@Keep
@IgnoreExtraProperties
data class CategoryItem(
    @DocumentId val categoryId: String = "",
    val name: String = "",
    val description: String = "",
    val iconName: String = "category",
    val subcategories: List<String> = emptyList(),
    val imageUrl: String = "",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProductItem(
    @DocumentId val productId: String = "",
    val sellerId: String = "",
    val sellerOwnerId: String = "",
    val sellerName: String = "",
    val title: String = "",
    val description: String = "",
    val categoryId: String = "",
    val subcategory: String = "",
    val brand: String = "",
    val sku: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val stock: Long = 0L,
    val images: List<String> = emptyList(),
    val colors: List<String> = emptyList(),
    val sizes: List<String> = emptyList(),
    val specifications: String = "",
    val rating: Double = 0.0,
    val reviewCount: Long = 0L,
    val soldCount: Long = 0L,
    val flashDeal: Boolean = false,
    val featured: Boolean = false,
    val status: String = ProductStatus.ACTIVE.name,
    val demoSeed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val discountPercent: Int
        get() = if (originalPrice > price && originalPrice > 0) {
            (((originalPrice - price) / originalPrice) * 100.0).toInt()
        } else 0
    val primaryImage: String get() = images.firstOrNull().orEmpty()
    val lowStock: Boolean get() = stock in 1L..5L
}

@Keep
@IgnoreExtraProperties
data class CartEntry(
    @DocumentId val docId: String = "",
    val productId: String = "",
    val title: String = "",
    val brand: String = "",
    val sellerId: String = "",
    val sellerOwnerId: String = "",
    val sellerName: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val imageUrl: String = "",
    val quantity: Long = 1L,
    val maxStock: Long = 1L,
    val selectedColor: String = "",
    val selectedSize: String = "",
    val selected: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WishlistEntry(
    @DocumentId val docId: String = "",
    val productId: String = "",
    val title: String = "",
    val brand: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val imageUrl: String = "",
    val inStock: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DeliveryAddress(
    @DocumentId val addressId: String = "",
    val fullName: String = "",
    val phone: String = "",
    val houseNumber: String = "",
    val street: String = "",
    val city: String = "",
    val district: String = "Colombo",
    val postalCode: String = "",
    val instructions: String = "",
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun formatted(): String = "$houseNumber, $street, $city, $district $postalCode"
    fun toMap(): Map<String, Any> = mapOf(
        "fullName" to fullName,
        "phone" to phone,
        "houseNumber" to houseNumber,
        "street" to street,
        "city" to city,
        "district" to district,
        "postalCode" to postalCode,
        "instructions" to instructions
    )
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val notificationId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "ORDER",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val orderId: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val sellerIds: List<String> = emptyList(),
    val sellerOwnerIds: List<String> = emptyList(),
    val items: List<Map<String, Any>> = emptyList(),
    val deliveryAddress: Map<String, Any> = emptyMap(),
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val discount: Double = 0.0,
    val total: Double = 0.0,
    val couponCode: String = "",
    val paymentMethod: String = PaymentMethod.DEMO_CARD.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val orderStatus: String = OrderStatus.PENDING.name,
    val trackingNotes: String = "",
    val demoRecord: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun orderStatusEnum(): OrderStatus =
        enumValues<OrderStatus>().firstOrNull { it.name == orderStatus } ?: OrderStatus.PENDING
    fun paymentMethodEnum(): PaymentMethod =
        enumValues<PaymentMethod>().firstOrNull { it.name == paymentMethod } ?: PaymentMethod.DEMO_CARD
    fun paymentStatusEnum(): PaymentStatus =
        enumValues<PaymentStatus>().firstOrNull { it.name == paymentStatus } ?: PaymentStatus.PENDING
}

@Keep
@IgnoreExtraProperties
data class TransactionRecord(
    @DocumentId val transactionId: String = "",
    val orderId: String = "",
    val customerId: String = "",
    val paymentMethod: String = PaymentMethod.DEMO_CARD.name,
    val amount: Double = 0.0,
    val currency: String = "LKR",
    val status: String = "SUCCESS_DEMO",
    val reference: String = "",
    val demoTransaction: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReviewRecord(
    @DocumentId val reviewId: String = "",
    val productId: String = "",
    val userId: String = "",
    val userName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val verifiedPurchase: Boolean = false,
    val demoSeed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CouponRecord(
    @DocumentId val couponId: String = "",
    val code: String = "",
    val description: String = "",
    val discountPercent: Long = 10L,
    val minOrderValue: Double = 0.0,
    val expiryMillis: Long = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun expired(): Boolean = expiryMillis < System.currentTimeMillis()
}

@Keep
@IgnoreExtraProperties
data class MarketplaceSettings(
    @DocumentId val settingId: String = "marketplace",
    val colomboDeliveryFee: Double = 350.0,
    val islandwideDeliveryFee: Double = 550.0,
    val freeDeliveryThreshold: Double = 25000.0,
    val currency: String = "LKR",
    val seeded: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun calculateDeliveryFee(district: String, subtotal: Double): Double {
        if (subtotal <= 0.0) return 0.0
        if (subtotal >= freeDeliveryThreshold) return 0.0
        return if (district.equals("Colombo", ignoreCase = true) || district.equals("Gampaha", ignoreCase = true)) {
            colomboDeliveryFee
        } else {
            islandwideDeliveryFee
        }
    }
}

enum class SearchSortOption(val label: String) {
    POPULAR("Popular"),
    PRICE_LOW("Price: Low to High"),
    PRICE_HIGH("Price: High to Low"),
    NEWEST("Newest"),
    RATING("Top Rated")
}
