package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.model.AccountStatus
import com.example.data.model.CategoryItem
import com.example.data.model.CouponRecord
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.ProductItem
import com.example.data.model.ProductStatus
import com.example.data.model.SampleCatalog
import com.example.data.model.SellerApprovalStatus
import com.example.data.model.SellerProfile
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SellerAndAdminRepository(private val core: MarketplaceRepository) {
    private val db get() = core.db
    private fun requireUid(): String =
        Firebase.auth.currentUser?.uid ?: throw IllegalStateException("Sign in required")

    // ---- Seller ----
    fun observeMySellerProfile(ownerId: String): Flow<SellerProfile?> =
        db.collection("sellers")
            .whereEqualTo("ownerId", ownerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(SellerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .firstOrNull()
            }
            .catch { err -> core.logFlowError(err, OperationType.LIST, "sellers"); throw err }

    fun observeMyProducts(ownerId: String): Flow<List<ProductItem>> =
        db.collection("products")
            .whereEqualTo("sellerOwnerId", ownerId)
            .snapshots()
            .map { it.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err -> core.logFlowError(err, OperationType.LIST, "products"); throw err }

    fun observeSellerOrders(ownerId: String): Flow<List<OrderRecord>> =
        db.collection("orders")
            .whereArrayContains("sellerOwnerIds", ownerId)
            .snapshots()
            .map { snap ->
                snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err -> core.logFlowError(err, OperationType.LIST, "orders"); throw err }

    suspend fun registerSeller(
        shopName: String,
        description: String,
        email: String,
        phone: String,
        address: String,
        district: String,
        brNumber: String
    ): Result<Unit> = core.safeWrite(OperationType.CREATE, "sellers") {
        val uid = requireUid()
        db.collection("sellers").document(uid).set(
            mapOf(
                "ownerId" to uid,
                "shopName" to shopName.trim().take(100),
                "description" to description.trim().take(1000),
                "email" to email.trim().take(180),
                "phone" to phone.trim().take(25),
                "address" to address.trim().take(250),
                "district" to district.take(60),
                "brNumber" to brNumber.trim().take(60),
                "approvalStatus" to SellerApprovalStatus.PENDING.name,
                "rating" to 0.0,
                "totalSales" to 0.0,
                "logoUrl" to "",
                "demoSeed" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun saveProduct(seller: SellerProfile, product: ProductItem): Result<Unit> =
        core.safeWrite(OperationType.WRITE, "products") {
            val uid = requireUid()
            val col = db.collection("products")
            val isEdit = product.productId.isNotBlank()
            val docRef = if (isEdit) col.document(product.productId) else col.document()
            val safeOrig = product.originalPrice.coerceAtLeast(product.price)
            val validImages = product.images.filter { it.isNotBlank() }.take(5)
            val baseMap = mutableMapOf<String, Any>(
                "title" to product.title.trim().take(180),
                "description" to product.description.trim().take(2500),
                "categoryId" to product.categoryId,
                "subcategory" to product.subcategory.take(80),
                "brand" to product.brand.trim().take(80),
                "sku" to product.sku.trim().take(60),
                "price" to product.price,
                "originalPrice" to safeOrig,
                "stock" to product.stock.coerceIn(0L, 100000L),
                "images" to validImages,
                "colors" to product.colors.take(12),
                "sizes" to product.sizes.take(12),
                "specifications" to product.specifications.take(1500),
                "flashDeal" to product.flashDeal,
                "featured" to product.featured,
                "status" to product.status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isEdit) {
                docRef.update(baseMap).await()
            } else {
                baseMap["sellerId"] = seller.sellerId
                baseMap["sellerOwnerId"] = uid
                baseMap["sellerName"] = seller.shopName.take(120)
                baseMap["rating"] = 0.0
                baseMap["reviewCount"] = 0L
                baseMap["soldCount"] = 0L
                baseMap["demoSeed"] = false
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(baseMap).await()
            }
        }

    suspend fun deleteProduct(productId: String): Result<Unit> =
        core.safeWrite(OperationType.DELETE, "products/$productId") {
            db.collection("products").document(productId).delete().await()
        }

    suspend fun updateOrderStatus(orderId: String, status: OrderStatus, notes: String): Result<Unit> =
        core.safeWrite(OperationType.UPDATE, "orders/$orderId") {
            db.collection("orders").document(orderId).update(
                mapOf(
                    "orderStatus" to status.name,
                    "trackingNotes" to notes.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    // ---- Admin ----
    fun observeAllUsers(): Flow<List<UserProfile>> =
        db.collection("users").snapshots()
            .map { it.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err -> core.logFlowError(err, OperationType.LIST, "users"); throw err }

    fun observeAllSellers(): Flow<List<SellerProfile>> =
        db.collection("sellers").snapshots()
            .map { it.toObjects(SellerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err -> core.logFlowError(err, OperationType.LIST, "sellers"); throw err }

    fun observeAllProducts(): Flow<List<ProductItem>> =
        db.collection("products").snapshots()
            .map { it.toObjects(ProductItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err -> core.logFlowError(err, OperationType.LIST, "products"); throw err }

    fun observeAllOrders(): Flow<List<OrderRecord>> =
        db.collection("orders").snapshots()
            .map { snap ->
                snap.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { err -> core.logFlowError(err, OperationType.LIST, "orders"); throw err }

    fun observeAllCoupons(): Flow<List<CouponRecord>> =
        db.collection("coupons").snapshots()
            .map { it.toObjects(CouponRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { err -> core.logFlowError(err, OperationType.LIST, "coupons"); throw err }

    suspend fun setAccountStatus(uid: String, status: AccountStatus): Result<Unit> =
        core.safeWrite(OperationType.UPDATE, "users/$uid") {
            db.collection("users").document(uid).update(
                mapOf("accountStatus" to status.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun setSellerApproval(sellerId: String, status: SellerApprovalStatus): Result<Unit> =
        core.safeWrite(OperationType.UPDATE, "sellers/$sellerId") {
            db.collection("sellers").document(sellerId).update(
                mapOf("approvalStatus" to status.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun setProductStatus(productId: String, status: ProductStatus): Result<Unit> =
        core.safeWrite(OperationType.UPDATE, "products/$productId") {
            db.collection("products").document(productId).update(
                mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun saveCategory(category: CategoryItem): Result<Unit> =
        core.safeWrite(OperationType.WRITE, "categories") {
            val id = category.categoryId.ifBlank {
                category.name.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').take(40)
            }
            val ref = db.collection("categories").document(id)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "name" to category.name.trim().take(80),
                        "description" to category.description.trim().take(300),
                        "iconName" to category.iconName.ifBlank { "category" },
                        "subcategories" to category.subcategories.take(25),
                        "sortOrder" to category.sortOrder,
                        "active" to category.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "name" to category.name.trim().take(80),
                        "description" to category.description.trim().take(300),
                        "iconName" to category.iconName.ifBlank { "category" },
                        "subcategories" to category.subcategories.take(25),
                        "imageUrl" to category.imageUrl.take(600),
                        "sortOrder" to category.sortOrder,
                        "active" to category.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun deleteCategory(categoryId: String): Result<Unit> =
        core.safeWrite(OperationType.DELETE, "categories/$categoryId") {
            db.collection("categories").document(categoryId).delete().await()
        }

    suspend fun saveCoupon(coupon: CouponRecord): Result<Unit> =
        core.safeWrite(OperationType.WRITE, "coupons") {
            val id = coupon.couponId.ifBlank { "cp_${coupon.code.lowercase().replace(Regex("[^a-z0-9]"), "")}" }
            val ref = db.collection("coupons").document(id)
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "code" to coupon.code.trim().uppercase().take(32),
                        "description" to coupon.description.trim().take(200),
                        "discountPercent" to coupon.discountPercent.coerceIn(1L, 90L),
                        "minOrderValue" to coupon.minOrderValue.coerceAtLeast(0.0),
                        "expiryMillis" to coupon.expiryMillis,
                        "active" to coupon.active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "code" to coupon.code.trim().uppercase().take(32),
                        "description" to coupon.description.trim().take(200),
                        "discountPercent" to coupon.discountPercent.coerceIn(1L, 90L),
                        "minOrderValue" to coupon.minOrderValue.coerceAtLeast(0.0),
                        "expiryMillis" to coupon.expiryMillis,
                        "active" to coupon.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

    suspend fun toggleCouponActive(couponId: String, active: Boolean): Result<Unit> =
        core.safeWrite(OperationType.UPDATE, "coupons/$couponId") {
            db.collection("coupons").document(couponId).update(
                mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
        }

    suspend fun deleteCoupon(couponId: String): Result<Unit> =
        core.safeWrite(OperationType.DELETE, "coupons/$couponId") {
            db.collection("coupons").document(couponId).delete().await()
        }

    suspend fun seedSampleMarketplace(): Result<Int> =
        core.safeWrite(OperationType.WRITE, "seed") {
            var count = 0
            val batch = db.batch()

            SampleCatalog.categories.forEach { cat ->
                batch.set(
                    db.collection("categories").document(cat.categoryId),
                    mapOf(
                        "name" to cat.name,
                        "description" to cat.description,
                        "iconName" to cat.iconName,
                        "subcategories" to cat.subcategories,
                        "imageUrl" to cat.imageUrl,
                        "sortOrder" to cat.sortOrder,
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                count++
            }
            SampleCatalog.sellers.forEach { s ->
                batch.set(
                    db.collection("sellers").document(s.sellerId),
                    mapOf(
                        "ownerId" to s.ownerId,
                        "shopName" to s.shopName,
                        "description" to s.description,
                        "email" to s.email,
                        "phone" to s.phone,
                        "address" to s.address,
                        "district" to s.district,
                        "brNumber" to s.brNumber,
                        "approvalStatus" to s.approvalStatus,
                        "rating" to s.rating,
                        "totalSales" to s.totalSales,
                        "logoUrl" to s.logoUrl,
                        "demoSeed" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                count++
            }
            SampleCatalog.products.forEach { p ->
                batch.set(
                    db.collection("products").document(p.productId),
                    mapOf(
                        "sellerId" to p.sellerId,
                        "sellerOwnerId" to p.sellerOwnerId,
                        "sellerName" to p.sellerName,
                        "title" to p.title,
                        "description" to p.description,
                        "categoryId" to p.categoryId,
                        "subcategory" to p.subcategory,
                        "brand" to p.brand,
                        "sku" to p.sku,
                        "price" to p.price,
                        "originalPrice" to p.originalPrice,
                        "stock" to p.stock,
                        "images" to p.images,
                        "colors" to p.colors,
                        "sizes" to p.sizes,
                        "specifications" to p.specifications,
                        "rating" to p.rating,
                        "reviewCount" to p.reviewCount,
                        "soldCount" to p.soldCount,
                        "flashDeal" to p.flashDeal,
                        "featured" to p.featured,
                        "status" to ProductStatus.ACTIVE.name,
                        "demoSeed" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                count++
            }
            SampleCatalog.coupons.forEach { c ->
                batch.set(
                    db.collection("coupons").document(c.couponId),
                    mapOf(
                        "code" to c.code,
                        "description" to c.description,
                        "discountPercent" to c.discountPercent,
                        "minOrderValue" to c.minOrderValue,
                        "expiryMillis" to c.expiryMillis,
                        "active" to c.active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                count++
            }
            SampleCatalog.reviews.forEach { r ->
                batch.set(
                    db.collection("reviews").document(r.reviewId),
                    mapOf(
                        "productId" to r.productId,
                        "userId" to r.userId,
                        "userName" to r.userName,
                        "rating" to r.rating,
                        "comment" to r.comment,
                        "verifiedPurchase" to r.verifiedPurchase,
                        "demoSeed" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                count++
            }
            batch.set(
                db.collection("app_settings").document("marketplace"),
                mapOf(
                    "colomboDeliveryFee" to 350.0,
                    "islandwideDeliveryFee" to 550.0,
                    "freeDeliveryThreshold" to 25000.0,
                    "currency" to "LKR",
                    "seeded" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            count
        }
}
