package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.ADMIN_EMAIL
import com.example.data.model.AccountStatus
import com.example.data.model.AppNotification
import com.example.data.model.CartEntry
import com.example.data.model.CategoryItem
import com.example.data.model.CouponRecord
import com.example.data.model.DeliveryAddress
import com.example.data.model.MarketplaceSettings
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentStatus
import com.example.data.model.ProductItem
import com.example.data.model.ProductStatus
import com.example.data.model.ReviewRecord
import com.example.data.model.SampleCatalog
import com.example.data.model.SellerApprovalStatus
import com.example.data.model.SellerProfile
import com.example.data.model.TransactionRecord
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WishlistEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class MarketplaceRepository(
    val db: FirebaseFirestore
) {
    private val auth get() = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun isVerifiedAdmin(): Boolean {
        val u = auth.currentUser ?: return false
        return u.email.equals(ADMIN_EMAIL, ignoreCase = true) && u.isEmailVerified
    }

    // ---- Profile ----
    suspend fun ensureUserProfile(
        uid: String,
        displayName: String?,
        email: String?,
        photoUrl: String?
    ): Result<UserProfile> = safeWrite(OperationType.CREATE, "users/$uid") {
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        if (snap.exists()) {
            snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(uid = uid, fullName = displayName.orEmpty(), email = email.orEmpty())
        } else {
            val safeName = (displayName?.takeIf { it.isNotBlank() } ?: email?.substringBefore("@") ?: "Aurex Customer").take(120)
            val safeEmail = (email?.takeIf { it.isNotBlank() } ?: "user@aurex.lk").take(180)
            val role = if (isVerifiedAdmin()) UserRole.ADMIN.name else UserRole.CUSTOMER.name
            val payload = mapOf(
                "uid" to uid,
                "fullName" to safeName,
                "email" to safeEmail,
                "phone" to "",
                "role" to role,
                "photoUrl" to (photoUrl ?: "").take(600),
                "accountStatus" to AccountStatus.ACTIVE.name,
                "district" to "Colombo",
                "language" to "en",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            UserProfile(docId = uid, uid = uid, fullName = safeName, email = safeEmail, role = role, photoUrl = photoUrl.orEmpty())
        }
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid).snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err -> logFlowError(err, OperationType.GET, "users/$uid"); throw err }

    suspend fun updateProfile(
        uid: String,
        fullName: String,
        phone: String,
        district: String,
        language: String
    ): Result<Unit> = safeWrite(OperationType.UPDATE, "users/$uid") {
        require(uid == requireUserId()) { "Session changed" }
        db.collection("users").document(uid).update(
            mapOf(
                "fullName" to fullName.trim().take(120),
                "phone" to phone.trim().take(30),
                "district" to district.take(60),
                "language" to language.take(10),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // ---- Catalog & Settings ----
    fun observeCategories(): Flow<List<CategoryItem>> =
        db.collection("categories").snapshots()
            .map { snap ->
                val list = snap.toObjects(CategoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
                if (list.isEmpty()) SampleCatalog.categories else list
            }
            .catch { err -> logFlowError(err, OperationType.LIST, "categories"); emit(SampleCatalog.categories) }

    fun observeActiveProducts(): Flow<List<ProductItem>> =
        db.collection("products")
            .whereEqualTo("status", ProductStatus.ACTIVE.name)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (list.isEmpty()) SampleCatalog.products else list
            }
            .catch { err -> logFlowError(err, OperationType.LIST, "products"); emit(SampleCatalog.products) }

    fun observeApprovedSellers(): Flow<List<SellerProfile>> =
        db.collection("sellers")
            .whereEqualTo("approvalStatus", SellerApprovalStatus.APPROVED.name)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(SellerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (list.isEmpty()) SampleCatalog.sellers else list
            }
            .catch { err -> logFlowError(err, OperationType.LIST, "sellers"); emit(SampleCatalog.sellers) }

    fun observeActiveCoupons(): Flow<List<CouponRecord>> =
        db.collection("coupons")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                val list = snap.toObjects(CouponRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (list.isEmpty()) SampleCatalog.coupons else list
            }
            .catch { err -> logFlowError(err, OperationType.LIST, "coupons"); emit(SampleCatalog.coupons) }

    fun observeMarketplaceSettings(): Flow<MarketplaceSettings> =
        db.collection("app_settings").document("marketplace").snapshots()
            .map { snap ->
                snap.toObject(MarketplaceSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: MarketplaceSettings()
            }
            .catch { err -> logFlowError(err, OperationType.GET, "app_settings/marketplace"); emit(MarketplaceSettings()) }

    fun observeReviews(productId: String): Flow<List<ReviewRecord>> =
        db.collection("reviews")
            .whereEqualTo("productId", productId)
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(ReviewRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                val samples = SampleCatalog.reviews.filter { it.productId == productId }
                if (remote.isEmpty()) samples else remote
            }
            .catch { err -> logFlowError(err, OperationType.LIST, "reviews"); emit(SampleCatalog.reviews.filter { it.productId == productId }) }

    suspend fun addReview(
        productId: String,
        userName: String,
        rating: Int,
        comment: String
    ): Result<Unit> = safeWrite(OperationType.CREATE, "reviews") {
        val uid = requireUserId()
        require(rating in 1..5) { "Rating must be 1 to 5 stars" }
        require(comment.trim().length in 2..1000) { "Please write a brief review" }
        val docRef = db.collection("reviews").document()
        docRef.set(
            mapOf(
                "productId" to productId,
                "userId" to uid,
                "userName" to userName.ifBlank { "Aurex Customer" }.take(120),
                "rating" to rating.toLong(),
                "comment" to comment.trim().take(1000),
                "verifiedPurchase" to true,
                "demoSeed" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // ---- Cart ----
    fun observeCart(uid: String): Flow<List<CartEntry>> =
        db.collection("users").document(uid).collection("cart").snapshots()
            .map { it.toObjects(CartEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err -> logFlowError(err, OperationType.LIST, "users/$uid/cart"); throw err }

    suspend fun addToCart(
        uid: String,
        product: ProductItem,
        quantity: Long = 1L,
        color: String = "",
        size: String = ""
    ): Result<Unit> = safeWrite(OperationType.WRITE, "users/$uid/cart/${product.productId}") {
        require(uid == requireUserId())
        require(product.stock > 0L) { "This product is currently out of stock." }
        val docRef = db.collection("users").document(uid).collection("cart").document(product.productId)
        val existing = docRef.get().await()
        val currentQty = existing.getLong("quantity") ?: 0L
        val targetQty = (currentQty + quantity).coerceIn(1L, product.stock.coerceAtMost(99L))
        if (existing.exists()) {
            docRef.update(
                mapOf(
                    "quantity" to targetQty,
                    "maxStock" to product.stock.coerceAtLeast(1L),
                    "price" to product.price,
                    "selectedColor" to color.ifBlank { product.colors.firstOrNull().orEmpty() }.take(60),
                    "selectedSize" to size.ifBlank { product.sizes.firstOrNull().orEmpty() }.take(40),
                    "selected" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "productId" to product.productId,
                    "title" to product.title.take(200),
                    "brand" to product.brand.take(80),
                    "sellerId" to product.sellerId,
                    "sellerOwnerId" to product.sellerOwnerId,
                    "sellerName" to product.sellerName.take(120),
                    "price" to product.price,
                    "originalPrice" to product.originalPrice,
                    "imageUrl" to product.primaryImage.take(600),
                    "quantity" to targetQty,
                    "maxStock" to product.stock.coerceAtLeast(1L),
                    "selectedColor" to color.ifBlank { product.colors.firstOrNull().orEmpty() }.take(60),
                    "selectedSize" to size.ifBlank { product.sizes.firstOrNull().orEmpty() }.take(40),
                    "selected" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun updateCartQty(uid: String, productId: String, qty: Long, maxStock: Long): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/$uid/cart/$productId") {
            require(uid == requireUserId())
            val clamped = qty.coerceIn(1L, maxStock.coerceIn(1L, 99L))
            db.collection("users").document(uid).collection("cart").document(productId)
                .update(mapOf("quantity" to clamped, "updatedAt" to FieldValue.serverTimestamp())).await()
        }

    suspend fun toggleCartSelected(uid: String, productId: String, selected: Boolean): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/$uid/cart/$productId") {
            require(uid == requireUserId())
            db.collection("users").document(uid).collection("cart").document(productId)
                .update(mapOf("selected" to selected, "updatedAt" to FieldValue.serverTimestamp())).await()
        }

    suspend fun removeFromCart(uid: String, productId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/$uid/cart/$productId") {
            require(uid == requireUserId())
            db.collection("users").document(uid).collection("cart").document(productId).delete().await()
        }

    // ---- Wishlist ----
    fun observeWishlist(uid: String): Flow<List<WishlistEntry>> =
        db.collection("users").document(uid).collection("wishlist").snapshots()
            .map { it.toObjects(WishlistEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err -> logFlowError(err, OperationType.LIST, "users/$uid/wishlist"); throw err }

    suspend fun toggleWishlist(uid: String, product: ProductItem, isCurrentlySaved: Boolean): Result<Unit> =
        safeWrite(OperationType.WRITE, "users/$uid/wishlist/${product.productId}") {
            require(uid == requireUserId())
            val docRef = db.collection("users").document(uid).collection("wishlist").document(product.productId)
            if (isCurrentlySaved) {
                docRef.delete().await()
            } else {
                docRef.set(
                    mapOf(
                        "productId" to product.productId,
                        "title" to product.title.take(200),
                        "brand" to product.brand.take(80),
                        "price" to product.price,
                        "originalPrice" to product.originalPrice,
                        "imageUrl" to product.primaryImage.take(600),
                        "inStock" to (product.stock > 0L),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    // ---- Addresses ----
    fun observeAddresses(uid: String): Flow<List<DeliveryAddress>> =
        db.collection("users").document(uid).collection("addresses").snapshots()
            .map { it.toObjects(DeliveryAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err -> logFlowError(err, OperationType.LIST, "users/$uid/addresses"); throw err }

    suspend fun saveAddress(uid: String, address: DeliveryAddress): Result<Unit> =
        safeWrite(OperationType.WRITE, "users/$uid/addresses") {
            require(uid == requireUserId())
            val col = db.collection("users").document(uid).collection("addresses")
            val docRef = if (address.addressId.isNotBlank()) col.document(address.addressId) else col.document()
            if (address.addressId.isNotBlank()) {
                docRef.update(
                    mapOf(
                        "fullName" to address.fullName.trim().take(120),
                        "phone" to address.phone.trim().take(20),
                        "houseNumber" to address.houseNumber.trim().take(40),
                        "street" to address.street.trim().take(140),
                        "city" to address.city.trim().take(80),
                        "district" to address.district.take(60),
                        "postalCode" to address.postalCode.trim().take(12),
                        "instructions" to address.instructions.trim().take(300),
                        "defaultAddress" to address.defaultAddress
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "fullName" to address.fullName.trim().take(120),
                        "phone" to address.phone.trim().take(20),
                        "houseNumber" to address.houseNumber.trim().take(40),
                        "street" to address.street.trim().take(140),
                        "city" to address.city.trim().take(80),
                        "district" to address.district.take(60),
                        "postalCode" to address.postalCode.trim().take(12),
                        "instructions" to address.instructions.trim().take(300),
                        "defaultAddress" to address.defaultAddress,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun deleteAddress(uid: String, addressId: String): Result<Unit> =
        safeWrite(OperationType.DELETE, "users/$uid/addresses/$addressId") {
            require(uid == requireUserId())
            db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
        }

    // ---- Notifications ----
    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("users").document(uid).collection("notifications").snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err -> logFlowError(err, OperationType.LIST, "users/$uid/notifications"); throw err }

    suspend fun pushNotification(uid: String, title: String, message: String, type: String = "ORDER"): Result<Unit> =
        safeWrite(OperationType.CREATE, "users/$uid/notifications") {
            db.collection("users").document(uid).collection("notifications").document().set(
                mapOf(
                    "title" to title.take(120),
                    "message" to message.take(500),
                    "type" to type.take(40),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun markNotificationRead(uid: String, notificationId: String): Result<Unit> =
        safeWrite(OperationType.UPDATE, "users/$uid/notifications/$notificationId") {
            db.collection("users").document(uid).collection("notifications").document(notificationId)
                .update("read", true).await()
        }

    // ---- Orders & Demo Checkout ----
    fun observeCustomerOrders(uid: String): Flow<List<OrderRecord>> =
        db.collection("orders")
            .whereEqualTo("customerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err -> logFlowError(err, OperationType.LIST, "orders"); throw err }

    fun observeTransactions(uid: String): Flow<List<TransactionRecord>> =
        db.collection("transactions")
            .whereEqualTo("customerId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(TransactionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err -> logFlowError(err, OperationType.LIST, "transactions"); throw err }

    suspend fun placeDemoOrder(
        uid: String,
        customerName: String,
        items: List<CartEntry>,
        address: DeliveryAddress,
        subtotal: Double,
        deliveryFee: Double,
        discount: Double,
        total: Double,
        couponCode: String,
        paymentMethod: PaymentMethod,
        simulateSuccess: Boolean
    ): Result<Pair<OrderRecord, TransactionRecord>> = safeWrite(OperationType.CREATE, "orders") {
        require(uid == requireUserId())
        require(items.isNotEmpty()) { "Cart is empty" }

        val orderRef = db.collection("orders").document()
        val txRef = db.collection("transactions").document()
        val reference = "AX-${UUID.randomUUID().toString().take(8).uppercase()}"

        val paymentStatus = when {
            paymentMethod == PaymentMethod.COD -> PaymentStatus.COD_PENDING
            simulateSuccess -> PaymentStatus.PAID_DEMO
            else -> PaymentStatus.FAILED_DEMO
        }
        val orderStatus = when {
            paymentMethod == PaymentMethod.COD -> OrderStatus.CONFIRMED
            simulateSuccess -> OrderStatus.CONFIRMED
            else -> OrderStatus.PENDING
        }
        val txStatus = when {
            paymentMethod == PaymentMethod.COD -> "PENDING_COD"
            simulateSuccess -> "SUCCESS_DEMO"
            else -> "FAILED_DEMO"
        }

        val itemMaps = items.map { entry ->
            mapOf(
                "productId" to entry.productId,
                "title" to entry.title,
                "sellerId" to entry.sellerId,
                "sellerOwnerId" to entry.sellerOwnerId,
                "sellerName" to entry.sellerName,
                "price" to entry.price,
                "quantity" to entry.quantity,
                "imageUrl" to entry.imageUrl,
                "selectedColor" to entry.selectedColor,
                "selectedSize" to entry.selectedSize
            )
        }
        val sellerIds = items.map { it.sellerId }.distinct().take(20)
        val sellerOwnerIds = items.map { it.sellerOwnerId.ifBlank { it.sellerId } }.distinct().take(20)

        val orderPayload = mapOf(
            "customerId" to uid,
            "customerName" to customerName.ifBlank { address.fullName }.take(120),
            "sellerIds" to sellerIds,
            "sellerOwnerIds" to sellerOwnerIds,
            "items" to itemMaps,
            "deliveryAddress" to address.toMap(),
            "subtotal" to subtotal,
            "deliveryFee" to deliveryFee,
            "discount" to discount,
            "total" to total,
            "couponCode" to couponCode.take(40),
            "paymentMethod" to paymentMethod.name,
            "paymentStatus" to paymentStatus.name,
            "orderStatus" to orderStatus.name,
            "trackingNotes" to if (simulateSuccess || paymentMethod == PaymentMethod.COD)
                "Order received at Colombo hub (DEMO)." else "Demo payment failed — retry payment.",
            "demoRecord" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val txPayload = mapOf(
            "orderId" to orderRef.id,
            "customerId" to uid,
            "paymentMethod" to paymentMethod.name,
            "amount" to total,
            "currency" to "LKR",
            "status" to txStatus,
            "reference" to reference,
            "demoTransaction" to true,
            "createdAt" to FieldValue.serverTimestamp()
        )

        val batch = db.batch()
        batch.set(orderRef, orderPayload)
        batch.set(txRef, txPayload)
        if (simulateSuccess || paymentMethod == PaymentMethod.COD) {
            items.forEach { entry ->
                batch.delete(db.collection("users").document(uid).collection("cart").document(entry.productId))
            }
        }
        batch.commit().await()

        // Try best-effort notification
        pushNotification(
            uid = uid,
            title = if (txStatus == "FAILED_DEMO") "Demo Payment Failed" else "Order Confirmed ($reference)",
            message = if (txStatus == "FAILED_DEMO")
                "Your simulated payment could not be completed. No money was charged."
            else "Thank you for shopping at AUREX MARKET. Total: LKR ${"%.2f".format(total)} (DEMO).",
            type = "ORDER"
        )

        OrderRecord(
            orderId = orderRef.id,
            customerId = uid,
            customerName = customerName,
            sellerIds = sellerIds,
            sellerOwnerIds = sellerOwnerIds,
            items = itemMaps,
            deliveryAddress = address.toMap(),
            subtotal = subtotal,
            deliveryFee = deliveryFee,
            discount = discount,
            total = total,
            couponCode = couponCode,
            paymentMethod = paymentMethod.name,
            paymentStatus = paymentStatus.name,
            orderStatus = orderStatus.name,
            demoRecord = true
        ) to TransactionRecord(
            transactionId = txRef.id,
            orderId = orderRef.id,
            customerId = uid,
            paymentMethod = paymentMethod.name,
            amount = total,
            currency = "LKR",
            status = txStatus,
            reference = reference,
            demoTransaction = true
        )
    }

    suspend fun cancelOrder(orderId: String): Result<Unit> = safeWrite(OperationType.UPDATE, "orders/$orderId") {
        db.collection("orders").document(orderId).update(
            mapOf(
                "orderStatus" to OrderStatus.CANCELLED.name,
                "trackingNotes" to "Cancelled by customer.",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    // ---- Internal Helpers ----
    internal suspend fun <T> safeWrite(
        op: OperationType,
        path: String,
        block: suspend () -> T
    ): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, op, path)
        Result.failure(e)
    }

    internal fun logFlowError(err: Throwable, op: OperationType, path: String) {
        if (err is CancellationException && err.cause == null) return
        handleFirestoreError(err, op, path)
    }
}
