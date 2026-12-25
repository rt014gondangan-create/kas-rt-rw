package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.KasRtApp
import com.example.ui.KasRtViewModel
import com.example.ui.KasRtViewModelFactory
import com.example.ui.theme.KasRtTheme

class MainActivity : ComponentActivity() {
    private val viewModel: KasRtViewModel by viewModels {
        val container = (application as KasRtApplication).container
        KasRtViewModelFactory(
            repository = container.repository,
            settingsRepository = container.settingsRepository,
            networkMonitor = container.networkMonitor
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            KasRtTheme {
                KasRtApp(viewModel = viewModel)
            }
        }
    }
}
