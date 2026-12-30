package com.statussaver.whatsapp

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.statussaver.whatsapp.ui.settings.LanguagePickerDialog
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.statussaver.whatsapp.ui.navigation.NavGraph
import com.statussaver.whatsapp.ui.main.MainViewModel
import com.statussaver.whatsapp.ui.theme.WhatsAppStatusSaverTheme

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsState()
            WhatsAppStatusSaverTheme(isDarkTheme = uiState.isDarkTheme) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    when (uiState.showLanguagePicker) {
                        null -> Unit
                        true -> {
                            var language by rememberSaveable { mutableStateOf("") }
                            LanguagePickerDialog(
                                language = language,
                                onLanguageChanged = { language = it },
                                onConfirm = {
                                    viewModel.confirmLanguage()
                                    AppCompatDelegate.setApplicationLocales(
                                        LocaleListCompat.forLanguageTags(language)
                                    )
                                },
                                onBack = { finish() }
                            )
                        }
                        false -> NavGraph(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
