package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppNotification
import com.example.data.model.DeliveryAddress
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.SellerProfile
import com.example.data.model.UserProfile
import com.example.data.model.formatLkr
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColorFor
import com.example.ui.theme.AurexBlack
import com.example.ui.theme.AurexError
import com.example.ui.theme.AurexGold
import com.example.ui.theme.AurexSuccess

@Composable
fun OrdersScreen(
    orders: List<OrderRecord>,
    onCancelOrder: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedOrder by remember { mutableStateOf<OrderRecord?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (selectedOrder != null) selectedOrder = null else onBack() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                }
                Text(
                    if (selectedOrder == null) "My Orders (${orders.size})" else "Order Details",
                    style = MaterialTheme.typography.headlineSmall
                )
            }
        }

        val current = selectedOrder
        if (current != null) {
            OrderDetailTracking(order = current, onCancel = {
                onCancelOrder(current.orderId)
                selectedOrder = null
            })
        } else if (orders.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.ReceiptLong,
                title = "No orders yet",
                subtitle = "Orders you place through demo checkout will appear here with tracking timelines.",
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(orders, key = { it.orderId }) { order ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedOrder = order }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("#${order.orderId.take(10).uppercase()}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                StatusPill(order.orderStatusEnum().label, statusColorFor(order.orderStatus))
                            }
                            Text("${order.items.size} item(s) • ${order.paymentMethodEnum().label}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                StatusPill(order.paymentStatusEnum().label, statusColorFor(order.paymentStatus))
                                Text(formatLkr(order.total), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderDetailTracking(order: OrderRecord, onCancel: () -> Unit) {
    val steps = listOf(
        OrderStatus.PENDING,
        OrderStatus.CONFIRMED,
        OrderStatus.PROCESSING,
        OrderStatus.SHIPPED,
        OrderStatus.OUT_FOR_DELIVERY,
        OrderStatus.DELIVERED
    )
    val currentStep = order.orderStatusEnum().step

    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Order #${order.orderId.take(10).uppercase()}", style = MaterialTheme.typography.titleMedium)
                        StatusPill(order.orderStatusEnum().label, statusColorFor(order.orderStatus))
                    }
                    Text("DEMO RECORD • ${order.trackingNotes}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    SummaryRow("Subtotal", formatLkr(order.subtotal))
                    SummaryRow("Delivery Fee", formatLkr(order.deliveryFee))
                    if (order.discount > 0) SummaryRow("Discount", "-${formatLkr(order.discount)}", highlight = true)
                    SummaryRow("Total", formatLkr(order.total), highlight = true)
                    SummaryRow("Payment", "${order.paymentMethodEnum().label} (${order.paymentStatusEnum().label})")
                }
            }
        }
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Order Tracking Timeline", style = MaterialTheme.typography.titleMedium)
                    if (currentStep < 0) {
                        StatusPill(order.orderStatusEnum().label, AurexError)
                    } else {
                        steps.forEach { st ->
                            val reached = st.step <= currentStep
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(if (reached) AurexGold else MaterialTheme.colorScheme.outline)
                                )
                                Text(
                                    st.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (st.step == currentStep) FontWeight.Bold else FontWeight.Normal
                                    ),
                                    color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        if (order.orderStatusEnum() in listOf(OrderStatus.PENDING, OrderStatus.CONFIRMED)) {
            item {
                OutlinedButton(
                    onClick = onCancel,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Cancel Order", color = AurexError)
                }
            }
        }
    }
}

@Composable
fun NotificationsScreen(
    notifications: List<AppNotification>,
    onMarkRead: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Text("Notifications", style = MaterialTheme.typography.headlineSmall)
            }
        }
        if (notifications.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Notifications,
                title = "All caught up",
                subtitle = "Order updates, seller approvals, and marketplace alerts will appear here.",
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(notifications, key = { it.notificationId }) { n ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (n.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth().clickable { onMarkRead(n.notificationId) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(n.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                if (!n.read) StatusPill("NEW", AurexGold)
                            }
                            Text(n.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AccountScreen(
    userProfile: UserProfile?,
    authEmail: String?,
    authName: String?,
    sellerProfile: SellerProfile?,
    isAdmin: Boolean,
    addresses: List<DeliveryAddress>,
    darkMode: Boolean,
    language: String,
    orderCount: Int,
    wishlistCount: Int,
    onUpdateProfile: (String, String, String) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onOpenOrders: () -> Unit,
    onOpenWishlist: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSellerHub: () -> Unit,
    onOpenAdminDashboard: () -> Unit,
    onSignOut: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showAddressesDialog by remember { mutableStateOf(false) }
    var showInfoModal by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showLangDialog by remember { mutableStateOf(false) }

    val displayName = userProfile?.fullName?.ifBlank { authName.orEmpty() } ?: authName ?: "AUREX Member"
    val displayEmail = userProfile?.email?.ifBlank { authEmail.orEmpty() } ?: authEmail.orEmpty()

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Surface(color = AurexBlack, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Box(
                            modifier = Modifier.size(60.dp).clip(CircleShape).background(AurexGold),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                displayName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = AurexBlack
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(displayName, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.surface)
                            Text(displayEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f))
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(userProfile?.role ?: "CUSTOMER", AurexGold)
                                if (isAdmin) StatusPill("ADMIN", AurexSuccess)
                            }
                        }
                        IconButton(onClick = { showEditDialog = true }) {
                            Icon(Icons.Rounded.Edit, "Edit profile", tint = AurexGold)
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatBadge("Orders", orderCount.toString(), Modifier.weight(1f), onOpenOrders)
                        StatBadge("Wishlist", wishlistCount.toString(), Modifier.weight(1f), onOpenWishlist)
                        StatBadge("District", userProfile?.district ?: "Colombo", Modifier.weight(1f)) { showEditDialog = true }
                    }
                }
            }
        }

        // Role Portals
        item {
            Spacer(Modifier.height(12.dp))
            Column(modifier = Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, AurexGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenSellerHub).testTag("open_seller_hub")
                ) {
                    Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Storefront, null, tint = AurexGold, modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (sellerProfile != null) "Seller Dashboard" else "Become a Seller", style = MaterialTheme.typography.titleMedium)
                            Text(
                                sellerProfile?.let { "${it.shopName} • ${it.approvalStatus}" } ?: "Open your shop on AUREX MARKET",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null)
                    }
                }

                if (isAdmin) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AurexBlack,
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAdminDashboard).testTag("open_admin_dashboard")
                    ) {
                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AdminPanelSettings, null, tint = AurexGold, modifier = Modifier.size(28.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Admin Control Center", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.surface)
                                Text("Approve sellers, moderate catalog, coupons & analytics", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                            }
                            Icon(Icons.Rounded.ChevronRight, null, tint = AurexGold)
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(14.dp))
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.padding(horizontal = 16.dp)) {
                Column {
                    AccountMenuRow(Icons.Rounded.ReceiptLong, "My Orders", "View history & live tracking", onOpenOrders)
                    HorizontalDivider()
                    AccountMenuRow(Icons.Rounded.Favorite, "My Wishlist", "$wishlistCount saved products", onOpenWishlist)
                    HorizontalDivider()
                    AccountMenuRow(Icons.Rounded.LocationOn, "Saved Addresses", "${addresses.size} Sri Lankan addresses") { showAddressesDialog = true }
                    HorizontalDivider()
                    AccountMenuRow(Icons.Rounded.Notifications, "Notifications", "Order & marketplace updates", onOpenNotifications)
                }
            }
        }

        item {
            Spacer(Modifier.height(14.dp))
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.padding(horizontal = 16.dp)) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.DarkMode, null, tint = AurexGold)
                            Text("Dark Theme", style = MaterialTheme.typography.titleSmall)
                        }
                        Switch(checked = darkMode, onCheckedChange = onToggleDarkMode)
                    }
                    HorizontalDivider()
                    AccountMenuRow(
                        Icons.Rounded.Language,
                        "Language Architecture",
                        when (language) { "si" -> "සිංහල (Sinhala ready)"; "ta" -> "தமிழ் (Tamil ready)"; else -> "English (Default)" }
                    ) { showLangDialog = true }
                }
            }
        }

        item {
            Spacer(Modifier.height(14.dp))
            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.padding(horizontal = 16.dp)) {
                Column {
                    AccountMenuRow(Icons.Rounded.HelpOutline, "Help & Support", "support@aurexmarket.lk (POC)") {
                        showInfoModal = "Help & Support" to "Need assistance with an order, seller application, or demo payment?\n\nContact our Sri Lanka support desk (POC):\nEmail: support@aurexmarket.lk\nHours: Mon–Sat, 9:00 AM – 6:00 PM IST"
                    }
                    HorizontalDivider()
                    AccountMenuRow(Icons.Rounded.Info, "About AUREX MARKET", "Version 1.0.0 • Sri Lanka") {
                        showInfoModal = "About AUREX MARKET" to "Shop Everything. Discover More.\n\nAUREX MARKET is a multi-vendor e-commerce marketplace POC built for Sri Lanka with LKR pricing, 25-district coverage, role-based access control, Firebase Firestore backend, and simulated DEMO checkout."
                    }
                    HorizontalDivider()
                    AccountMenuRow(Icons.Rounded.PrivacyTip, "Privacy Policy", "Zero real payment data stored") {
                        showInfoModal = "Privacy Policy" to "AUREX MARKET protects user profiles, carts, wishlists, and orders using strict Firestore security rules. Real card numbers, CVVs, or banking credentials are never requested or stored."
                    }
                    HorizontalDivider()
                    AccountMenuRow(Icons.Rounded.Description, "Terms & Conditions", "Marketplace demo guidelines") {
                        showInfoModal = "Terms & Conditions" to "All transactions inside this POC are clearly labeled DEMO. Sellers require administrator approval before publishing public listings."
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(16.dp))
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(52.dp).testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = AurexError)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = AurexError, style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(displayName) }
        var phone by remember { mutableStateOf(userProfile?.phone.orEmpty()) }
        var district by remember { mutableStateOf(userProfile?.district ?: "Colombo") }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Full Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(phone, { phone = it }, label = { Text("Phone Number") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(district, { district = it }, label = { Text("District") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(onClick = { onUpdateProfile(name, phone, district); showEditDialog = false }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showEditDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddressesDialog) {
        AlertDialog(
            onDismissRequest = { showAddressesDialog = false },
            title = { Text("Saved Addresses") },
            text = {
                if (addresses.isEmpty()) Text("No saved addresses yet. Add one during checkout.")
                else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    addresses.forEach { a ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(a.fullName, style = MaterialTheme.typography.titleSmall)
                                Text(a.formatted(), style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { onDeleteAddress(a.addressId) }) {
                                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = AurexError)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showAddressesDialog = false }) { Text("Close") } }
        )
    }

    if (showLangDialog) {
        AlertDialog(
            onDismissRequest = { showLangDialog = false },
            title = { Text("Select Language") },
            text = {
                Column {
                    listOf("en" to "English", "si" to "සිංහල (Sinhala)", "ta" to "தமிழ் (Tamil)").forEach { (code, label) ->
                        TextButton(
                            onClick = { onSelectLanguage(code); showLangDialog = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (language == code) "✓ $label" else label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLangDialog = false }) { Text("Done") } }
        )
    }

    showInfoModal?.let { (title, body) ->
        AlertDialog(
            onDismissRequest = { showInfoModal = null },
            title = { Text(title) },
            text = { Text(body, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = { TextButton(onClick = { showInfoModal = null }) { Text("Close") } }
        )
    }
}

@Composable
private fun StatBadge(label: String, value: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.12f),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = AurexGold, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun AccountMenuRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = AurexGold, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
