package com.statussaver.whatsapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.statussaver.whatsapp.ui.navigation.NavGraph
import com.statussaver.whatsapp.ui.main.MainViewModel
import com.statussaver.whatsapp.ui.theme.WhatsAppStatusSaverTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WhatsAppStatusSaverTheme {
                val viewModel: MainViewModel = viewModel()
                NavGraph(viewModel = viewModel)
            }
        }
    }
}
