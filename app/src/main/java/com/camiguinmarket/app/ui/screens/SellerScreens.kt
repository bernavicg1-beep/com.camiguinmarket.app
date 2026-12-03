package com.camiguinmarket.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.window.Dialog
import coil3.compose.AsyncImage
import com.camiguinmarket.app.data.Category
import com.camiguinmarket.app.data.Product
import com.camiguinmarket.app.ui.MarketViewModel
import com.camiguinmarket.app.ui.components.EmptyState
import com.camiguinmarket.app.ui.components.ErrorState
import com.camiguinmarket.app.ui.components.LoadingState
import com.camiguinmarket.app.ui.components.peso
import com.camiguinmarket.app.ui.theme.NavyBlue
import com.camiguinmarket.app.ui.theme.OceanBlue
import com.camiguinmarket.app.ui.theme.SunsetOrange
import com.camiguinmarket.app.ui.theme.WhiteSand

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellerDashboardScreen(viewModel: MarketViewModel, onBack: () -> Unit, onPickup: () -> Unit) {
    val seller by viewModel.seller.collectAsState()
    val home by viewModel.home.collectAsState()
    val session by viewModel.session.collectAsState()
    var editing by remember { mutableStateOf<Product?>(null) }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Product?>(null) }

    LaunchedEffect(Unit) { viewModel.loadSellerDashboard() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Seller dashboard") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onPickup) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = "Pickup location")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                color = NavyBlue
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Your storefront", color = WhiteSand, fontWeight = FontWeight.Bold)
                        Text(
                            session?.name.orEmpty().ifBlank { "Camiguin seller" },
                            color = WhiteSand.copy(alpha = 0.8f)
                        )
                        Text(
                            "${seller.products.count { it.status == "active" }} active listings · ${seller.orders.size} orders",
                            color = WhiteSand.copy(alpha = 0.65f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Button(
                        onClick = { creating = true },
                        colors = ButtonDefaults.buttonColors(containerColor = SunsetOrange, contentColor = NavyBlue)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                        Spacer(Modifier.size(4.dp))
                        Text("Add")
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            when {
                seller.loading -> LoadingState("Loading your storefront…")
                seller.error != null -> ErrorState(seller.error.orEmpty()) { viewModel.loadSellerDashboard() }
                seller.products.isEmpty() -> EmptyState(
                    "No products yet",
                    "Add your first Camiguin listing. You can upload up to 5 photos."
                ) {
                    Button(onClick = { creating = true }, colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)) {
                        Text("Add product")
                    }
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(seller.products, key = { it.id }) { product ->
                        SellerProductRow(
                            product = product,
                            onEdit = { editing = product },
                            onDelete = { deleting = product }
                        )
                    }
                }
            }
        }
    }

    if (creating || editing != null) {
        ProductEditor(
            existing = editing,
            categories = home.categories,
            uploading = seller.saving,
            onUpload = { uri, done -> viewModel.uploadImage(uri, done) },
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { product ->
                viewModel.saveProduct(product, editing != null) {
                    creating = false
                    editing = null
                }
            }
        )
    }

    deleting?.let { product ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete listing?") },
            text = { Text("“${product.title}” will be removed from the marketplace.") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteProduct(product.id)
                    deleting = null
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SellerProductRow(product: Product, onEdit: () -> Unit, onDelete: () -> Unit) {
    Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 1.dp) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (product.cover.isNotBlank()) {
                    AsyncImage(
                        model = product.cover,
                        contentDescription = product.title,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            Spacer(Modifier.size(10.dp))
            Column(Modifier.weight(1f)) {
                Text(product.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Text(peso(product.price), color = OceanBlue, style = MaterialTheme.typography.bodyMedium)
                Text(
                    "${product.stock} stock · ${product.status}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onEdit) { Icon(Icons.Outlined.Edit, contentDescription = "Edit") }
            IconButton(onClick = onDelete) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun ProductEditor(
    existing: Product?,
    categories: List<Category>,
    uploading: Boolean,
    onUpload: (Uri, (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title.orEmpty()) }
    var description by remember(existing) { mutableStateOf(existing?.description.orEmpty()) }
    var price by remember(existing) { mutableStateOf(existing?.price?.takeIf { it > 0 }?.toString().orEmpty()) }
    var stock by remember(existing) { mutableStateOf(existing?.stock?.toString().orEmpty()) }
    var expiry by remember(existing) { mutableStateOf(existing?.expiryAt.orEmpty()) }
    var pickup by remember(existing) { mutableStateOf(existing?.pickupLabel.orEmpty()) }
    var category by remember(existing, categories) {
        mutableStateOf(categories.firstOrNull { it.id == existing?.categoryId } ?: categories.firstOrNull())
    }
    var images by remember(existing) { mutableStateOf(existing?.images.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        uris.take((5 - images.size).coerceAtLeast(0)).forEach { uri ->
            onUpload(uri) { url -> images = (images + url).take(5) }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 680.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp)
            ) {
                Text(
                    if (existing == null) "New listing" else "Edit listing",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(title, { title = it }, label = { Text("Product title") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    description, { description = it }, label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth(), maxLines = 4
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        price, { price = it }, label = { Text("Price ₱") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                    OutlinedTextField(
                        stock, { stock = it }, label = { Text("Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f), singleLine = true
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.take(3).forEach { cat ->
                        Surface(
                            onClick = { category = cat },
                            shape = RoundedCornerShape(50),
                            color = if (category?.id == cat.id) OceanBlue else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (category?.id == cat.id) WhiteSand else MaterialTheme.colorScheme.onSurfaceVariant
                        ) {
                            Text(cat.name, Modifier.padding(horizontal = 10.dp, vertical = 6.dp), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                OutlinedTextField(
                    expiry, { expiry = it }, label = { Text("Expiry date/time (perishables, optional)") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    pickup, { pickup = it }, label = { Text("Pickup landmark") },
                    modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Spacer(Modifier.height(10.dp))
                Text("Photos (${images.size}/5)", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    images.forEach { url ->
                        Box(Modifier.size(56.dp).clip(RoundedCornerShape(10.dp))) {
                            AsyncImage(
                                model = url,
                                contentDescription = null,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                            IconButton(
                                onClick = { images = images - url },
                                modifier = Modifier.align(Alignment.TopEnd).size(22.dp)
                            ) {
                                Text("×", color = WhiteSand, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    if (images.size < 5) {
                        OutlinedButton(onClick = { picker.launch("image/*") }, enabled = !uploading) {
                            Text(if (uploading) "Uploading…" else "Add photo")
                        }
                    }
                }
                if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = {
                            val priceValue = price.toDoubleOrNull()
                            val stockValue = stock.toIntOrNull()
                            val chosen = category
                            when {
                                title.isBlank() -> error = "Add a product title."
                                priceValue == null || priceValue <= 0 -> error = "Enter a valid price."
                                stockValue == null || stockValue < 0 -> error = "Enter a valid stock count."
                                chosen == null -> error = "Select a category."
                                images.isEmpty() -> error = "Add at least one photo."
                                else -> onSave(
                                    Product(
                                        id = existing?.id.orEmpty(),
                                        sellerId = existing?.sellerId.orEmpty(),
                                        sellerName = existing?.sellerName.orEmpty(),
                                        title = title.trim(),
                                        description = description.trim(),
                                        price = priceValue,
                                        categoryId = chosen.id,
                                        categoryName = chosen.name,
                                        stock = stockValue,
                                        images = images,
                                        expiryAt = expiry.ifBlank { null },
                                        status = "active",
                                        pickupLabel = pickup.trim(),
                                        createdAt = existing?.createdAt.orEmpty()
                                    )
                                )
                            }
                        },
                        enabled = !uploading,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                    ) { Text("Publish") }
                }
            }
        }
    }
}
