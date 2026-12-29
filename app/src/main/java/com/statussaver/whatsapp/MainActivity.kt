package com.statussaver.whatsapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.statussaver.whatsapp.ui.navigation.NavGraph
import com.statussaver.whatsapp.ui.main.MainViewModel
import com.statussaver.whatsapp.ui.theme.WhatsAppStatusSaverTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()
            WhatsAppStatusSaverTheme(isDarkTheme = uiState.isDarkTheme) {
                NavGraph(viewModel = viewModel)
            }
        }
    }
}
