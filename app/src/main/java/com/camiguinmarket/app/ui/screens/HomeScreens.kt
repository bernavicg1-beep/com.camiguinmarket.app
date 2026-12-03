package com.camiguinmarket.app.ui.screens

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.camiguinmarket.app.data.Product
import com.camiguinmarket.app.ui.MarketViewModel
import com.camiguinmarket.app.ui.components.CategoryChips
import com.camiguinmarket.app.ui.components.ComHeroBanner
import com.camiguinmarket.app.ui.components.EmptyState
import com.camiguinmarket.app.ui.components.ErrorState
import com.camiguinmarket.app.ui.components.LoadingState
import com.camiguinmarket.app.ui.components.ProductCard
import com.camiguinmarket.app.ui.components.SearchField
import com.camiguinmarket.app.ui.components.SectionTitle
import com.camiguinmarket.app.ui.theme.NavyBlue
import com.camiguinmarket.app.ui.theme.OceanBlue
import com.camiguinmarket.app.ui.theme.SkyBlue
import com.camiguinmarket.app.ui.theme.SunsetOrange
import com.camiguinmarket.app.ui.theme.WhiteSand

@Composable
fun HomeScreen(
    viewModel: MarketViewModel,
    onProduct: (Product) -> Unit,
    onSearch: () -> Unit,
    onChats: () -> Unit
) {
    val state by viewModel.home.collectAsState()
    val chats by viewModel.chats.collectAsState()

    LaunchedEffect(Unit) {
        if (state.products.isEmpty() && !state.loading) viewModel.loadHome()
    }

    if (state.loading && state.products.isEmpty()) {
        LoadingState("Gathering island finds…")
        return
    }
    if (state.error != null && state.products.isEmpty()) {
        ErrorState(state.error.orEmpty()) { viewModel.loadHome() }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "CAMIGUIN MARKET",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Black,
                        color = NavyBlue
                    )
                    Text(
                        "Shop Local. Support Camiguin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                BadgedBox(
                    badge = {
                        if (chats.threads.sumOf { it.unread } > 0) {
                            Badge { Text(chats.threads.sumOf { it.unread }.toString()) }
                        }
                    }
                ) {
                    Surface(
                        onClick = onChats,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Icon(
                            Icons.Outlined.ChatBubbleOutline,
                            contentDescription = "Messages",
                            modifier = Modifier.padding(11.dp),
                            tint = OceanBlue
                        )
                    }
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Spacer(Modifier.height(4.dp))
            Surface(
                onClick = onSearch,
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 1.dp
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = OceanBlue)
                    Spacer(Modifier.size(10.dp))
                    Text(
                        "Search fresh finds, crafts, and local treats",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            ComHeroBanner(onShopClick = onSearch)
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            CategoryChips(
                categories = state.categories,
                selected = state.categoryId,
                onSelect = viewModel::selectCategory
            )
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionTitle("Fresh from the island")
                SortButton(state.sort, viewModel::setSort)
            }
        }

        if (state.products.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(Modifier.fillMaxWidth().height(240.dp)) {
                    EmptyState(
                        "No listings yet",
                        "Sellers are preparing their first Camiguin finds. Check back soon."
                    )
                }
            }
        } else {
            items(state.products, key = { it.id }) { product ->
                ProductCard(product) { onProduct(product) }
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = NavyBlue,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Island sellers, real people", color = WhiteSand, fontWeight = FontWeight.Bold)
                        Text(
                            "Pick up locally and keep every peso in Camiguin.",
                            color = WhiteSand.copy(alpha = 0.78f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Box(
                        Modifier
                            .size(42.dp)
                            .background(SunsetOrange, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🌴", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun SortButton(current: String, onSort: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val labels = mapOf("newest" to "Newest", "price_asc" to "Price ↑", "price_desc" to "Price ↓")
    Box {
        TextButton(onClick = { open = true }) {
            Text(labels[current] ?: "Newest", color = OceanBlue)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            labels.forEach { (key, label) ->
                DropdownMenuItem(
                    text = { Text(label) },
                    onClick = {
                        open = false
                        onSort(key)
                    }
                )
            }
        }
    }
}

@Composable
fun SearchScreen(viewModel: MarketViewModel, onProduct: (Product) -> Unit) {
    val state by viewModel.search.collectAsState()

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        Column(Modifier.padding(16.dp)) {
            Text(
                "Search Camiguin",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = NavyBlue
            )
            Spacer(Modifier.height(10.dp))
            SearchField(
                value = state.query,
                onValueChange = viewModel::search,
                placeholder = "Try lanzones, piña, or woven bags"
            )
        }
        when {
            state.loading -> LoadingState("Searching the island…")
            state.error != null -> ErrorState(state.error.orEmpty()) { viewModel.search(state.query) }
            state.query.length < 2 -> EmptyState(
                "Find something local",
                "Type at least two letters to search live listings."
            )
            state.results.isEmpty() -> EmptyState(
                "No matches",
                "No listings matched “${state.query}”. Try a different word or browse categories."
            )
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.results, key = { it.id }) { product ->
                    ProductCard(product) { onProduct(product) }
                }
            }
        }
    }
}
