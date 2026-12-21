package com.example.ui.navigation

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.model.CartEntry
import com.example.data.model.ProductItem
import com.example.data.preferences.AppPreferences
import com.example.data.repository.MarketplaceRepository
import com.example.data.repository.SellerAndAdminRepository
import com.example.data.repository.signOutUser
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CheckoutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.OrdersScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SellerHubScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.WishlistScreen
import com.example.ui.theme.AurexBlack
import com.example.ui.theme.AurexGold
import com.example.ui.theme.AurexMarketTheme
import com.example.ui.viewmodel.AurexViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private enum class CustomerTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    CATEGORIES(R.string.nav_categories, Icons.Rounded.Category, Icons.Outlined.Category),
    WISHLIST(R.string.nav_wishlist, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    CART(R.string.nav_cart, Icons.Rounded.ShoppingCart, Icons.Outlined.ShoppingCart),
    ACCOUNT(R.string.nav_account, Icons.Rounded.Person, Icons.Outlined.PersonOutline)
}

private sealed interface SubRoute {
    data object None : SubRoute
    data object Search : SubRoute
    data class ProductDetail(val product: ProductItem) : SubRoute
    data class Checkout(val items: List<CartEntry>) : SubRoute
    data object Orders : SubRoute
    data object Notifications : SubRoute
    data object SellerHub : SubRoute
    data object AdminDashboard : SubRoute
}

@Composable
fun AurexApp() {
    val context = LocalContext.current
    val prefs = remember(context) { AppPreferences(context.applicationContext) }
    val darkMode by prefs.darkMode.collectAsStateWithLifecycle(initialValue = false)
    val onboardingDone by prefs.onboardingDone.collectAsStateWithLifecycle(initialValue = false)
    val scope = rememberCoroutineScope()

    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    AurexMarketTheme(darkTheme = darkMode) {
        when {
            showSplash -> SplashScreen(onFinished = { showSplash = false })
            currentUser == null && !onboardingDone -> OnboardingScreen(
                onComplete = { scope.launch { prefs.setOnboardingDone(true) } }
            )
            currentUser == null -> AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
            else -> {
                val user = currentUser!!
                key(user.uid) {
                    val vm: AurexViewModel = viewModel(
                        key = user.uid,
                        factory = viewModelFactory {
                            initializer {
                                val app = checkNotNull(this[APPLICATION_KEY])
                                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                                val repo = MarketplaceRepository(db)
                                AurexViewModel(
                                    repo = repo,
                                    sellerAdminRepo = SellerAndAdminRepository(repo),
                                    prefs = AppPreferences(app),
                                    currentUserId = user.uid,
                                    authEmail = user.email,
                                    authDisplayName = user.displayName,
                                    authPhotoUrl = user.photoUrl?.toString(),
                                    authEmailVerified = user.isEmailVerified
                                )
                            }
                        }
                    )
                    AuthenticatedMarketplaceShell(vm = vm)
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedMarketplaceShell(vm: AurexViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val userProfile by vm.userProfile.collectAsStateWithLifecycle()
    val categories by vm.categories.collectAsStateWithLifecycle()
    val products by vm.products.collectAsStateWithLifecycle()
    val sellers by vm.sellers.collectAsStateWithLifecycle()
    val coupons by vm.coupons.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    val wishlist by vm.wishlist.collectAsStateWithLifecycle()
    val addresses by vm.addresses.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()
    val myOrders by vm.myOrders.collectAsStateWithLifecycle()
    val mySellerProfile by vm.mySellerProfile.collectAsStateWithLifecycle()
    val mySellerProducts by vm.mySellerProducts.collectAsStateWithLifecycle()
    val mySellerOrders by vm.mySellerOrders.collectAsStateWithLifecycle()
    val district by vm.selectedDistrict.collectAsStateWithLifecycle()
    val recentSearches by vm.recentSearches.collectAsStateWithLifecycle()
    val recentlyViewedIds by vm.recentlyViewedIds.collectAsStateWithLifecycle()
    val darkMode by vm.darkMode.collectAsStateWithLifecycle()
    val language by vm.language.collectAsStateWithLifecycle()
    val toast by vm.toastMessage.collectAsStateWithLifecycle()

    val wishlistIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }
    val unreadNotifCount = remember(notifications) { notifications.count { !it.read } }
    val cartCount = remember(cart) { cart.sumOf { it.quantity }.toInt() }

    var activeTab by remember { mutableStateOf(CustomerTab.HOME) }
    var initialCategoryId by remember { mutableStateOf("") }
    var subRoute by remember { mutableStateOf<SubRoute>(SubRoute.None) }

    LaunchedEffect(toast) {
        toast?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearToast()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wideLayout = maxWidth >= 600.dp

        when (val route = subRoute) {
            SubRoute.Search -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0)
                ) { pad ->
                    SearchScreen(
                        products = products,
                        categories = categories,
                        sellers = sellers,
                        recentSearches = recentSearches,
                        wishlistIds = wishlistIds,
                        onRecordSearch = vm::addRecentSearch,
                        onClearHistory = vm::clearRecentSearches,
                        onBack = { subRoute = SubRoute.None },
                        onOpenProduct = { subRoute = SubRoute.ProductDetail(it) },
                        onToggleWishlist = vm::toggleWishlist,
                        onAddToCart = { vm.addToCart(it) }
                    )
                }
            }
            is SubRoute.ProductDetail -> {
                val p = route.product
                val fee = settings.calculateDeliveryFee(district, p.price)
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.statusBarsPadding()
                ) { _ ->
                    ProductDetailScreen(
                        product = p,
                        seller = sellers.find { it.sellerId == p.sellerId },
                        reviewsFlow = vm.repo.observeReviews(p.productId),
                        isWishlisted = p.productId in wishlistIds,
                        district = district,
                        deliveryFee = fee,
                        onRecordView = { vm.recordView(p.productId) },
                        onBack = { subRoute = SubRoute.None },
                        onToggleWishlist = { vm.toggleWishlist(p) },
                        onAddToCart = { qty, color, size -> vm.addToCart(p, qty, color, size) },
                        onBuyNow = { qty, color, size ->
                            val instantEntry = CartEntry(
                                productId = p.productId,
                                title = p.title,
                                brand = p.brand,
                                sellerId = p.sellerId,
                                sellerOwnerId = p.sellerOwnerId,
                                sellerName = p.sellerName,
                                price = p.price,
                                originalPrice = p.originalPrice,
                                imageUrl = p.primaryImage,
                                quantity = qty,
                                maxStock = p.stock.coerceAtLeast(1L),
                                selectedColor = color,
                                selectedSize = size,
                                selected = true
                            )
                            subRoute = SubRoute.Checkout(listOf(instantEntry))
                        },
                        onSubmitReview = { rating, comment, done ->
                            vm.submitReview(p.productId, rating, comment, done)
                        }
                    )
                }
            }
            is SubRoute.Checkout -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.statusBarsPadding()
                ) { _ ->
                    CheckoutScreen(
                        items = route.items,
                        savedAddresses = addresses,
                        coupons = coupons,
                        settings = settings,
                        defaultDistrict = district,
                        defaultName = userProfile?.fullName ?: vm.authDisplayName.orEmpty(),
                        defaultPhone = userProfile?.phone.orEmpty(),
                        onSaveAddress = { vm.saveAddress(it) },
                        onPlaceOrder = { addr, sub, fee, disc, tot, code, method, ok, cb ->
                            vm.placeOrder(route.items, addr, sub, fee, disc, tot, code, method, ok, cb)
                        },
                        onDoneToOrders = { subRoute = SubRoute.Orders },
                        onBack = { subRoute = SubRoute.None }
                    )
                }
            }
            SubRoute.Orders -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                ) { _ ->
                    OrdersScreen(
                        orders = myOrders,
                        onCancelOrder = vm::cancelOrder,
                        onBack = { subRoute = SubRoute.None }
                    )
                }
            }
            SubRoute.Notifications -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                ) { _ ->
                    NotificationsScreen(
                        notifications = notifications,
                        onMarkRead = vm::markNotificationRead,
                        onBack = { subRoute = SubRoute.None }
                    )
                }
            }
            SubRoute.SellerHub -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.statusBarsPadding()
                ) { _ ->
                    SellerHubScreen(
                        sellerProfile = mySellerProfile,
                        myProducts = mySellerProducts,
                        myOrders = mySellerOrders,
                        categories = categories,
                        defaultEmail = vm.authEmail.orEmpty(),
                        defaultName = userProfile?.fullName ?: vm.authDisplayName.orEmpty(),
                        onRegisterSeller = vm::registerSeller,
                        onSaveProduct = vm::saveSellerProduct,
                        onDeleteProduct = vm::deleteSellerProduct,
                        onUpdateOrderStatus = vm::updateOrderStatus,
                        onBack = { subRoute = SubRoute.None }
                    )
                }
            }
            SubRoute.AdminDashboard -> {
                if (!vm.isAdminUser) {
                    subRoute = SubRoute.None
                } else {
                    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
                    val adminSellers by vm.adminSellers.collectAsStateWithLifecycle()
                    val adminProducts by vm.adminProducts.collectAsStateWithLifecycle()
                    val adminOrders by vm.adminOrders.collectAsStateWithLifecycle()
                    val adminCoupons by vm.adminCoupons.collectAsStateWithLifecycle()
                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        modifier = Modifier.statusBarsPadding().navigationBarsPadding()
                    ) { _ ->
                        AdminDashboardScreen(
                            users = adminUsers,
                            sellers = if (adminSellers.isEmpty()) sellers else adminSellers,
                            products = if (adminProducts.isEmpty()) products else adminProducts,
                            categories = categories,
                            orders = adminOrders,
                            coupons = if (adminCoupons.isEmpty()) coupons else adminCoupons,
                            onSeedDatabase = vm::adminSeedDatabase,
                            onSetUserStatus = vm::adminSetAccountStatus,
                            onSetSellerStatus = vm::adminSetSellerStatus,
                            onSetProductStatus = vm::adminSetProductStatus,
                            onSaveCategory = { vm.adminSaveCategory(it) },
                            onDeleteCategory = vm::adminDeleteCategory,
                            onSaveCoupon = { vm.adminSaveCoupon(it) },
                            onToggleCoupon = vm::adminToggleCoupon,
                            onDeleteCoupon = vm::adminDeleteCoupon,
                            onUpdateOrderStatus = vm::updateOrderStatus,
                            onBack = { subRoute = SubRoute.None }
                        )
                    }
                }
            }
            SubRoute.None -> {
                Scaffold(
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    modifier = Modifier.statusBarsPadding(),
                    bottomBar = {
                        if (!wideLayout) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 4.dp
                            ) {
                                CustomerTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            if (tab == CustomerTab.CART && cartCount > 0) {
                                                BadgedBox(badge = { Badge(containerColor = AurexGold, contentColor = AurexBlack) { Text(cartCount.toString()) } }) {
                                                    Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, null)
                                                }
                                            } else {
                                                Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, null)
                                            }
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = AurexBlack,
                                            selectedTextColor = MaterialTheme.colorScheme.onSurface,
                                            indicatorColor = AurexGold.copy(alpha = 0.28f)
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                ) { padding ->
                    Row(modifier = Modifier.fillMaxSize().padding(padding)) {
                        if (wideLayout) {
                            NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                                CustomerTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, null) },
                                        label = { Text(stringResource(tab.labelRes)) }
                                    )
                                }
                            }
                        }
                        when (activeTab) {
                            CustomerTab.HOME -> HomeScreen(
                                district = district,
                                categories = categories,
                                products = products,
                                sellers = sellers,
                                wishlistIds = wishlistIds,
                                recentlyViewedIds = recentlyViewedIds,
                                unreadNotificationCount = unreadNotifCount,
                                onSelectDistrict = vm::setDistrict,
                                onOpenNotifications = { subRoute = SubRoute.Notifications },
                                onOpenSearch = { subRoute = SubRoute.Search },
                                onOpenCategory = { catId ->
                                    initialCategoryId = catId
                                    activeTab = CustomerTab.CATEGORIES
                                },
                                onOpenProduct = { subRoute = SubRoute.ProductDetail(it) },
                                onToggleWishlist = vm::toggleWishlist,
                                onAddToCart = { vm.addToCart(it) },
                                onRefreshMessage = { vm.showMessage("Marketplace catalog refreshed") },
                                modifier = Modifier.weight(1f)
                            )
                            CustomerTab.CATEGORIES -> CategoriesScreen(
                                categories = categories,
                                products = products,
                                initialCategoryId = initialCategoryId,
                                wishlistIds = wishlistIds,
                                onOpenProduct = { subRoute = SubRoute.ProductDetail(it) },
                                onToggleWishlist = vm::toggleWishlist,
                                onAddToCart = { vm.addToCart(it) }
                            )
                            CustomerTab.WISHLIST -> WishlistScreen(
                                wishlist = wishlist,
                                products = products,
                                onOpenProduct = { subRoute = SubRoute.ProductDetail(it) },
                                onMoveToCart = { vm.addToCart(it) },
                                onRemove = vm::toggleWishlist,
                                onBrowse = { activeTab = CustomerTab.HOME }
                            )
                            CustomerTab.CART -> CartScreen(
                                cart = cart,
                                district = district,
                                settings = settings,
                                onToggleSelect = vm::toggleCartSelected,
                                onUpdateQty = vm::updateCartQty,
                                onRemove = vm::removeFromCart,
                                onContinueShopping = { activeTab = CustomerTab.HOME },
                                onCheckout = { selected -> subRoute = SubRoute.Checkout(selected) }
                            )
                            CustomerTab.ACCOUNT -> AccountScreen(
                                userProfile = userProfile,
                                authEmail = vm.authEmail,
                                authName = vm.authDisplayName,
                                sellerProfile = mySellerProfile,
                                isAdmin = vm.isAdminUser,
                                addresses = addresses,
                                darkMode = darkMode,
                                language = language,
                                orderCount = myOrders.size,
                                wishlistCount = wishlist.size,
                                onUpdateProfile = vm::updateProfile,
                                onDeleteAddress = vm::deleteAddress,
                                onToggleDarkMode = vm::setDarkMode,
                                onSelectLanguage = vm::setLanguage,
                                onOpenOrders = { subRoute = SubRoute.Orders },
                                onOpenWishlist = { activeTab = CustomerTab.WISHLIST },
                                onOpenNotifications = { subRoute = SubRoute.Notifications },
                                onOpenSellerHub = { subRoute = SubRoute.SellerHub },
                                onOpenAdminDashboard = { subRoute = SubRoute.AdminDashboard },
                                onSignOut = {
                                    signOutUser(credentialManager, scope) {
                                        subRoute = SubRoute.None
                                        activeTab = CustomerTab.HOME
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
