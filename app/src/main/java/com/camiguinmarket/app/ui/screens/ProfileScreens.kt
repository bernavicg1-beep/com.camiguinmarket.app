package com.camiguinmarket.app.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.camiguinmarket.app.data.SessionUser
import com.camiguinmarket.app.ui.MarketViewModel
import com.camiguinmarket.app.ui.components.EmptyState
import com.camiguinmarket.app.ui.components.LoadingState
import com.camiguinmarket.app.ui.components.peso
import com.camiguinmarket.app.ui.theme.NavyBlue
import com.camiguinmarket.app.ui.theme.OceanBlue
import com.camiguinmarket.app.ui.theme.SkyBlue
import com.camiguinmarket.app.ui.theme.SunsetOrange
import com.camiguinmarket.app.ui.theme.WhiteSand
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    viewModel: MarketViewModel,
    onSeller: () -> Unit,
    onAdmin: () -> Unit,
    onStorage: () -> Unit,
    onPickup: () -> Unit,
    onNotifications: () -> Unit,
    onChats: () -> Unit
) {
    val session by viewModel.session.collectAsState()
    val notifications by viewModel.notifications.collectAsState()
    var editing by remember { mutableStateOf(false) }

    val user = session ?: return

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Profile") },
                actions = {
                    IconButton(onClick = { editing = true }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "Edit profile")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier.size(64.dp).background(NavyBlue, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        user.name.firstOrNull()?.uppercase() ?: "C",
                        color = WhiteSand,
                        style = MaterialTheme.typography.headlineMedium
                    )
                }
                Spacer(Modifier.size(14.dp))
                Column {
                    Text(user.name.ifBlank { "Camiguin shopper" }, style = MaterialTheme.typography.titleLarge)
                    Text(user.email, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Surface(
                        color = if (user.role == "admin") SunsetOrange else SkyBlue.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            user.role.replaceFirstChar { it.uppercase() },
                            Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = NavyBlue
                        )
                    }
                }
            }

            if (!user.emailVerified) {
                Spacer(Modifier.height(14.dp))
                Surface(color = SunsetOrange.copy(alpha = 0.16f), shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(14.dp)) {
                        Text("Verify your email", fontWeight = FontWeight.Bold)
                        Text(
                            "Verification keeps your account and orders secure.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { viewModel.sendVerification() }) { Text("Send verification email") }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            ProfileAction("Seller dashboard", "List products, manage stock and orders", Icons.Outlined.Storefront) { onSeller() }
            ProfileAction("Messages", "Product chats with buyers and sellers", Icons.Outlined.ChatBubbleOutline) { onChats() }
            ProfileAction("Pickup location", "Save or view the seller pickup pin", Icons.Outlined.LocationOn) { onPickup() }
            ProfileAction(
                "Notifications",
                if (notifications.count { !it.read } > 0) "${notifications.count { !it.read }} unread updates" else "Orders, payments and chat alerts",
                Icons.Outlined.Notifications
            ) { onNotifications() }
            ProfileAction("Storage monitor", "Cloudinary and R2 usage, cleanup tools", Icons.Outlined.Cloud) { onStorage() }
            if (user.role == "admin") {
                ProfileAction("Admin dashboard", "Moderate sellers, reports and payments", Icons.Outlined.AdminPanelSettings) { onAdmin() }
            }

            Spacer(Modifier.height(20.dp))
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp)) {
                    Text("About Camiguin Market", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "A local-first marketplace for Camiguin. Shop Local. Support Camiguin.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Prices are in Philippine pesos. Version 1.0.0", style = MaterialTheme.typography.bodyMedium)
                }
            }
            Spacer(Modifier.height(18.dp))
            Button(
                onClick = { viewModel.logout() },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null)
                Spacer(Modifier.size(8.dp))
                Text("Sign out")
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (editing) {
        var name by remember(user.name) { mutableStateOf(user.name) }
        AlertDialog(
            onDismissRequest = { editing = false },
            title = { Text("Edit profile") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Display name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.updateProfile(name)
                    editing = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileAction(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).background(SkyBlue.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = OceanBlue)
            }
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", style = MaterialTheme.typography.titleLarge, color = OceanBlue)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(viewModel: MarketViewModel, onBack: () -> Unit) {
    val notifications by viewModel.notifications.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadNotifications() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notifications") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        if (notifications.isEmpty()) {
            EmptyState("All caught up", "Order, payment, chat and storage alerts will appear here.")
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(notifications, key = { it.id }) { item ->
                    Surface(
                        onClick = { viewModel.markNotificationRead(item.id) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (item.read) MaterialTheme.colorScheme.surface else OceanBlue.copy(alpha = 0.08f)
                    ) {
                        Column(Modifier.fillMaxWidth().padding(14.dp)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(item.body, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                item.type.replace('_', ' '),
                                style = MaterialTheme.typography.labelLarge,
                                color = OceanBlue
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PickupScreen(viewModel: MarketViewModel, onBack: () -> Unit) {
    val seller by viewModel.seller.collectAsState()
    val context = LocalContext.current
    var storeName by remember { mutableStateOf("") }
    var label by remember { mutableStateOf(seller.pickup?.label.orEmpty()) }
    var notes by remember { mutableStateOf(seller.pickup?.notes.orEmpty()) }
    var lat by remember { mutableDoubleStateOf(seller.pickup?.latitude ?: 9.171) }
    var lng by remember { mutableDoubleStateOf(seller.pickup?.longitude ?: 124.715) }

    LaunchedEffect(Unit) { viewModel.loadSellerDashboard() }
    LaunchedEffect(seller.pickup) {
        seller.pickup?.let {
            label = it.label
            notes = it.notes
            lat = it.latitude
            lng = it.longitude
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pickup location") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                "Tap the map to drop your pickup pin. This is only a meetup point — the app does not provide routes or directions.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(300.dp).background(MaterialTheme.colorScheme.surfaceVariant)) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        MapView(context).apply {
                            val mapView = this
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(true)
                            controller.setZoom(13.5)
                            controller.setCenter(GeoPoint(lat, lng))
                            overlays.add(MapEventsOverlay(object : MapEventsReceiver {
                                override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                    if (p != null) {
                                        lat = p.latitude
                                        lng = p.longitude
                                        overlays.removeAll { it is Marker }
                                        overlays.add(Marker(mapView).apply {
                                            position = p
                                            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                            title = label.ifBlank { "Pickup point" }
                                        })
                                        invalidate()
                                        return true
                                    }
                                    return false
                                }

                                override fun longPressHelper(p: GeoPoint?): Boolean = false
                            }))
                            overlays.add(Marker(mapView).apply {
                                position = GeoPoint(lat, lng)
                                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                                title = "Pickup point"
                            })
                        }
                    },
                    update = { map -> map.invalidate() }
                )
            }
            Spacer(Modifier.height(8.dp))
            Text("Pin: ${"%.5f".format(lat)}, ${"%.5f".format(lng)}", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(storeName, { storeName = it }, label = { Text("Store name") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(label, { label = it }, label = { Text("Pickup landmark") }, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(notes, { notes = it }, label = { Text("Notes for buyers") }, modifier = Modifier.fillMaxWidth(), maxLines = 3)
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = { viewModel.savePickup(storeName, label, lat, lng, notes) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
            ) { Text("Save pickup pin") }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng"))
                        )
                    }
                }) { Text("Open Google Maps") }
                TextButton(onClick = {
                    runCatching {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://waze.com/ul?ll=$lat,$lng&navigate=yes"))
                        )
                    }
                }) { Text("Open Waze") }
            }
        }
    }
}
