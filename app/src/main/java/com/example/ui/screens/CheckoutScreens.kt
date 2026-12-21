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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.CartEntry
import com.example.data.model.CouponRecord
import com.example.data.model.DeliveryAddress
import com.example.data.model.MarketplaceSettings
import com.example.data.model.OrderRecord
import com.example.data.model.PaymentMethod
import com.example.data.model.SRI_LANKA_DISTRICTS
import com.example.data.model.TransactionRecord
import com.example.data.model.formatLkr
import com.example.data.model.isValidSriLankanPhone
import com.example.ui.components.AurexPrimaryButton
import com.example.ui.components.DemoNoticeBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.AurexBlack
import com.example.ui.theme.AurexError
import com.example.ui.theme.AurexGold
import com.example.ui.theme.AurexSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun CheckoutScreen(
    items: List<CartEntry>,
    savedAddresses: List<DeliveryAddress>,
    coupons: List<CouponRecord>,
    settings: MarketplaceSettings,
    defaultDistrict: String,
    defaultName: String,
    defaultPhone: String,
    onSaveAddress: (DeliveryAddress) -> Unit,
    onPlaceOrder: (
        address: DeliveryAddress,
        subtotal: Double,
        deliveryFee: Double,
        discount: Double,
        total: Double,
        couponCode: String,
        method: PaymentMethod,
        simulateSuccess: Boolean,
        onResult: (Result<Pair<OrderRecord, TransactionRecord>>) -> Unit
    ) -> Unit,
    onDoneToOrders: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) } // 0: Address, 1: Summary, 2: Payment, 3: Processing, 4: Receipt
    var fullName by remember { mutableStateOf(savedAddresses.firstOrNull()?.fullName ?: defaultName) }
    var phone by remember { mutableStateOf(savedAddresses.firstOrNull()?.phone ?: defaultPhone) }
    var houseNumber by remember { mutableStateOf(savedAddresses.firstOrNull()?.houseNumber.orEmpty()) }
    var street by remember { mutableStateOf(savedAddresses.firstOrNull()?.street.orEmpty()) }
    var city by remember { mutableStateOf(savedAddresses.firstOrNull()?.city.orEmpty()) }
    var district by remember { mutableStateOf(savedAddresses.firstOrNull()?.district ?: defaultDistrict) }
    var postalCode by remember { mutableStateOf(savedAddresses.firstOrNull()?.postalCode.orEmpty()) }
    var instructions by remember { mutableStateOf(savedAddresses.firstOrNull()?.instructions.orEmpty()) }
    var districtMenu by remember { mutableStateOf(false) }
    var addressError by remember { mutableStateOf<String?>(null) }

    var couponInput by remember { mutableStateOf("") }
    var appliedCoupon by remember { mutableStateOf<CouponRecord?>(null) }
    var couponError by remember { mutableStateOf<String?>(null) }

    var paymentMethod by remember { mutableStateOf(PaymentMethod.DEMO_CARD) }
    var completedOrder by remember { mutableStateOf<OrderRecord?>(null) }
    var completedTx by remember { mutableStateOf<TransactionRecord?>(null) }
    var failureMessage by remember { mutableStateOf<String?>(null) }

    val subtotal = items.sumOf { it.price * it.quantity }
    val deliveryFee = settings.calculateDeliveryFee(district, subtotal)
    val discount = appliedCoupon?.let { (subtotal * it.discountPercent) / 100.0 } ?: 0.0
    val total = (subtotal + deliveryFee - discount).coerceAtLeast(0.0)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (step < 3) {
                        IconButton(onClick = { if (step == 0) onBack() else step-- }) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back")
                        }
                    } else {
                        Spacer(Modifier.size(48.dp))
                    }
                    Text(
                        when (step) {
                            0 -> "Delivery Address"
                            1 -> "Order Summary"
                            2 -> "Demo Payment"
                            3 -> "Processing…"
                            else -> "Order Confirmation"
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
                if (step < 3) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Address", "Summary", "Payment").forEachIndexed { idx, label ->
                            val active = idx <= step
                            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (active) AurexGold else MaterialTheme.colorScheme.outline)
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(label, style = MaterialTheme.typography.labelSmall, color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        when (step) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (savedAddresses.isNotEmpty()) {
                        item {
                            Text("Saved Addresses", style = MaterialTheme.typography.titleSmall)
                        }
                        items(savedAddresses, key = { it.addressId }) { addr ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        fullName = addr.fullName
                                        phone = addr.phone
                                        houseNumber = addr.houseNumber
                                        street = addr.street
                                        city = addr.city
                                        district = addr.district
                                        postalCode = addr.postalCode
                                        instructions = addr.instructions
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text("${addr.fullName} • ${addr.phone}", style = MaterialTheme.typography.titleSmall)
                                    Text(addr.formatted(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(fullName, { fullName = it }, label = { Text("Full Name *") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(phone, { phone = it }, label = { Text("Sri Lankan Phone (e.g. 0771234567) *") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(houseNumber, { houseNumber = it }, label = { Text("House No *") }, modifier = Modifier.weight(0.4f))
                            OutlinedTextField(postalCode, { postalCode = it }, label = { Text("Postal Code *") }, modifier = Modifier.weight(0.6f))
                        }
                    }
                    item {
                        OutlinedTextField(street, { street = it }, label = { Text("Street *") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        OutlinedTextField(city, { city = it }, label = { Text("City *") }, modifier = Modifier.fillMaxWidth())
                    }
                    item {
                        Box {
                            OutlinedTextField(
                                value = district,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("District (All 25 Sri Lankan Districts) *") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { districtMenu = true }
                            )
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clickable { districtMenu = true }
                            )
                            DropdownMenu(expanded = districtMenu, onDismissRequest = { districtMenu = false }) {
                                SRI_LANKA_DISTRICTS.forEach { d ->
                                    DropdownMenuItem(text = { Text(d) }, onClick = { district = d; districtMenu = false })
                                }
                            }
                        }
                    }
                    item {
                        OutlinedTextField(instructions, { instructions = it }, label = { Text("Delivery Instructions (Optional)") }, modifier = Modifier.fillMaxWidth())
                    }
                    if (addressError != null) {
                        item {
                            Text(addressError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    item {
                        AurexPrimaryButton(
                            text = "Continue to Summary",
                            onClick = {
                                addressError = when {
                                    fullName.trim().length < 2 -> "Enter your full name"
                                    !isValidSriLankanPhone(phone) -> "Enter a valid Sri Lankan phone number"
                                    houseNumber.isBlank() || street.trim().length < 2 || city.trim().length < 2 -> "Complete your street and city address"
                                    postalCode.trim().length < 3 -> "Enter a valid postal code"
                                    else -> null
                                }
                                if (addressError == null) {
                                    val addr = DeliveryAddress(
                                        fullName = fullName.trim(),
                                        phone = phone.trim(),
                                        houseNumber = houseNumber.trim(),
                                        street = street.trim(),
                                        city = city.trim(),
                                        district = district,
                                        postalCode = postalCode.trim(),
                                        instructions = instructions.trim()
                                    )
                                    if (savedAddresses.none { it.street.equals(addr.street, true) && it.houseNumber == addr.houseNumber }) {
                                        onSaveAddress(addr)
                                    }
                                    step = 1
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            1 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("Deliver To", style = MaterialTheme.typography.labelMedium, color = AurexGold)
                                Text("$fullName • $phone", style = MaterialTheme.typography.titleSmall)
                                Text("$houseNumber, $street, $city, $district $postalCode", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    items(items, key = { it.productId }) { item ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                                    Text("Qty: ${item.quantity} • ${item.sellerName}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(formatLkr(item.price * item.quantity), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Coupon Code", style = MaterialTheme.typography.titleSmall)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = couponInput,
                                        onValueChange = { couponInput = it.uppercase() },
                                        placeholder = { Text("e.g. AUREX10") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Button(
                                        onClick = {
                                            val match = coupons.find { it.code.equals(couponInput.trim(), true) && it.active && !it.expired() }
                                            when {
                                                match == null -> { couponError = "Invalid or expired coupon"; appliedCoupon = null }
                                                subtotal < match.minOrderValue -> { couponError = "Minimum order ${formatLkr(match.minOrderValue)} required"; appliedCoupon = null }
                                                else -> { appliedCoupon = match; couponError = null }
                                            }
                                        },
                                        modifier = Modifier.height(52.dp)
                                    ) { Text("Apply") }
                                }
                                if (couponError != null) Text(couponError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                                if (appliedCoupon != null) {
                                    Text("Applied ${appliedCoupon!!.code}: ${appliedCoupon!!.discountPercent}% off", color = AurexSuccess, style = MaterialTheme.typography.bodySmall)
                                }
                                Text("Available demo codes: ${coupons.take(3).joinToString { it.code }}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    item {
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                SummaryRow("Subtotal", formatLkr(subtotal))
                                SummaryRow("Delivery Fee ($district)", if (deliveryFee == 0.0) "FREE" else formatLkr(deliveryFee))
                                if (discount > 0) SummaryRow("Coupon Discount", "-${formatLkr(discount)}", highlight = true)
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Final Total", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                                    Text(formatLkr(total), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                        }
                    }
                    item {
                        AurexPrimaryButton(
                            text = "Select Payment Method",
                            onClick = { step = 2 },
                            goldStyle = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            2 -> {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    item { DemoNoticeBanner() }
                    item {
                        Text("Choose Payment Option", style = MaterialTheme.typography.titleMedium)
                    }
                    items(PaymentMethod.entries) { method ->
                        val selected = paymentMethod == method
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (selected) 2.dp else 0.5.dp, if (selected) AurexGold else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { paymentMethod = method }
                                .testTag("payment_${method.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(selected = selected, onClick = { paymentMethod = method })
                                Icon(
                                    when (method) {
                                        PaymentMethod.DEMO_CARD -> Icons.Rounded.CreditCard
                                        PaymentMethod.DEMO_WALLET -> Icons.Rounded.AccountBalanceWallet
                                        PaymentMethod.COD -> Icons.Rounded.LocalShipping
                                    },
                                    null,
                                    tint = AurexGold
                                )
                                Column {
                                    Text(method.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        when (method) {
                                            PaymentMethod.DEMO_CARD -> "Simulated card authorization (no card data collected)"
                                            PaymentMethod.DEMO_WALLET -> "Simulated instant digital wallet payment"
                                            PaymentMethod.COD -> "Pay in LKR upon delivery across Sri Lanka"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(8.dp))
                        val addressObj = DeliveryAddress(
                            fullName = fullName.trim(),
                            phone = phone.trim(),
                            houseNumber = houseNumber.trim(),
                            street = street.trim(),
                            city = city.trim(),
                            district = district,
                            postalCode = postalCode.trim(),
                            instructions = instructions.trim()
                        )
                        AurexPrimaryButton(
                            text = if (paymentMethod == PaymentMethod.COD) "Place Order • ${formatLkr(total)}"
                            else "Simulate Successful Payment • ${formatLkr(total)}",
                            onClick = {
                                step = 3
                                failureMessage = null
                                scope.launch {
                                    delay(900)
                                    onPlaceOrder(
                                        addressObj, subtotal, deliveryFee, discount, total,
                                        appliedCoupon?.code.orEmpty(), paymentMethod, true
                                    ) { res ->
                                        res.onSuccess { (o, t) ->
                                            completedOrder = o
                                            completedTx = t
                                            step = 4
                                        }.onFailure { err ->
                                            failureMessage = err.message ?: "Could not save order"
                                            step = 4
                                        }
                                    }
                                }
                            },
                            goldStyle = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("simulate_payment_success")
                        )
                        if (paymentMethod != PaymentMethod.COD) {
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    step = 3
                                    failureMessage = null
                                    scope.launch {
                                        delay(900)
                                        onPlaceOrder(
                                            addressObj, subtotal, deliveryFee, discount, total,
                                            appliedCoupon?.code.orEmpty(), paymentMethod, false
                                        ) { res ->
                                            res.onSuccess { (o, t) ->
                                                completedOrder = o
                                                completedTx = t
                                                step = 4
                                            }.onFailure { err ->
                                                failureMessage = err.message
                                                step = 4
                                            }
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                            ) {
                                Text("Simulate Failed Payment (DEMO Test)", color = AurexError)
                            }
                        }
                    }
                }
            }

            3 -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        CircularProgressIndicator(color = AurexGold, strokeWidth = 3.dp, modifier = Modifier.size(56.dp))
                        Text("Processing DEMO Transaction…", style = MaterialTheme.typography.titleLarge)
                        Text("Never collecting real card credentials", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            else -> {
                val tx = completedTx
                val isFailed = failureMessage != null || tx?.status == "FAILED_DEMO"
                LazyColumn(
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.weight(1f)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background((if (isFailed) AurexError else AurexSuccess).copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                if (isFailed) Icons.Rounded.ErrorOutline else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isFailed) AurexError else AurexSuccess,
                                modifier = Modifier.size(46.dp)
                            )
                        }
                    }
                    item {
                        Text(
                            if (isFailed) "Demo Payment Failed" else "Order Confirmed!",
                            style = MaterialTheme.typography.headlineMedium,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            failureMessage ?: if (isFailed) "Simulated decline recorded. No money was charged." else "Your demo receipt and order have been saved to Firestore.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (tx != null && completedOrder != null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.ReceiptLong, null, tint = AurexGold)
                                            Text("DEMO Payment Receipt", style = MaterialTheme.typography.titleMedium)
                                        }
                                        StatusPill(tx.status, if (isFailed) AurexError else AurexSuccess)
                                    }
                                    HorizontalDivider()
                                    SummaryRow("Reference", tx.reference)
                                    SummaryRow("Order ID", completedOrder!!.orderId.take(12).uppercase())
                                    SummaryRow("Method", completedOrder!!.paymentMethodEnum().label)
                                    SummaryRow("Currency", tx.currency)
                                    SummaryRow("Amount", formatLkr(tx.amount), highlight = !isFailed)
                                }
                            }
                        }
                    }
                    item {
                        AurexPrimaryButton(
                            text = if (isFailed) "Try Again" else "Track My Orders",
                            onClick = { if (isFailed) step = 2 else onDoneToOrders() },
                            goldStyle = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
