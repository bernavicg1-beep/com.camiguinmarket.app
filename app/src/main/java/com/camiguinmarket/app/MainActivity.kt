package com.camiguinmarket.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.camiguinmarket.app.ui.CamiguinRoot
import com.camiguinmarket.app.ui.theme.CamiguinMarketTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CamiguinMarketTheme {
                CamiguinRoot()
            }
        }
    }
}
