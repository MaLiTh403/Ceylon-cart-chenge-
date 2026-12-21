package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.friendlyErrorMessage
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
import com.example.data.model.ProductItem
import com.example.data.model.ProductStatus
import com.example.data.model.SampleCatalog
import com.example.data.model.SellerApprovalStatus
import com.example.data.model.SellerProfile
import com.example.data.model.TransactionRecord
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.model.WishlistEntry
import com.example.data.preferences.AppPreferences
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.SellerAndAdminRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AurexViewModel(
    val repo: MarketplaceRepository,
    val sellerAdminRepo: SellerAndAdminRepository,
    val prefs: AppPreferences,
    val currentUserId: String,
    val authEmail: String?,
    val authDisplayName: String?,
    val authPhotoUrl: String?,
    val authEmailVerified: Boolean
) : ViewModel() {

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    val isAdminUser: Boolean
        get() = (authEmail.equals(ADMIN_EMAIL, ignoreCase = true) && authEmailVerified) ||
            userProfile.value?.roleEnum() == UserRole.ADMIN

    val userProfile: StateFlow<UserProfile?> = repo.observeUserProfile(currentUserId)
        .safeCatch(null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val categories: StateFlow<List<CategoryItem>> = repo.observeCategories()
        .safeCatch(SampleCatalog.categories)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SampleCatalog.categories)

    val products: StateFlow<List<ProductItem>> = repo.observeActiveProducts()
        .safeCatch(SampleCatalog.products)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SampleCatalog.products)

    val sellers: StateFlow<List<SellerProfile>> = repo.observeApprovedSellers()
        .safeCatch(SampleCatalog.sellers)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SampleCatalog.sellers)

    val coupons: StateFlow<List<CouponRecord>> = repo.observeActiveCoupons()
        .safeCatch(SampleCatalog.coupons)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SampleCatalog.coupons)

    val settings: StateFlow<MarketplaceSettings> = repo.observeMarketplaceSettings()
        .safeCatch(MarketplaceSettings())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), MarketplaceSettings())

    val cart: StateFlow<List<CartEntry>> = repo.observeCart(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val wishlist: StateFlow<List<WishlistEntry>> = repo.observeWishlist(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val addresses: StateFlow<List<DeliveryAddress>> = repo.observeAddresses(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notifications: StateFlow<List<AppNotification>> = repo.observeNotifications(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myOrders: StateFlow<List<OrderRecord>> = repo.observeCustomerOrders(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myTransactions: StateFlow<List<TransactionRecord>> = repo.observeTransactions(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mySellerProfile: StateFlow<SellerProfile?> = sellerAdminRepo.observeMySellerProfile(currentUserId)
        .safeCatch(null)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val mySellerProducts: StateFlow<List<ProductItem>> = sellerAdminRepo.observeMyProducts(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val mySellerOrders: StateFlow<List<OrderRecord>> = sellerAdminRepo.observeSellerOrders(currentUserId)
        .safeCatch(emptyList())
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // Preferences
    val selectedDistrict: StateFlow<String> = prefs.selectedDistrict
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "Colombo")
    val recentSearches: StateFlow<List<String>> = prefs.recentSearches
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val recentlyViewedIds: StateFlow<List<String>> = prefs.recentlyViewedIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val darkMode: StateFlow<Boolean> = prefs.darkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)
    val language: StateFlow<String> = prefs.language
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), "en")

    // Admin streams (lazy collected only inside Admin UI)
    val adminUsers: StateFlow<List<UserProfile>> by lazy {
        sellerAdminRepo.observeAllUsers().safeCatch(emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }
    val adminSellers: StateFlow<List<SellerProfile>> by lazy {
        sellerAdminRepo.observeAllSellers().safeCatch(emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }
    val adminProducts: StateFlow<List<ProductItem>> by lazy {
        sellerAdminRepo.observeAllProducts().safeCatch(emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }
    val adminOrders: StateFlow<List<OrderRecord>> by lazy {
        sellerAdminRepo.observeAllOrders().safeCatch(emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }
    val adminCoupons: StateFlow<List<CouponRecord>> by lazy {
        sellerAdminRepo.observeAllCoupons().safeCatch(emptyList())
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    }

    init {
        viewModelScope.launch {
            repo.ensureUserProfile(currentUserId, authDisplayName, authEmail, authPhotoUrl)
        }
    }

    fun clearToast() { _toastMessage.value = null }
    fun showMessage(msg: String) { _toastMessage.value = msg }

    fun setDistrict(district: String) { viewModelScope.launch { prefs.setDistrict(district) } }
    fun setDarkMode(enabled: Boolean) { viewModelScope.launch { prefs.setDarkMode(enabled) } }
    fun setLanguage(lang: String) {
        viewModelScope.launch {
            prefs.setLanguage(lang)
            repo.updateProfile(
                currentUserId,
                userProfile.value?.fullName ?: authDisplayName.orEmpty(),
                userProfile.value?.phone.orEmpty(),
                selectedDistrict.value,
                lang
            )
        }
    }
    fun addRecentSearch(q: String) { viewModelScope.launch { prefs.addRecentSearch(q) } }
    fun clearRecentSearches() { viewModelScope.launch { prefs.clearRecentSearches() } }
    fun recordView(productId: String) { viewModelScope.launch { prefs.recordProductView(productId) } }

    fun addToCart(product: ProductItem, qty: Long = 1L, color: String = "", size: String = "", onDone: (() -> Unit)? = null) {
        runAction("Added to cart") {
            repo.addToCart(currentUserId, product, qty, color, size).also { if (it.isSuccess) onDone?.invoke() }
        }
    }

    fun updateCartQty(item: CartEntry, newQty: Long) {
        viewModelScope.launch {
            repo.updateCartQty(currentUserId, item.productId, newQty, item.maxStock)
                .onFailure { _toastMessage.value = friendlyErrorMessage(it) }
        }
    }

    fun toggleCartSelected(item: CartEntry) {
        viewModelScope.launch { repo.toggleCartSelected(currentUserId, item.productId, !item.selected) }
    }

    fun removeFromCart(productId: String) {
        runAction("Removed from cart") { repo.removeFromCart(currentUserId, productId) }
    }

    fun toggleWishlist(product: ProductItem) {
        val saved = wishlist.value.any { it.productId == product.productId }
        runAction(if (saved) "Removed from wishlist" else "Saved to wishlist") {
            repo.toggleWishlist(currentUserId, product, saved)
        }
    }

    fun saveAddress(address: DeliveryAddress, onSaved: () -> Unit = {}) {
        runAction("Address saved") { repo.saveAddress(currentUserId, address).also { if (it.isSuccess) onSaved() } }
    }

    fun deleteAddress(addressId: String) {
        runAction("Address deleted") { repo.deleteAddress(currentUserId, addressId) }
    }

    fun updateProfile(fullName: String, phone: String, district: String) {
        runAction("Profile updated") {
            repo.updateProfile(currentUserId, fullName, phone, district, language.value)
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch { repo.markNotificationRead(currentUserId, id) }
    }

    fun submitReview(productId: String, rating: Int, comment: String, onDone: () -> Unit) {
        val name = userProfile.value?.fullName?.ifBlank { authDisplayName.orEmpty() } ?: "Aurex Customer"
        runAction("Review submitted") { repo.addReview(productId, name, rating, comment).also { if (it.isSuccess) onDone() } }
    }

    fun placeOrder(
        items: List<CartEntry>,
        address: DeliveryAddress,
        subtotal: Double,
        deliveryFee: Double,
        discount: Double,
        total: Double,
        couponCode: String,
        method: PaymentMethod,
        simulateSuccess: Boolean,
        onResult: (Result<Pair<OrderRecord, TransactionRecord>>) -> Unit
    ) {
        viewModelScope.launch {
            _busy.value = true
            val res = repo.placeDemoOrder(
                uid = currentUserId,
                customerName = userProfile.value?.fullName ?: address.fullName,
                items = items,
                address = address,
                subtotal = subtotal,
                deliveryFee = deliveryFee,
                discount = discount,
                total = total,
                couponCode = couponCode,
                paymentMethod = method,
                simulateSuccess = simulateSuccess
            )
            _busy.value = false
            res.onFailure { _toastMessage.value = friendlyErrorMessage(it) }
            onResult(res)
        }
    }

    fun cancelOrder(orderId: String) { runAction("Order cancelled") { repo.cancelOrder(orderId) } }

    // ---- Seller ----
    fun registerSeller(
        shopName: String,
        desc: String,
        email: String,
        phone: String,
        address: String,
        district: String,
        brNumber: String,
        onDone: () -> Unit
    ) {
        runAction("Seller application submitted (Pending Admin Approval)") {
            sellerAdminRepo.registerSeller(shopName, desc, email, phone, address, district, brNumber)
                .also { if (it.isSuccess) onDone() }
        }
    }

    fun saveSellerProduct(seller: SellerProfile, product: ProductItem, onDone: () -> Unit) {
        runAction("Product saved") {
            sellerAdminRepo.saveProduct(seller, product).also { if (it.isSuccess) onDone() }
        }
    }

    fun deleteSellerProduct(productId: String) {
        runAction("Product deleted") { sellerAdminRepo.deleteProduct(productId) }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus, notes: String) {
        runAction("Order updated to ${status.label}") {
            sellerAdminRepo.updateOrderStatus(orderId, status, notes)
        }
    }

    // ---- Admin ----
    fun adminSetAccountStatus(uid: String, status: AccountStatus) {
        runAction("Account updated to ${status.name}") { sellerAdminRepo.setAccountStatus(uid, status) }
    }

    fun adminSetSellerStatus(sellerId: String, status: SellerApprovalStatus) {
        runAction("Seller set to ${status.name}") { sellerAdminRepo.setSellerApproval(sellerId, status) }
    }

    fun adminSetProductStatus(productId: String, status: ProductStatus) {
        runAction("Product set to ${status.name}") { sellerAdminRepo.setProductStatus(productId, status) }
    }

    fun adminSaveCategory(cat: CategoryItem, onDone: () -> Unit = {}) {
        runAction("Category saved") { sellerAdminRepo.saveCategory(cat).also { if (it.isSuccess) onDone() } }
    }

    fun adminDeleteCategory(id: String) {
        runAction("Category deleted") { sellerAdminRepo.deleteCategory(id) }
    }

    fun adminSaveCoupon(coupon: CouponRecord, onDone: () -> Unit = {}) {
        runAction("Coupon saved") { sellerAdminRepo.saveCoupon(coupon).also { if (it.isSuccess) onDone() } }
    }

    fun adminToggleCoupon(id: String, active: Boolean) {
        runAction(if (active) "Coupon enabled" else "Coupon disabled") {
            sellerAdminRepo.toggleCouponActive(id, active)
        }
    }

    fun adminDeleteCoupon(id: String) {
        runAction("Coupon deleted") { sellerAdminRepo.deleteCoupon(id) }
    }

    fun adminSeedDatabase() {
        viewModelScope.launch {
            _busy.value = true
            sellerAdminRepo.seedSampleMarketplace()
                .onSuccess { count -> _toastMessage.value = "Seeded $count sample marketplace records to Firestore!" }
                .onFailure { _toastMessage.value = friendlyErrorMessage(it) }
            _busy.value = false
        }
    }

    private fun runAction(successMessage: String, block: suspend () -> Result<Unit>) {
        viewModelScope.launch {
            _busy.value = true
            block()
                .onSuccess { _toastMessage.value = successMessage }
                .onFailure { _toastMessage.value = friendlyErrorMessage(it) }
            _busy.value = false
        }
    }

    private fun <T> Flow<T>.safeCatch(fallback: T): Flow<T> = this.catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        emit(fallback)
    }
}
