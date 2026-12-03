package com.camiguinmarket.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.camiguinmarket.app.ui.MarketViewModel
import com.camiguinmarket.app.ui.components.EmptyState
import com.camiguinmarket.app.ui.components.ErrorState
import com.camiguinmarket.app.ui.components.LoadingState
import com.camiguinmarket.app.ui.theme.NavyBlue
import com.camiguinmarket.app.ui.theme.OceanBlue
import com.camiguinmarket.app.ui.theme.WhiteSand
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(viewModel: MarketViewModel, onBack: () -> Unit) {
    val state by viewModel.admin.collectAsState()
    var prompt by remember { mutableStateOf<AdminPrompt?>(null) }

    LaunchedEffect(Unit) { viewModel.loadAdmin() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Admin dashboard") },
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
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Surface(color = NavyBlue, shape = RoundedCornerShape(20.dp)) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Server-validated controls", color = WhiteSand, fontWeight = FontWeight.Bold)
                        Text(
                            "Every action is executed by the admin-action Appwrite Function. The client cannot grant admin rights.",
                            color = WhiteSand.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
            item { AdminAction("Suspend seller", "Block a seller from listing") { prompt = AdminPrompt("suspend_seller", "Seller user ID") } }
            item { AdminAction("Reactivate seller", "Restore a suspended seller") { prompt = AdminPrompt("reactivate_seller", "Seller user ID") } }
            item { AdminAction("Remove listing", "Take down a moderated product") { prompt = AdminPrompt("remove_product", "Product document ID") } }
            item { AdminAction("Create category", "Add a marketplace category") { prompt = AdminPrompt("create_category", "Category name") } }
            item { AdminAction("Review audit logs", "See recent admin actions") { viewModel.adminAction("audit_logs") } }
            item {
                Text("Reports", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            when {
                state.loading -> item { LoadingState("Loading admin tools…") }
                state.error != null -> item { ErrorState(state.error.orEmpty()) { viewModel.loadAdmin() } }
                state.reports.isEmpty() -> item {
                    EmptyState("No open reports", "Buyer and seller reports will appear here.")
                }
                else -> items(state.reports, key = { it.first }) { report ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                        Text(report.second, Modifier.fillMaxWidth().padding(14.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            item {
                Text("Announcements", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            if (state.announcements.isEmpty()) {
                item { Text("No announcements yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            } else {
                items(state.announcements, key = { it.first }) { announcement ->
                    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                        Text(announcement.second, Modifier.fillMaxWidth().padding(14.dp))
                    }
                }
            }
            state.message?.let { message ->
                item {
                    Surface(color = OceanBlue.copy(alpha = 0.1f), shape = RoundedCornerShape(14.dp)) {
                        Text(message, Modifier.padding(14.dp))
                    }
                }
            }
        }
    }

    prompt?.let { request ->
        var value by remember(request) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { prompt = null },
            title = { Text(request.title) },
            text = {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    label = { Text(request.field) },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    when (request.action) {
                        "suspend_seller", "reactivate_seller" ->
                            viewModel.adminAction(request.action, JSONObject().put("sellerId", value.trim()))
                        "remove_product" ->
                            viewModel.adminAction(request.action, JSONObject().put("productId", value.trim()))
                        "create_category" ->
                            viewModel.adminAction(request.action, JSONObject().put("name", value.trim()))
                    }
                    prompt = null
                }) { Text("Run") }
            },
            dismissButton = { TextButton(onClick = { prompt = null }) { Text("Cancel") } }
        )
    }
}

private data class AdminPrompt(val action: String, val field: String) {
    val title: String
        get() = action.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

@Composable
private fun AdminAction(title: String, subtitle: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(Modifier.padding(14.dp)) {
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(onClick = onClick) { Text("Open") }
        }
    }
}
