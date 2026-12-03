package com.camiguinmarket.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.camiguinmarket.app.data.Product
import com.camiguinmarket.app.ui.MarketViewModel
import com.camiguinmarket.app.ui.components.ErrorState
import com.camiguinmarket.app.ui.components.LoadingState
import com.camiguinmarket.app.ui.components.peso
import com.camiguinmarket.app.ui.theme.NavyBlue
import com.camiguinmarket.app.ui.theme.OceanBlue
import com.camiguinmarket.app.ui.theme.SkyBlue
import com.camiguinmarket.app.ui.theme.WhiteSand

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    viewModel: MarketViewModel,
    productId: String,
    onBack: () -> Unit,
    onChat: () -> Unit,
    onSeller: (String) -> Unit
) {
    var product by remember { mutableStateOf<Product?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(productId) {
        if (productId.isBlank()) {
            error = "Product not found."
            return@LaunchedEffect
        }
        viewModel.product(productId, { product = it }, { error = it })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(product?.title.orEmpty(), maxLines = 1) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            product == null && error == null -> LoadingState("Opening listing…")
            product == null -> ErrorState(error.orEmpty()) { onBack() }
            else -> {
                val item = product!!
                val images = item.images.ifEmpty { listOf("") }
                val pager = rememberPagerState(pageCount = { images.size })
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    item {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.05f)
                                .background(
                                    Brush.linearGradient(
                                        listOf(SkyBlue.copy(alpha = 0.4f), OceanBlue.copy(alpha = 0.2f))
                                    )
                                )
                        ) {
                            if (images.first().isNotBlank()) {
                                HorizontalPager(state = pager) { page ->
                                    AsyncImage(
                                        model = images[page],
                                        contentDescription = item.title,
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                }
                            } else {
                                Text("🌺", Modifier.align(Alignment.Center), style = MaterialTheme.typography.displaySmall)
                            }
                            if (images.size > 1) {
                                Row(
                                    Modifier.align(Alignment.BottomCenter).padding(14.dp),
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    repeat(images.size) { i ->
                                        Box(
                                            Modifier
                                                .padding(horizontal = 3.dp)
                                                .size(if (pager.currentPage == i) 18.dp else 7.dp, 7.dp)
                                                .background(
                                                    if (pager.currentPage == i) WhiteSand else WhiteSand.copy(alpha = 0.5f),
                                                    CircleShape
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Column(Modifier.padding(18.dp)) {
                            Surface(color = OceanBlue.copy(alpha = 0.12f), shape = RoundedCornerShape(50)) {
                                Text(
                                    item.categoryName.ifBlank { "Camiguin find" },
                                    Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    color = NavyBlue,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(item.title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(peso(item.price), style = MaterialTheme.typography.headlineMedium, color = OceanBlue)
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    item.sellerName.ifBlank { "Camiguin seller" },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OceanBlue,
                                    modifier = Modifier.clickable { onSeller(item.sellerId) }
                                )
                                Spacer(Modifier.weight(1f))
                                Text(
                                    if (item.inStock) "${item.stock} in stock" else "Sold out",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (item.inStock) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error
                                )
                            }
                            if (!item.expiryAt.isNullOrBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Best before ${item.expiryAt}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(18.dp))
                            Text("About this listing", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                item.description.ifBlank { "The seller has not added a description yet." },
                                style = MaterialTheme.typography.bodyLarge
                            )
                            if (item.pickupLabel.isNotBlank()) {
                                Spacer(Modifier.height(16.dp))
                                Text("Pickup", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    item.pickupLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(22.dp))
                            Button(
                                onClick = { viewModel.addToCart(item) },
                                enabled = item.inStock,
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                            ) {
                                Text(if (item.inStock) "Add to cart" else "Sold out")
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedButton(
                                onClick = {
                                    viewModel.openChat(item)
                                    onChat()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Message seller")
                            }
                            OutlinedButton(
                                onClick = { viewModel.routeToSellerPickup(item) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                            ) {
                                Icon(Icons.Outlined.Directions, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Get directions")
                            }
                        }
                    }
                }
            }
        }
    }
}
