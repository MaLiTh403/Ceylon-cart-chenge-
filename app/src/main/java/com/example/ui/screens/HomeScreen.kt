package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.CategoryItem
import com.example.data.model.ProductItem
import com.example.data.model.SRI_LANKA_DISTRICTS
import com.example.data.model.SellerProfile
import com.example.ui.components.AurexWordmark
import com.example.ui.components.DemoNoticeBanner
import com.example.ui.components.ProductCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.AurexBlack
import com.example.ui.theme.AurexGold
import com.example.ui.theme.AurexWhite
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private data class HeroBanner(
    val title: String,
    val subtitle: String,
    val tag: String,
    val imageRes: Int,
    val categoryId: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    district: String,
    categories: List<CategoryItem>,
    products: List<ProductItem>,
    sellers: List<SellerProfile>,
    wishlistIds: Set<String>,
    recentlyViewedIds: List<String>,
    unreadNotificationCount: Int,
    onSelectDistrict: (String) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenCategory: (String) -> Unit,
    onOpenProduct: (ProductItem) -> Unit,
    onToggleWishlist: (ProductItem) -> Unit,
    onAddToCart: (ProductItem) -> Unit,
    onRefreshMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    var districtMenuExpanded by remember { mutableStateOf(false) }

    val banners = remember {
        listOf(
            HeroBanner("Signature Audio & Tech", "Up to 20% off curated flagships", "FLASH EVENT", R.drawable.img_banner_flagship, "electronics"),
            HeroBanner("Urban Island Style", "Minimal linen, sneakers & packs", "NEW SEASON", R.drawable.img_banner_fashion, "fashion"),
            HeroBanner("Elevated Home Living", "Sculptural lamps & kitchen craft", "AUREX HOME", R.drawable.img_banner_home, "home")
        )
    }

    val flashDeals = remember(products) { products.filter { it.flashDeal }.ifEmpty { products.take(6) } }
    val featured = remember(products) { products.filter { it.featured }.ifEmpty { products.take(6) } }
    val bestSellers = remember(products) { products.sortedByDescending { it.soldCount }.take(8) }
    val newArrivals = remember(products) { products.reversed().take(6) }
    val recentlyViewed = remember(products, recentlyViewedIds) {
        recentlyViewedIds.mapNotNull { id -> products.find { it.productId == id } }
    }
    val recommended = remember(products) { products.sortedByDescending { it.rating * 10 + it.soldCount / 50.0 }.take(6) }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            scope.launch {
                refreshing = true
                delay(650)
                refreshing = false
                onRefreshMessage()
            }
        },
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // Top Brand Bar + District Selector + Bell
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AurexWordmark(fontSize = 18)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { districtMenuExpanded = true }
                                        .testTag("location_selector")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.LocationOn, null, tint = AurexGold, modifier = Modifier.size(16.dp))
                                        Text(district, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                                DropdownMenu(
                                    expanded = districtMenuExpanded,
                                    onDismissRequest = { districtMenuExpanded = false }
                                ) {
                                    SRI_LANKA_DISTRICTS.forEach { d ->
                                        DropdownMenuItem(
                                            text = { Text(d) },
                                            onClick = {
                                                onSelectDistrict(d)
                                                districtMenuExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.testTag("notifications_button")
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotificationCount > 0) {
                                            Badge(containerColor = AurexGold, contentColor = AurexBlack) {
                                                Text(unreadNotificationCount.coerceAtMost(9).toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Notifications,
                                        contentDescription = "Notifications",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    // Search Bar CTA
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSearch)
                            .testTag("home_search_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = AurexGold)
                            Text(
                                text = stringResource(R.string.search_hint),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                color = AurexBlack,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "LKR",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = AurexGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Hero Carousel
            item {
                val pagerState = rememberPagerState(pageCount = { banners.size })
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        pageSpacing = 12.dp
                    ) { page ->
                        val b = banners[page]
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(176.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenCategory(b.categoryId) }
                                .testTag("hero_banner_$page")
                        ) {
                            Image(
                                painter = painterResource(b.imageRes),
                                contentDescription = b.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                AurexBlack.copy(alpha = 0.85f),
                                                AurexBlack.copy(alpha = 0.35f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .align(Alignment.CenterStart)
                                    .padding(20.dp)
                                    .fillMaxWidth(0.68f)
                            ) {
                                Surface(
                                    color = AurexGold,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        b.tag,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        ),
                                        color = AurexBlack,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    b.title,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = AurexWhite
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    b.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AurexWhite.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(banners.size) { i ->
                            val active = pagerState.currentPage == i
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(5.dp)
                                    .width(if (active) 20.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(if (active) AurexGold else MaterialTheme.colorScheme.outline)
                            )
                        }
                    }
                }
            }

            // Category Shortcuts
            item {
                Spacer(Modifier.height(14.dp))
                SectionHeader("Shop by Category", actionLabel = "See All", onAction = { onOpenCategory("") })
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(categories, key = { it.categoryId }) { cat ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(72.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onOpenCategory(cat.categoryId) }
                                .padding(vertical = 4.dp)
                                .testTag("cat_shortcut_${cat.categoryId}")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.size(56.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = categoryIconFor(cat.iconName),
                                        contentDescription = cat.name,
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = cat.name.substringBefore(" &").substringBefore(" "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Flash Deals
            item {
                Spacer(Modifier.height(16.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Bolt, contentDescription = null, tint = AurexGold, modifier = Modifier.size(22.dp))
                        Text("Flash Deals", style = MaterialTheme.typography.titleLarge)
                    }
                    Surface(color = AurexBlack, shape = RoundedCornerShape(8.dp)) {
                        Text(
                            "LIMITED • DEMO",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = AurexGold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(flashDeals, key = { "flash_${it.productId}" }) { product ->
                        ProductCard(
                            product = product,
                            isWishlisted = product.productId in wishlistIds,
                            onClick = { onOpenProduct(product) },
                            onToggleWishlist = { onToggleWishlist(product) },
                            onAddToCart = { onAddToCart(product) },
                            modifier = Modifier.width(172.dp)
                        )
                    }
                }
            }

            // Featured Sellers
            item {
                Spacer(Modifier.height(14.dp))
                SectionHeader("Featured Sellers", accent = true)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(sellers, key = { it.sellerId }) { seller ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.width(210.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(AurexBlack),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Storefront, null, tint = AurexGold, modifier = Modifier.size(22.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        seller.shopName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        seller.district,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.Star, null, tint = AurexGold, modifier = Modifier.size(13.dp))
                                        Text(
                                            " ${"%.1f".format(seller.rating)} • Verified",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Promo Coupon Strip
            item {
                Spacer(Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AurexBlack,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "SPECIAL OFFER",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                                color = AurexGold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Use AUREX10 for 10% off",
                                style = MaterialTheme.typography.titleMedium,
                                color = AurexWhite
                            )
                            Text(
                                "Min. order Rs. 5,000 • Free delivery over Rs. 25,000",
                                style = MaterialTheme.typography.bodySmall,
                                color = AurexWhite.copy(alpha = 0.72f)
                            )
                        }
                        Surface(
                            color = AurexGold,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                "10% OFF",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = AurexBlack,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Featured Products 2-column grid section
            item {
                Spacer(Modifier.height(16.dp))
                SectionHeader("Featured Products", accent = true, actionLabel = "Browse", onAction = onOpenSearch)
            }
            val featRows = featured.chunked(2)
            items(featRows.size) { rowIndex ->
                val pair = featRows[rowIndex]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { product ->
                        ProductCard(
                            product = product,
                            isWishlisted = product.productId in wishlistIds,
                            onClick = { onOpenProduct(product) },
                            onToggleWishlist = { onToggleWishlist(product) },
                            onAddToCart = { onAddToCart(product) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // Best Selling
            item {
                Spacer(Modifier.height(14.dp))
                SectionHeader("Best-Selling Products", accent = true)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(bestSellers, key = { "best_${it.productId}" }) { product ->
                        ProductCard(
                            product = product,
                            isWishlisted = product.productId in wishlistIds,
                            onClick = { onOpenProduct(product) },
                            onToggleWishlist = { onToggleWishlist(product) },
                            onAddToCart = { onAddToCart(product) },
                            modifier = Modifier.width(168.dp)
                        )
                    }
                }
            }

            // Recently Viewed
            if (recentlyViewed.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(14.dp))
                    SectionHeader("Recently Viewed", accent = true)
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(recentlyViewed, key = { "recent_${it.productId}" }) { product ->
                            ProductCard(
                                product = product,
                                isWishlisted = product.productId in wishlistIds,
                                onClick = { onOpenProduct(product) },
                                onToggleWishlist = { onToggleWishlist(product) },
                                onAddToCart = { onAddToCart(product) },
                                modifier = Modifier.width(160.dp)
                            )
                        }
                    }
                }
            }

            // New Arrivals
            item {
                Spacer(Modifier.height(14.dp))
                SectionHeader("New Arrivals", accent = true)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(newArrivals, key = { "new_${it.productId}" }) { product ->
                        ProductCard(
                            product = product,
                            isWishlisted = product.productId in wishlistIds,
                            onClick = { onOpenProduct(product) },
                            onToggleWishlist = { onToggleWishlist(product) },
                            onAddToCart = { onAddToCart(product) },
                            modifier = Modifier.width(168.dp)
                        )
                    }
                }
            }

            // Recommended For You
            item {
                Spacer(Modifier.height(14.dp))
                SectionHeader("Recommended For You", accent = true)
            }
            val recRows = recommended.chunked(2)
            items(recRows.size) { rowIndex ->
                val pair = recRows[rowIndex]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { product ->
                        ProductCard(
                            product = product,
                            isWishlisted = product.productId in wishlistIds,
                            onClick = { onOpenProduct(product) },
                            onToggleWishlist = { onToggleWishlist(product) },
                            onAddToCart = { onAddToCart(product) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            // Demo disclaimer footer
            item {
                DemoNoticeBanner(
                    text = "POC Marketplace • Sample products shown when catalog is unseeded. Demo checkout never processes real payments.",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }
    }
}
