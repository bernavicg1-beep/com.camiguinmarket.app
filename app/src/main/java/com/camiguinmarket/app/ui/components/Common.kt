package com.camiguinmarket.app.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.camiguinmarket.app.R
import com.camiguinmarket.app.data.Category
import com.camiguinmarket.app.data.Product
import com.camiguinmarket.app.ui.theme.NavyBlue
import com.camiguinmarket.app.ui.theme.OceanBlue
import com.camiguinmarket.app.ui.theme.SkyBlue
import com.camiguinmarket.app.ui.theme.SunsetOrange
import com.camiguinmarket.app.ui.theme.WhiteSand
import java.util.Locale

fun peso(amount: Double): String = "₱" + String.format(Locale.US, "%,.2f", amount)

@Composable
fun LoadingState(text: String = "Loading Camiguin Market…") {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = OceanBlue)
            Spacer(Modifier.height(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun EmptyState(title: String, message: String, action: (@Composable () -> Unit)? = null) {
    Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🌴", style = MaterialTheme.typography.displaySmall)
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (action != null) {
                Spacer(Modifier.height(12.dp))
                action()
            }
        }
    }
}

@Composable
fun ErrorState(message: String, retry: () -> Unit) {
    EmptyState("Something went wrong", message) {
        TextButton(onClick = retry) { Text("Try again") }
    }
}

@Composable
fun ComHeroBanner(modifier: Modifier = Modifier, onShopClick: () -> Unit = {}) {
    val pages = listOf(
        Triple("White Island", "Powder-white sandbar, turquoise water.", R.drawable.white_island),
        Triple("Shop Local", "Fresh Camiguin finds from island sellers.", R.drawable.white_island),
        Triple("Support Camiguin", "Every order keeps island families going.", R.drawable.white_island)
    )
    val pager = rememberPagerState(pageCount = { pages.size })
    Column(modifier) {
        HorizontalPager(state = pager, contentPadding = PaddingValues(horizontal = 0.dp)) { page ->
            val item = pages[page]
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(218.dp)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                AsyncImage(
                    model = item.third,
                    contentDescription = item.first,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(NavyBlue.copy(alpha = 0.86f), OceanBlue.copy(alpha = 0.18f), Color.Transparent),
                                start = Offset.Zero,
                                end = Offset(900f, 900f)
                            )
                        )
                )
                Column(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(22.dp)
                ) {
                    Surface(
                        color = SunsetOrange,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            "CAMIGUIN MARKET",
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = NavyBlue
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        item.first,
                        style = MaterialTheme.typography.headlineMedium,
                        color = WhiteSand
                    )
                    Text(
                        item.second,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WhiteSand.copy(alpha = 0.9f)
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = onShopClick) {
                        Text("Shop now →", color = WhiteSand, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(pages.size) { index ->
                Box(
                    Modifier
                        .padding(horizontal = 3.dp)
                        .size(if (pager.currentPage == index) 18.dp else 7.dp, 7.dp)
                        .clip(CircleShape)
                        .background(if (pager.currentPage == index) OceanBlue else SkyBlue.copy(alpha = 0.45f))
                )
            }
        }
    }
}

@Composable
fun ComHeroBackground(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize()) {
        AsyncImage(
            model = R.drawable.white_island,
            contentDescription = "White Island, Camiguin",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        listOf(NavyBlue.copy(alpha = 0.92f), OceanBlue.copy(alpha = 0.55f), SkyBlue.copy(alpha = 0.25f)),
                        start = Offset.Zero,
                        end = Offset(0f, 1600f)
                    )
                )
        )
        Canvas(Modifier.fillMaxWidth().height(180.dp).align(Alignment.BottomCenter)) {
            val orange = Path().apply {
                moveTo(0f, size.height * 0.45f)
                cubicTo(size.width * 0.25f, size.height * 0.15f, size.width * 0.55f, size.height * 0.85f, size.width, size.height * 0.35f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(orange, color = SunsetOrange.copy(alpha = 0.55f))

            val blue = Path().apply {
                moveTo(0f, size.height * 0.65f)
                cubicTo(size.width * 0.3f, size.height * 0.35f, size.width * 0.65f, size.height * 0.95f, size.width, size.height * 0.55f)
                lineTo(size.width, size.height)
                lineTo(0f, size.height)
                close()
            }
            drawPath(blue, color = OceanBlue.copy(alpha = 0.8f))
        }
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search Camiguin finds"
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(18.dp),
        placeholder = { Text(placeholder) },
        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) }
    )
}

@Composable
fun CategoryChips(
    categories: List<Category>,
    selected: String?,
    onSelect: (String?) -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp)
    ) {
        item {
            FilterChipLite("All", selected == null) { onSelect(null) }
        }
        items(categories, key = { it.id }) { category ->
            FilterChipLite(category.name, selected == category.id) { onSelect(category.id) }
        }
    }
}

@Composable
private fun FilterChipLite(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) OceanBlue else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) WhiteSand else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(label, Modifier.padding(horizontal = 15.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun ProductCard(product: Product, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.05f)
                .background(
                    Brush.linearGradient(listOf(SkyBlue.copy(alpha = 0.35f), OceanBlue.copy(alpha = 0.18f)))
                )
        ) {
            if (product.cover.isNotBlank()) {
                AsyncImage(
                    model = product.cover,
                    contentDescription = product.title,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            } else {
                Text(
                    "🌺",
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.displaySmall
                )
            }
            if (!product.inStock) {
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    color = NavyBlue.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        "Sold out",
                        Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        color = WhiteSand,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
        Column(Modifier.padding(12.dp)) {
            Text(
                product.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                product.sellerName.ifBlank { "Camiguin seller" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(6.dp))
            Text(peso(product.price), style = MaterialTheme.typography.titleMedium, color = OceanBlue)
        }
    }
}

@Composable
fun SectionTitle(title: String, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        action?.invoke()
    }
}
