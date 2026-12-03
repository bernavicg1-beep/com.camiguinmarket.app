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
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.camiguinmarket.app.ui.theme.SunsetOrange

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageScreen(viewModel: MarketViewModel, onBack: () -> Unit) {
    val state by viewModel.storage.collectAsState()
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(Unit) { viewModel.loadStorage() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Storage monitor") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.loadStorage() }) {
                        Icon(Icons.Outlined.Refresh, contentDescription = "Refresh")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        when {
            state.loading && state.stats.isEmpty() -> LoadingState("Checking Cloudinary and R2…")
            state.error != null && state.stats.isEmpty() -> ErrorState(state.error.orEmpty()) { viewModel.loadStorage() }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        "Cloudinary stores optimized product photos. Cloudflare R2 stores originals, videos and other media. Usage is read by the storage-monitor Function.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.stats.isEmpty()) {
                    item { EmptyState("No usage reported", "Deploy the storage-monitor Function to see live meters.") }
                }
                items(state.stats, key = { it.provider }) { stat ->
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 1.dp
                    ) {
                        Column(Modifier.fillMaxWidth().padding(16.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(stat.provider, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("${stat.percent.toInt()}%", color = if (stat.percent > 85) MaterialTheme.colorScheme.error else OceanBlue)
                            }
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { stat.percent / 100f },
                                modifier = Modifier.fillMaxWidth(),
                                color = if (stat.percent > 85) SunsetOrange else OceanBlue
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "${"%.1f".format(stat.usedMb)} MB of ${"%.1f".format(stat.capacityMb)} MB",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (stat.creditsCapacity > 0) {
                                Text(
                                    "Credits: ${"%.1f".format(stat.creditsUsed)} / ${"%.1f".format(stat.creditsCapacity)}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (stat.percent > 85) {
                                Text(
                                    "Near capacity — clean eligible old data below.",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(8.dp))
                    Text("Clean old data", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "Expired products and eligible records around 30 days old. Sellers get a 7-day grace period and can cancel. Orphaned media waits 7 days in quarantine. Active orders, disputes and payment records are protected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (state.candidates.isEmpty()) {
                    item { Text("Nothing is eligible for cleanup right now.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                } else {
                    items(state.candidates, key = { it.id }) { candidate ->
                        Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface) {
                            Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(
                                    checked = candidate.id in selected,
                                    onCheckedChange = {
                                        selected = if (it) selected + candidate.id else selected - candidate.id
                                    }
                                )
                                Column(Modifier.weight(1f)) {
                                    Text(candidate.label, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "${candidate.type} · eligible ${candidate.eligibleAt}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { viewModel.runCleanup(selected.toList(), false) },
                                enabled = selected.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                            ) { Text("Clean selected") }
                            OutlinedButton(
                                onClick = { viewModel.runCleanup(selected.toList(), true) },
                                enabled = selected.isNotEmpty()
                            ) { Text("Cancel grace") }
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
                item {
                    TextButton(onClick = { selected = state.candidates.map { it.id }.toSet() }) {
                        Text("Select all eligible")
                    }
                }
            }
        }
    }
}
