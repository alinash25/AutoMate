package com.example.automate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.automate.navigation.AutoMateNavHost
import com.example.automate.ui.theme.AutoMateTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        requestLocalNetworkIfNeeded()
        val application = applicationContext as AutoMateApplication
        setContent {
            AutoMateTheme {
                AutoMateNavHost(application = application)
            }
        }
    }
}
