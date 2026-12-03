package com.camiguinmarket.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.camiguinmarket.app.ui.MarketViewModel
import com.camiguinmarket.app.ui.components.ComHeroBackground
import com.camiguinmarket.app.ui.theme.NavyBlue
import com.camiguinmarket.app.ui.theme.OceanBlue
import com.camiguinmarket.app.ui.theme.SunsetOrange
import com.camiguinmarket.app.ui.theme.WhiteSand

@Composable
fun SplashScreen() {
    Box(Modifier.fillMaxSize()) {
        ComHeroBackground()
        Column(
            Modifier.fillMaxSize().padding(40.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(color = SunsetOrange, shape = RoundedCornerShape(50)) {
                Text(
                    "COM",
                    Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    color = NavyBlue,
                    fontWeight = FontWeight.Black,
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Spacer(Modifier.height(18.dp))
            Text("Camiguin Market", style = MaterialTheme.typography.displaySmall, color = WhiteSand)
            Spacer(Modifier.height(6.dp))
            Text(
                "Shop Local. Support Camiguin.",
                style = MaterialTheme.typography.titleMedium,
                color = WhiteSand.copy(alpha = 0.92f)
            )
            Spacer(Modifier.height(28.dp))
            CircularProgressIndicator(color = SunsetOrange)
        }
    }
}

@Composable
fun AuthScreen(viewModel: MarketViewModel) {
    val loading by viewModel.authLoading.collectAsState()
    val error by viewModel.authError.collectAsState()
    var mode by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    Box(Modifier.fillMaxSize()) {
        ComHeroBackground()
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 44.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Text("CAMIGUIN\nMARKET", style = MaterialTheme.typography.displaySmall, color = WhiteSand)
            Text(
                "Shop Local. Support Camiguin.",
                style = MaterialTheme.typography.titleMedium,
                color = WhiteSand.copy(alpha = 0.9f)
            )
            Spacer(Modifier.height(22.dp))
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = WhiteSand,
                shadowElevation = 12.dp
            ) {
                Column(Modifier.padding(22.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AuthTab("Sign in", mode == 0) { mode = 0 }
                        AuthTab("Create account", mode == 1) { mode = 1 }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        when (mode) {
                            1 -> "Join the island marketplace"
                            2 -> "Reset your password"
                            else -> "Welcome back"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyBlue
                    )
                    Spacer(Modifier.height(12.dp))

                    if (mode == 1) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Full name") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(Modifier.height(10.dp))
                    }
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Next
                        )
                    )
                    if (mode != 2) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text("Password") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = ImeAction.Done
                            )
                        )
                    }

                    if (error != null) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            error.orEmpty(),
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            when (mode) {
                                0 -> viewModel.login(email, password)
                                1 -> viewModel.register(name, email, password)
                                else -> viewModel.recoverPassword(email)
                            }
                        },
                        enabled = !loading,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = OceanBlue)
                    ) {
                        if (loading) {
                            CircularProgressIndicator(
                                modifier = Modifier.height(20.dp),
                                color = WhiteSand,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                when (mode) {
                                    1 -> "Create account"
                                    2 -> "Send reset link"
                                    else -> "Sign in"
                                }
                            )
                        }
                    }
                    if (mode == 0) {
                        TextButton(onClick = { mode = 2 }) {
                            Text("Forgot password?", color = OceanBlue)
                        }
                    } else {
                        TextButton(onClick = { mode = 0 }) {
                            Text("Back to sign in", color = OceanBlue)
                        }
                    }
                }
            }
            Spacer(Modifier.height(30.dp))
        }
    }
}

@Composable
private fun AuthTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) NavyBlue else Color(0xFFE6F3F8),
        contentColor = if (selected) WhiteSand else NavyBlue
    ) {
        Text(
            label,
            Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge
        )
    }
}
