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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.camiguinmarket.app.data.OrderSummary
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
fun OrdersScreen(viewModel: MarketViewModel) {
    val state by viewModel.orders.collectAsState()
    var rejecting by remember { mutableStateOf<OrderSummary?>(null) }
    var note by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { viewModel.loadOrders() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (state.sellerMode) "Seller orders" else "Your orders") },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ModeButton("Buying", !state.sellerMode) { viewModel.loadOrders(false) }
                ModeButton("Selling", state.sellerMode) { viewModel.loadOrders(true) }
            }
            Spacer(Modifier.height(8.dp))
            when {
                state.loading -> LoadingState("Loading orders…")
                state.error != null -> ErrorState(state.error.orEmpty()) { viewModel.loadOrders() }
                state.orders.isEmpty() -> EmptyState(
                    "No orders yet",
                    if (state.sellerMode) "New orders will appear here." else "Your island orders will appear here."
                )
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.orders, key = { it.id }) { order ->
                        OrderCard(
                            order = order,
                            sellerMode = state.sellerMode,
                            onStatus = { viewModel.updateOrderStatus(order.id, it) },
                            onApprove = { viewModel.verifyPayment(order.id, true, "") },
                            onReject = {
                                note = ""
                                rejecting = order
                            }
                        )
                    }
                }
            }
        }
    }

    rejecting?.let { order ->
        AlertDialog(
            onDismissRequest = { rejecting = null },
            title = { Text("Reject payment?") },
            text = {
                Column {
                    Text("Add a short note for the buyer explaining why the GCash payment could not be verified.")
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Reason") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.verifyPayment(order.id, false, note)
                    rejecting = null
                }) { Text("Reject payment") }
            },
            dismissButton = { TextButton(onClick = { rejecting = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ModeButton(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) NavyBlue else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) WhiteSand else NavyBlue
    ) {
        Text(label, Modifier.padding(horizontal = 16.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun OrderCard(
    order: OrderSummary,
    sellerMode: Boolean,
    onStatus: (String) -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 1.dp
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("#${order.id.takeLast(6).uppercase()}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                StatusPill(order.status)
            }
            Spacer(Modifier.height(6.dp))
            Text("${order.itemCount} item(s) · ${peso(order.total)}", color = OceanBlue, fontWeight = FontWeight.SemiBold)
            Text(
                "Payment: ${order.paymentMethod.replaceFirstChar { it.uppercase() }} · ${order.paymentStatus.replace('_', ' ')}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (order.pickupLabel.isNotBlank()) {
                Text(
                    "Pickup: ${order.pickupLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (sellerMode) {
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    when (order.status) {
                        "pending" -> SmallAction("Accept") { onStatus("processing") }
                        "processing" -> SmallAction("Ready") { onStatus("ready") }
                        "ready" -> SmallAction("Complete") { onStatus("completed") }
                    }
                }
                if (order.paymentMethod == "gcash" && order.paymentStatus == "awaiting_verification") {
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onApprove,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.tertiary)
                        ) { Text("Approve GCash") }
                        OutlinedButton(onClick = onReject) { Text("Reject") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(status: String) {
    val color = when (status) {
        "completed" -> MaterialTheme.colorScheme.tertiary
        "cancelled", "rejected" -> MaterialTheme.colorScheme.error
        "ready" -> SunsetOrange
        else -> OceanBlue
    }
    Surface(color = color.copy(alpha = 0.15f), shape = RoundedCornerShape(50)) {
        Text(
            status.replace('_', ' ').replaceFirstChar { it.uppercase() },
            Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            color = color,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun SmallAction(label: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick) { Text(label) }
}
