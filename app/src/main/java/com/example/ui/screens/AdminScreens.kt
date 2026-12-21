package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AccountStatus
import com.example.data.model.CategoryItem
import com.example.data.model.CouponRecord
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.ProductItem
import com.example.data.model.ProductStatus
import com.example.data.model.SellerApprovalStatus
import com.example.data.model.SellerProfile
import com.example.data.model.UserProfile
import com.example.data.model.formatLkr
import com.example.ui.components.AurexPrimaryButton
import com.example.ui.components.DemoNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColorFor
import com.example.ui.theme.AurexBlack
import com.example.ui.theme.AurexError
import com.example.ui.theme.AurexGold
import com.example.ui.theme.AurexSuccess

@Composable
fun AdminDashboardScreen(
    users: List<UserProfile>,
    sellers: List<SellerProfile>,
    products: List<ProductItem>,
    categories: List<CategoryItem>,
    orders: List<OrderRecord>,
    coupons: List<CouponRecord>,
    onSeedDatabase: () -> Unit,
    onSetUserStatus: (String, AccountStatus) -> Unit,
    onSetSellerStatus: (String, SellerApprovalStatus) -> Unit,
    onSetProductStatus: (String, ProductStatus) -> Unit,
    onSaveCategory: (CategoryItem) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onSaveCoupon: (CouponRecord) -> Unit,
    onToggleCoupon: (String, Boolean) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val tabs = listOf("Overview", "Sellers", "Customers", "Products", "Categories", "Orders", "Coupons")
    var selectedTab by remember { mutableIntStateOf(0) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showCouponDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = AurexBlack) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = AurexGold)
                    }
                    Column {
                        Text("Admin Control Center", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.surface)
                        Text("Role-verified Firebase management", style = MaterialTheme.typography.labelSmall, color = AurexGold)
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tabs.indices.toList()) { i ->
                        FilterChip(
                            selected = selectedTab == i,
                            onClick = { selectedTab = i },
                            label = { Text(tabs[i]) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AurexGold,
                                selectedLabelColor = AurexBlack,
                                labelColor = MaterialTheme.colorScheme.surface
                            )
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            0 -> {
                val pendingSellers = sellers.count { it.statusEnum() == SellerApprovalStatus.PENDING }
                val totalSales = orders.sumOf { it.total }
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item { DemoNoticeBanner("All figures reflect live Firestore records and DEMO transactions.") }
                    item {
                        AurexPrimaryButton(
                            text = "Seed Demo Marketplace Data (11 Cats, 32 Products, 5 Sellers)",
                            onClick = onSeedDatabase,
                            goldStyle = true,
                            modifier = Modifier.fillMaxWidth().testTag("admin_seed_button")
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile("Customers", users.size.toString(), Modifier.weight(1f))
                            KpiTile("Sellers", sellers.size.toString(), Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile("Pending Sellers", pendingSellers.toString(), Modifier.weight(1f))
                            KpiTile("Products", products.size.toString(), Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            KpiTile("Orders", orders.size.toString(), Modifier.weight(1f))
                            KpiTile("Demo Sales", formatLkr(totalSales), Modifier.weight(1f))
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Category Product Distribution", style = MaterialTheme.typography.titleMedium)
                                val counts = categories.take(6).map { cat ->
                                    products.count { it.categoryId == cat.categoryId }.toFloat().coerceAtLeast(1f)
                                }
                                MiniBarChart(counts, Modifier.fillMaxWidth().height(130.dp))
                                Text(categories.take(6).joinToString(" • ") { it.name.substringBefore(" ") }, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            1 -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(sellers, key = { it.sellerId }) { s ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(s.shopName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    StatusPill(s.approvalStatus, statusColorFor(s.approvalStatus))
                                }
                                Text("${s.district} • ${s.email} • ${s.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onSetSellerStatus(s.sellerId, SellerApprovalStatus.APPROVED) },
                                        colors = ButtonDefaults.buttonColors(containerColor = AurexSuccess)
                                    ) { Text("Approve") }
                                    OutlinedButton(onClick = { onSetSellerStatus(s.sellerId, SellerApprovalStatus.REJECTED) }) {
                                        Text("Reject", color = AurexError)
                                    }
                                    OutlinedButton(onClick = { onSetSellerStatus(s.sellerId, SellerApprovalStatus.SUSPENDED) }) {
                                        Text("Suspend")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(users, key = { it.docId.ifBlank { it.uid } }) { u ->
                        val active = u.activeAccount()
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.fullName, style = MaterialTheme.typography.titleSmall)
                                    Text("${u.email} • ${u.role}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    StatusPill(u.accountStatus, statusColorFor(u.accountStatus))
                                }
                                OutlinedButton(onClick = {
                                    onSetUserStatus(u.uid.ifBlank { u.docId }, if (active) AccountStatus.SUSPENDED else AccountStatus.ACTIVE)
                                }) {
                                    Text(if (active) "Suspend" else "Reactivate", color = if (active) AurexError else AurexSuccess)
                                }
                            }
                        }
                    }
                }
            }
            3 -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(products, key = { it.productId }) { p ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text(p.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                    StatusPill(p.status, statusColorFor(p.status))
                                }
                                Text("${p.sellerName} • ${formatLkr(p.price)} • Stock ${p.stock}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onSetProductStatus(p.productId, ProductStatus.ACTIVE) }) { Text("Approve") }
                                    OutlinedButton(onClick = { onSetProductStatus(p.productId, ProductStatus.INACTIVE) }) { Text("Hide") }
                                    OutlinedButton(onClick = { onSetProductStatus(p.productId, ProductStatus.REJECTED) }) { Text("Reject", color = AurexError) }
                                }
                            }
                        }
                    }
                }
            }
            4 -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        AurexPrimaryButton("Add New Category", onClick = { showCategoryDialog = true }, goldStyle = true, modifier = Modifier.fillMaxWidth())
                    }
                    items(categories, key = { it.categoryId }) { cat ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cat.name, style = MaterialTheme.typography.titleSmall)
                                    Text("${cat.subcategories.size} subcategories", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                IconButton(onClick = { onDeleteCategory(cat.categoryId) }) {
                                    Icon(Icons.Rounded.DeleteOutline, "Delete category", tint = AurexError)
                                }
                            }
                        }
                    }
                }
            }
            5 -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(orders, key = { it.orderId }) { order ->
                        val st = order.orderStatusEnum()
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("#${order.orderId.take(10).uppercase()} • ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                                    StatusPill(st.label, statusColorFor(st.name))
                                }
                                Text("${formatLkr(order.total)} • ${order.paymentStatusEnum().label}", style = MaterialTheme.typography.bodySmall)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(listOf(OrderStatus.CONFIRMED, OrderStatus.PROCESSING, OrderStatus.SHIPPED, OrderStatus.DELIVERED, OrderStatus.REFUNDED)) { next ->
                                        FilterChip(
                                            selected = st == next,
                                            onClick = { onUpdateOrderStatus(order.orderId, next, "Admin updated status to ${next.label}") },
                                            label = { Text(next.label) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            6 -> {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        AurexPrimaryButton("Create Promo Coupon", onClick = { showCouponDialog = true }, goldStyle = true, modifier = Modifier.fillMaxWidth())
                    }
                    items(coupons, key = { it.couponId }) { c ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${c.code} — ${c.discountPercent}% OFF", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text("Min ${formatLkr(c.minOrderValue)} • ${c.description}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Switch(checked = c.active, onCheckedChange = { onToggleCoupon(c.couponId, it) })
                                    IconButton(onClick = { onDeleteCoupon(c.couponId) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = AurexError)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCategoryDialog) {
        var name by remember { mutableStateOf("") }
        var subs by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCategoryDialog = false },
            title = { Text("Add Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(name, { name = it }, label = { Text("Category Name") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(subs, { subs = it }, label = { Text("Subcategories (comma-separated)") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCategory(
                            CategoryItem(
                                name = name.trim(),
                                iconName = "category",
                                subcategories = subs.split(",").map { it.trim() }.filter { it.isNotBlank() },
                                sortOrder = (categories.size + 1).toLong()
                            )
                        )
                        showCategoryDialog = false
                    },
                    enabled = name.trim().length >= 2
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showCategoryDialog = false }) { Text("Cancel") } }
        )
    }

    if (showCouponDialog) {
        var code by remember { mutableStateOf("") }
        var percent by remember { mutableStateOf("10") }
        var minOrder by remember { mutableStateOf("5000") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCouponDialog = false },
            title = { Text("Create Coupon") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(code, { code = it.uppercase() }, label = { Text("Coupon Code") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(percent, { percent = it }, label = { Text("Discount % (1–90)") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(minOrder, { minOrder = it }, label = { Text("Min Order LKR") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(desc, { desc = it }, label = { Text("Description") }, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCoupon(
                            CouponRecord(
                                code = code.trim().uppercase(),
                                description = desc.trim(),
                                discountPercent = (percent.toLongOrNull() ?: 10L).coerceIn(1L, 90L),
                                minOrderValue = (minOrder.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0),
                                active = true
                            )
                        )
                        showCouponDialog = false
                    },
                    enabled = code.trim().length >= 3
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showCouponDialog = false }) { Text("Cancel") } }
        )
    }
}
