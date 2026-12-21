package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CartEntry
import com.example.data.model.MarketplaceSettings
import com.example.data.model.ProductItem
import com.example.data.model.WishlistEntry
import com.example.data.model.formatLkr
import com.example.ui.components.AurexPrimaryButton
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SafeProductImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.AurexGold
import com.example.ui.theme.AurexSuccess

@Composable
fun CartScreen(
    cart: List<CartEntry>,
    district: String,
    settings: MarketplaceSettings,
    onToggleSelect: (CartEntry) -> Unit,
    onUpdateQty: (CartEntry, Long) -> Unit,
    onRemove: (String) -> Unit,
    onContinueShopping: () -> Unit,
    onCheckout: (List<CartEntry>) -> Unit
) {
    val selected = cart.filter { it.selected }
    val subtotal = selected.sumOf { it.price * it.quantity }
    val origTotal = selected.sumOf { maxOf(it.originalPrice, it.price) * it.quantity }
    val savings = (origTotal - subtotal).coerceAtLeast(0.0)
    val deliveryFee = settings.calculateDeliveryFee(district, subtotal)
    val grandTotal = subtotal + deliveryFee

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Shopping Cart (${cart.size})", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onContinueShopping) {
                    Text("Shop More", color = AurexGold)
                }
            }
        }

        if (cart.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.ShoppingCart,
                title = "Your cart is empty",
                subtitle = "Explore verified sellers across Sri Lanka and add items to your bag.",
                ctaLabel = "Continue Shopping",
                onCta = onContinueShopping,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(cart, key = { it.productId }) { item ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = item.selected,
                                onCheckedChange = { onToggleSelect(item) }
                            )
                            SafeProductImage(
                                imageUrl = item.imageUrl,
                                contentDescription = item.title,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(Modifier.size(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val variant = listOf(item.selectedColor, item.selectedSize).filter { it.isNotBlank() }.joinToString(" • ")
                                if (variant.isNotBlank()) {
                                    Text(variant, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(formatLkr(item.price), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onUpdateQty(item, item.quantity - 1) },
                                            enabled = item.quantity > 1L
                                        ) {
                                            Icon(Icons.Rounded.Remove, "Decrease", modifier = Modifier.size(18.dp))
                                        }
                                        Text(item.quantity.toString(), style = MaterialTheme.typography.titleSmall)
                                        IconButton(
                                            onClick = { onUpdateQty(item, item.quantity + 1) },
                                            enabled = item.quantity < item.maxStock
                                        ) {
                                            Icon(Icons.Rounded.Add, "Increase", modifier = Modifier.size(18.dp))
                                        }
                                    }
                                    IconButton(onClick = { onRemove(item.productId) }) {
                                        Icon(Icons.Rounded.DeleteOutline, "Remove", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SummaryRow("Subtotal (${selected.sumOf { it.quantity }} items)", formatLkr(subtotal))
                    if (savings > 0) SummaryRow("Product Savings", "-${formatLkr(savings)}", highlight = true)
                    SummaryRow("Delivery ($district)", if (deliveryFee == 0.0 && subtotal > 0) "FREE" else formatLkr(deliveryFee))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text(formatLkr(grandTotal), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold))
                    }
                    Spacer(Modifier.height(6.dp))
                    AurexPrimaryButton(
                        text = "Proceed to Checkout (${selected.size})",
                        onClick = { onCheckout(selected) },
                        enabled = selected.isNotEmpty(),
                        goldStyle = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("proceed_checkout_button")
                    )
                }
            }
        }
    }
}

@Composable
fun WishlistScreen(
    wishlist: List<WishlistEntry>,
    products: List<ProductItem>,
    onOpenProduct: (ProductItem) -> Unit,
    onMoveToCart: (ProductItem) -> Unit,
    onRemove: (ProductItem) -> Unit,
    onBrowse: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Text(
                "Saved Wishlist (${wishlist.size})",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            )
        }
        if (wishlist.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.FavoriteBorder,
                title = "No saved favourites yet",
                subtitle = "Tap the heart icon on any product to save it here for later.",
                ctaLabel = "Discover Products",
                onCta = onBrowse,
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(wishlist, key = { it.productId }) { entry ->
                    val product = products.find { it.productId == entry.productId }
                    val available = product != null && product.stock > 0L
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = product != null) { product?.let(onOpenProduct) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SafeProductImage(
                                imageUrl = entry.imageUrl,
                                contentDescription = entry.title,
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.brand.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(entry.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(formatLkr(entry.price), style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    if (entry.originalPrice > entry.price) {
                                        Text(
                                            formatLkr(entry.originalPrice),
                                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                StatusPill(
                                    label = if (available) "In Stock" else "Unavailable",
                                    color = if (available) AurexSuccess else MaterialTheme.colorScheme.error
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                IconButton(
                                    onClick = { product?.let(onMoveToCart) },
                                    enabled = available
                                ) {
                                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = "Move to cart", tint = if (available) AurexGold else MaterialTheme.colorScheme.outline)
                                }
                                IconButton(
                                    onClick = {
                                        onRemove(
                                            product ?: ProductItem(productId = entry.productId, title = entry.title)
                                        )
                                    }
                                ) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SummaryRow(label: String, value: String, highlight: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (highlight) AurexSuccess else MaterialTheme.colorScheme.onSurface
        )
    }
}
