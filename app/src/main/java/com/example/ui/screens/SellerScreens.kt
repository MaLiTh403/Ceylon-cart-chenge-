package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryItem
import com.example.data.model.OrderRecord
import com.example.data.model.OrderStatus
import com.example.data.model.ProductItem
import com.example.data.model.ProductStatus
import com.example.data.model.SRI_LANKA_DISTRICTS
import com.example.data.model.SellerApprovalStatus
import com.example.data.model.SellerProfile
import com.example.data.model.formatLkr
import com.example.data.model.isValidSriLankanPhone
import com.example.ui.components.AurexPrimaryButton
import com.example.ui.components.DemoNoticeBanner
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.components.statusColorFor
import com.example.ui.theme.AurexBlack
import com.example.ui.theme.AurexError
import com.example.ui.theme.AurexGold
import com.example.ui.theme.AurexSuccess

@Composable
fun SellerHubScreen(
    sellerProfile: SellerProfile?,
    myProducts: List<ProductItem>,
    myOrders: List<OrderRecord>,
    categories: List<CategoryItem>,
    defaultEmail: String,
    defaultName: String,
    onRegisterSeller: (String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onSaveProduct: (SellerProfile, ProductItem, () -> Unit) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus, String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    if (sellerProfile == null) {
        SellerRegistrationScreen(defaultEmail, defaultName, onRegisterSeller, onBack)
        return
    }

    var tab by remember { mutableIntStateOf(0) } // 0: Dashboard, 1: Products, 2: Orders, 3: Profile
    var editingProduct by remember { mutableStateOf<ProductItem?>(null) }
    var showProductForm by remember { mutableStateOf(false) }

    val approved = sellerProfile.statusEnum() == SellerApprovalStatus.APPROVED

    Scaffold(
        topBar = {
            Surface(color = AurexBlack) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = AurexGold)
                        }
                        Column {
                            Text(sellerProfile.shopName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.surface)
                            Text("Seller Hub • ${sellerProfile.approvalStatus}", style = MaterialTheme.typography.labelSmall, color = AurexGold)
                        }
                    }
                    StatusPill(sellerProfile.approvalStatus, statusColorFor(sellerProfile.approvalStatus), Modifier.padding(end = 12.dp))
                }
            }
        },
        floatingActionButton = {
            if (tab == 1 && approved) {
                FloatingActionButton(
                    onClick = { editingProduct = null; showProductForm = true },
                    containerColor = AurexGold,
                    contentColor = AurexBlack,
                    modifier = Modifier.testTag("seller_add_product_fab")
                ) {
                    Icon(Icons.Rounded.Add, "Add Product")
                }
            }
        },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Icon(Icons.Rounded.Storefront, null) }, label = { Text("Dashboard") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Icon(Icons.Rounded.Inventory2, null) }, label = { Text("Products") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Icon(Icons.Rounded.ReceiptLong, null) }, label = { Text("Orders") })
                NavigationBarItem(selected = tab == 3, onClick = { tab = 3 }, icon = { Icon(Icons.Rounded.Edit, null) }, label = { Text("Profile") })
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(padding)
        ) {
            if (!approved) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(modifier = Modifier.padding(14.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.HourglassTop, null, tint = AurexGold)
                        Column {
                            Text("Status: ${sellerProfile.approvalStatus}", style = MaterialTheme.typography.titleSmall)
                            Text("Your shop requires administrator approval before publishing public products.", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            when (tab) {
                0 -> {
                    val totalSales = myOrders.sumOf { it.total }
                    val pendingCount = myOrders.count { it.orderStatusEnum() in listOf(OrderStatus.PENDING, OrderStatus.CONFIRMED, OrderStatus.PROCESSING) }
                    val completedCount = myOrders.count { it.orderStatusEnum() == OrderStatus.DELIVERED }
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item { DemoNoticeBanner("Seller analytics are based on DEMO marketplace transactions.") }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiTile("Products", myProducts.size.toString(), Modifier.weight(1f))
                                KpiTile("Orders", myOrders.size.toString(), Modifier.weight(1f))
                            }
                        }
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                KpiTile("Pending", pendingCount.toString(), Modifier.weight(1f))
                                KpiTile("Completed", completedCount.toString(), Modifier.weight(1f))
                            }
                        }
                        item {
                            KpiTile("Total Demo Sales (Est. Earnings 92%)", "${formatLkr(totalSales)} • Net ${formatLkr(totalSales * 0.92)}", Modifier.fillMaxWidth())
                        }
                        item {
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text("Sales Summary (Last 6 Buckets)", style = MaterialTheme.typography.titleMedium)
                                    val chartValues = listOf(12f, 28f, 19f, 42f, 35f, (totalSales.toFloat() / 1000f).coerceAtLeast(15f))
                                    MiniBarChart(chartValues, Modifier.fillMaxWidth().height(130.dp))
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (myProducts.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Rounded.Inventory2,
                            title = "No listings yet",
                            subtitle = if (approved) "Tap + to add your first product with up to 5 images." else "Once approved by Admin, you can publish products here.",
                            ctaLabel = if (approved) "Add Product" else null,
                            onCta = if (approved) ({ editingProduct = null; showProductForm = true }) else null
                        )
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(myProducts, key = { it.productId }) { p ->
                                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(p.title, style = MaterialTheme.typography.titleSmall)
                                            Text("${formatLkr(p.price)} • Stock: ${p.stock}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Spacer(Modifier.height(4.dp))
                                            StatusPill(p.status, statusColorFor(p.status))
                                        }
                                        Row {
                                            IconButton(onClick = { editingProduct = p; showProductForm = true }) {
                                                Icon(Icons.Rounded.Edit, "Edit")
                                            }
                                            IconButton(onClick = { onDeleteProduct(p.productId) }) {
                                                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = AurexError)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                2 -> {
                    if (myOrders.isEmpty()) {
                        EmptyStateView(icon = Icons.Rounded.ReceiptLong, title = "No shop orders yet", subtitle = "Customer orders containing your products will appear here.")
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(myOrders, key = { it.orderId }) { order ->
                                val st = order.orderStatusEnum()
                                Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("#${order.orderId.take(10).uppercase()}", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                            StatusPill(st.label, statusColorFor(st.name))
                                        }
                                        Text("${order.customerName} • ${formatLkr(order.total)}", style = MaterialTheme.typography.bodySmall)
                                        val nextOptions = st.nextPermittedForSeller()
                                        if (nextOptions.isNotEmpty()) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                nextOptions.forEach { next ->
                                                    Button(onClick = { onUpdateOrderStatus(order.orderId, next, "Updated by seller to ${next.label}.") }) {
                                                        Text(next.label)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                3 -> {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(sellerProfile.shopName, style = MaterialTheme.typography.headlineSmall)
                                    Text(sellerProfile.description, style = MaterialTheme.typography.bodyMedium)
                                    SummaryRow("District", sellerProfile.district)
                                    SummaryRow("Address", sellerProfile.address)
                                    SummaryRow("Phone", sellerProfile.phone)
                                    SummaryRow("BR Number", sellerProfile.brNumber.ifBlank { "Optional / Not provided" })
                                    SummaryRow("Status", sellerProfile.approvalStatus, highlight = approved)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProductForm) {
        SellerProductDialog(
            initial = editingProduct,
            categories = categories,
            onDismiss = { showProductForm = false },
            onSave = { prod -> onSaveProduct(sellerProfile, prod) { showProductForm = false } }
        )
    }
}

@Composable
private fun SellerRegistrationScreen(
    defaultEmail: String,
    defaultName: String,
    onSubmit: (String, String, String, String, String, String, String, () -> Unit) -> Unit,
    onBack: () -> Unit
) {
    var shopName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(defaultEmail) }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var district by remember { mutableStateOf("Colombo") }
    var brNumber by remember { mutableStateOf("") }
    var districtMenu by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Row(modifier = Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
                Text("Register as a Seller", style = MaterialTheme.typography.headlineSmall)
            }
        }
        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("Owner: $defaultName • Applications require admin approval before products go live.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item { OutlinedTextField(shopName, { shopName = it }, label = { Text("Shop Name *") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(description, { description = it }, label = { Text("Business Description *") }, minLines = 3, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(email, { email = it }, label = { Text("Business Email *") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(phone, { phone = it }, label = { Text("Sri Lankan Phone *") }, modifier = Modifier.fillMaxWidth()) }
            item { OutlinedTextField(address, { address = it }, label = { Text("Shop Address *") }, modifier = Modifier.fillMaxWidth()) }
            item {
                Box {
                    OutlinedTextField(district, {}, readOnly = true, label = { Text("District *") }, modifier = Modifier.fillMaxWidth())
                    Box(modifier = Modifier.matchParentSize().clickable { districtMenu = true })
                    DropdownMenu(districtMenu, { districtMenu = false }) {
                        SRI_LANKA_DISTRICTS.forEach { d -> DropdownMenuItem(text = { Text(d) }, onClick = { district = d; districtMenu = false }) }
                    }
                }
            }
            item { OutlinedTextField(brNumber, { brNumber = it }, label = { Text("Business Registration No. (Optional POC)") }, modifier = Modifier.fillMaxWidth()) }
            if (error != null) item { Text(error.orEmpty(), color = AurexError, style = MaterialTheme.typography.bodySmall) }
            item {
                AurexPrimaryButton(
                    text = "Submit Seller Application",
                    onClick = {
                        error = when {
                            shopName.trim().length < 2 -> "Enter a valid shop name"
                            description.trim().length < 5 -> "Describe your shop briefly"
                            !isValidSriLankanPhone(phone) -> "Enter a valid Sri Lankan phone number"
                            address.trim().length < 3 -> "Enter your shop address"
                            else -> null
                        }
                        if (error == null) {
                            onSubmit(shopName, description, email, phone, address, district, brNumber) {}
                        }
                    },
                    goldStyle = true,
                    modifier = Modifier.fillMaxWidth().testTag("submit_seller_app")
                )
            }
        }
    }
}

@Composable
private fun SellerProductDialog(
    initial: ProductItem?,
    categories: List<CategoryItem>,
    onDismiss: () -> Unit,
    onSave: (ProductItem) -> Unit
) {
    var title by remember { mutableStateOf(initial?.title.orEmpty()) }
    var brand by remember { mutableStateOf(initial?.brand.orEmpty()) }
    var sku by remember { mutableStateOf(initial?.sku.orEmpty()) }
    var price by remember { mutableStateOf(initial?.price?.takeIf { it > 0 }?.toString().orEmpty()) }
    var originalPrice by remember { mutableStateOf(initial?.originalPrice?.takeIf { it > 0 }?.toString().orEmpty()) }
    var stock by remember { mutableStateOf(initial?.stock?.toString() ?: "10") }
    var desc by remember { mutableStateOf(initial?.description.orEmpty()) }
    var imageUrl by remember { mutableStateOf(initial?.images?.joinToString("\n").orEmpty()) }
    var categoryId by remember { mutableStateOf(initial?.categoryId ?: categories.firstOrNull()?.categoryId ?: "electronics") }
    var active by remember { mutableStateOf(initial?.status != ProductStatus.INACTIVE.name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Create Product" else "Edit Product") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(380.dp)) {
                item { OutlinedTextField(title, { title = it }, label = { Text("Title *") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(brand, { brand = it }, label = { Text("Brand *") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(sku, { sku = it }, label = { Text("SKU") }, modifier = Modifier.fillMaxWidth()) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(price, { price = it }, label = { Text("Price LKR *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                        OutlinedTextField(originalPrice, { originalPrice = it }, label = { Text("Original") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    }
                }
                item { OutlinedTextField(stock, { stock = it }, label = { Text("Stock Qty *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(categoryId, { categoryId = it }, label = { Text("Category ID") }, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(desc, { desc = it }, label = { Text("Description *") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                item { OutlinedTextField(imageUrl, { imageUrl = it }, label = { Text("Image URLs (max 5, one per line)") }, minLines = 2, modifier = Modifier.fillMaxWidth()) }
                item {
                    TextButton(onClick = { active = !active }) {
                        Text(if (active) "Status: ACTIVE (tap to deactivate)" else "Status: INACTIVE (tap to publish)")
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val p = price.toDoubleOrNull() ?: 0.0
                    val op = (originalPrice.toDoubleOrNull() ?: p).coerceAtLeast(p)
                    val s = stock.toLongOrNull() ?: 0L
                    val imgs = imageUrl.lines().map { it.trim() }.filter { it.startsWith("http") }.take(5)
                    onSave(
                        (initial ?: ProductItem()).copy(
                            title = title.trim(),
                            brand = brand.trim().ifBlank { "Aurex" },
                            sku = sku.trim(),
                            price = p,
                            originalPrice = op,
                            stock = s,
                            categoryId = categoryId.trim().ifBlank { "electronics" },
                            description = desc.trim().ifBlank { "Marketplace listing" },
                            images = imgs,
                            status = if (active) ProductStatus.ACTIVE.name else ProductStatus.INACTIVE.name
                        )
                    )
                },
                enabled = title.trim().length >= 2 && (price.toDoubleOrNull() ?: 0.0) > 0.0
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun KpiTile(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold), color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
fun MiniBarChart(values: List<Float>, modifier: Modifier = Modifier) {
    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)
    Canvas(modifier = modifier) {
        val count = values.size.coerceAtLeast(1)
        val slotW = size.width / count
        val barW = slotW * 0.56f
        values.forEachIndexed { idx, v ->
            val ratio = (v / maxVal).coerceIn(0.05f, 1f)
            val barH = size.height * ratio
            drawRoundRect(
                color = if (idx == values.lastIndex) AurexGold else AurexBlack.copy(alpha = 0.78f),
                topLeft = Offset(idx * slotW + (slotW - barW) / 2f, size.height - barH),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(8f, 8f)
            )
        }
    }
}
