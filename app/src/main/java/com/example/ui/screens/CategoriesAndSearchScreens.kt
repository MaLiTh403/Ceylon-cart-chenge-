package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FilterList
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategoryItem
import com.example.data.model.ProductItem
import com.example.data.model.SearchSortOption
import com.example.data.model.SellerProfile
import com.example.data.model.formatLkr
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductCard
import com.example.ui.components.categoryIconFor
import com.example.ui.theme.AurexBlack
import com.example.ui.theme.AurexGold

@Composable
fun CategoriesScreen(
    categories: List<CategoryItem>,
    products: List<ProductItem>,
    initialCategoryId: String,
    wishlistIds: Set<String>,
    onOpenProduct: (ProductItem) -> Unit,
    onToggleWishlist: (ProductItem) -> Unit,
    onAddToCart: (ProductItem) -> Unit
) {
    var selectedCategoryId by remember(initialCategoryId, categories) {
        mutableStateOf(initialCategoryId.ifBlank { categories.firstOrNull()?.categoryId.orEmpty() })
    }
    var selectedSub by remember(selectedCategoryId) { mutableStateOf("") }
    val selectedCategory = categories.find { it.categoryId == selectedCategoryId }

    val filteredProducts = remember(products, selectedCategoryId, selectedSub) {
        products.filter { p ->
            (selectedCategoryId.isBlank() || p.categoryId == selectedCategoryId) &&
                (selectedSub.isBlank() || p.subcategory.equals(selectedSub, ignoreCase = true))
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(top = 14.dp, bottom = 8.dp)) {
                Text(
                    "Categories",
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(categories, key = { it.categoryId }) { cat ->
                        val active = cat.categoryId == selectedCategoryId
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) AurexBlack else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    selectedCategoryId = cat.categoryId
                                    selectedSub = ""
                                }
                                .testTag("category_tab_${cat.categoryId}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIconFor(cat.iconName),
                                    contentDescription = null,
                                    tint = if (active) AurexGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = cat.name,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (active) AurexGold else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                if (selectedCategory != null && selectedCategory.subcategories.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedSub.isBlank(),
                                onClick = { selectedSub = "" },
                                label = { Text("All") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                        items(selectedCategory.subcategories) { sub ->
                            FilterChip(
                                selected = selectedSub == sub,
                                onClick = { selectedSub = if (selectedSub == sub) "" else sub },
                                label = { Text(sub) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer
                                )
                            )
                        }
                    }
                }
            }
        }

        if (filteredProducts.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.SearchOff,
                title = "No items in this view",
                subtitle = "Try selecting another subcategory or explore all products.",
                ctaLabel = "Show All in Category",
                onCta = { selectedSub = "" },
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 162.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(filteredProducts, key = { it.productId }) { product ->
                    ProductCard(
                        product = product,
                        isWishlisted = product.productId in wishlistIds,
                        onClick = { onOpenProduct(product) },
                        onToggleWishlist = { onToggleWishlist(product) },
                        onAddToCart = { onAddToCart(product) }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    products: List<ProductItem>,
    categories: List<CategoryItem>,
    sellers: List<SellerProfile>,
    recentSearches: List<String>,
    wishlistIds: Set<String>,
    onRecordSearch: (String) -> Unit,
    onClearHistory: () -> Unit,
    onBack: () -> Unit,
    onOpenProduct: (ProductItem) -> Unit,
    onToggleWishlist: (ProductItem) -> Unit,
    onAddToCart: (ProductItem) -> Unit
) {
    BackHandler(onBack = onBack)

    var query by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(SearchSortOption.POPULAR) }
    var selectedCategoryId by remember { mutableStateOf("") }
    var selectedSellerId by remember { mutableStateOf("") }
    var minRating by remember { mutableFloatStateOf(0f) }
    var maxPriceRange by remember { mutableStateOf(0f..350000f) }
    var showFilterSheet by remember { mutableStateOf(false) }

    val suggestions = remember(query, products, categories) {
        if (query.isBlank()) listOf("Headphones", "Smart Watch", "Sneakers", "Laptop", "Ceylon Tea", "Desk Lamp")
        else products.filter {
            it.title.contains(query, true) || it.brand.contains(query, true)
        }.map { it.title }.distinct().take(5)
    }

    val results = remember(products, query, selectedCategoryId, selectedSellerId, minRating, maxPriceRange, sortOption) {
        val base = products.filter { p ->
            val catName = categories.find { it.categoryId == p.categoryId }?.name.orEmpty()
            val matchesQuery = query.isBlank() ||
                p.title.contains(query, true) ||
                p.brand.contains(query, true) ||
                p.description.contains(query, true) ||
                catName.contains(query, true)
            val matchesCat = selectedCategoryId.isBlank() || p.categoryId == selectedCategoryId
            val matchesSeller = selectedSellerId.isBlank() || p.sellerId == selectedSellerId
            val matchesRating = p.rating >= minRating
            val matchesPrice = p.price >= maxPriceRange.start && p.price <= maxPriceRange.endInclusive
            matchesQuery && matchesCat && matchesSeller && matchesRating && matchesPrice
        }
        when (sortOption) {
            SearchSortOption.POPULAR -> base.sortedByDescending { it.soldCount }
            SearchSortOption.PRICE_LOW -> base.sortedBy { it.price }
            SearchSortOption.PRICE_HIGH -> base.sortedByDescending { it.price }
            SearchSortOption.NEWEST -> base.reversed()
            SearchSortOption.RATING -> base.sortedByDescending { it.rating }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = { Text("Search products, brands, categories…") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Rounded.Search, null, tint = AurexGold) },
                        trailingIcon = {
                            if (query.isNotBlank()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onRecordSearch(query) }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("search_input")
                    )
                    IconButton(
                        onClick = { showFilterSheet = true },
                        modifier = Modifier.testTag("open_filters_button")
                    ) {
                        Icon(Icons.Rounded.FilterList, contentDescription = "Filters")
                    }
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(SearchSortOption.entries) { opt ->
                        FilterChip(
                            selected = sortOption == opt,
                            onClick = { sortOption = opt },
                            label = { Text(opt.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = AurexBlack,
                                selectedLabelColor = AurexGold
                            )
                        )
                    }
                }
            }
        }

        if (query.isBlank() && recentSearches.isNotEmpty()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Searches", style = MaterialTheme.typography.titleSmall)
                    TextButton(onClick = onClearHistory) { Text("Clear") }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    recentSearches.forEach { term ->
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { query = term }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.History, null, modifier = Modifier.size(14.dp))
                                Text(term, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        }

        if (query.isBlank()) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text("Popular Suggestions", style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    suggestions.forEach { s ->
                        FilterChip(
                            selected = false,
                            onClick = {
                                query = s
                                onRecordSearch(s)
                            },
                            label = { Text(s) }
                        )
                    }
                }
            }
        }

        Text(
            text = "${results.size} products found",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
        )

        if (results.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.SearchOff,
                title = "No matching products",
                subtitle = "Try adjusting your search keywords, price range, or filters.",
                ctaLabel = "Reset Filters",
                onCta = {
                    query = ""
                    selectedCategoryId = ""
                    selectedSellerId = ""
                    minRating = 0f
                    maxPriceRange = 0f..350000f
                },
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 162.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(results, key = { it.productId }) { product ->
                    ProductCard(
                        product = product,
                        isWishlisted = product.productId in wishlistIds,
                        onClick = {
                            if (query.isNotBlank()) onRecordSearch(query)
                            onOpenProduct(product)
                        },
                        onToggleWishlist = { onToggleWishlist(product) },
                        onAddToCart = { onAddToCart(product) }
                    )
                }
            }
        }
    }

    if (showFilterSheet) {
        ModalBottomSheet(onDismissRequest = { showFilterSheet = false }) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Text("Filter Products", style = MaterialTheme.typography.headlineSmall)
                }
                item {
                    Text("Price Range: ${formatLkr(maxPriceRange.start.toDouble())} – ${formatLkr(maxPriceRange.endInclusive.toDouble())}", style = MaterialTheme.typography.labelLarge)
                    RangeSlider(
                        value = maxPriceRange,
                        onValueChange = { maxPriceRange = it },
                        valueRange = 0f..350000f
                    )
                }
                item {
                    Text("Minimum Rating: ${if (minRating == 0f) "Any" else "${"%.1f".format(minRating)}+ ★"}", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0f to "Any", 4.0f to "4.0+", 4.5f to "4.5+", 4.8f to "4.8+").forEach { (valR, label) ->
                            FilterChip(selected = minRating == valR, onClick = { minRating = valR }, label = { Text(label) })
                        }
                    }
                }
                item {
                    Text("Category", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = selectedCategoryId.isBlank(), onClick = { selectedCategoryId = "" }, label = { Text("All") })
                        categories.forEach { cat ->
                            FilterChip(
                                selected = selectedCategoryId == cat.categoryId,
                                onClick = { selectedCategoryId = cat.categoryId },
                                label = { Text(cat.name.substringBefore(" &")) }
                            )
                        }
                    }
                }
                item {
                    Text("Seller", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = selectedSellerId.isBlank(), onClick = { selectedSellerId = "" }, label = { Text("All") })
                        sellers.forEach { s ->
                            FilterChip(
                                selected = selectedSellerId == s.sellerId,
                                onClick = { selectedSellerId = s.sellerId },
                                label = { Text(s.shopName) }
                            )
                        }
                    }
                }
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TextButton(
                            onClick = {
                                selectedCategoryId = ""
                                selectedSellerId = ""
                                minRating = 0f
                                maxPriceRange = 0f..350000f
                            },
                            modifier = Modifier.weight(1f)
                        ) { Text("Reset") }
                        Button(
                            onClick = { showFilterSheet = false },
                            modifier = Modifier.weight(1f)
                        ) { Text("Apply") }
                    }
                }
            }
        }
    }
}
