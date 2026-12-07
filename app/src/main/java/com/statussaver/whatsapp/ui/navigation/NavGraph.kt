package com.statussaver.whatsapp.ui.navigation

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.statussaver.whatsapp.model.StatusMedia
import com.statussaver.whatsapp.ui.main.HomeScreen
import com.statussaver.whatsapp.ui.main.MainViewModel
import com.statussaver.whatsapp.ui.preview.MediaPreviewScreen
import com.statussaver.whatsapp.ui.settings.SettingsScreen

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Preview : Screen("preview")
    object Settings : Screen("settings")
}

@Composable
fun NavGraph(
    viewModel: MainViewModel,
    navController: NavHostController = rememberNavController()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var selectedMedia: StatusMedia? = null

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(Screen.Home.route) {
            HomeScreen(
                uiState = uiState,
                onFolderSelected = { uri -> viewModel.saveFolderUri(uri) },
                onRefresh = { viewModel.loadStatuses() },
                onFilterSelected = { filter -> viewModel.setFilter(filter) },
                onSaveMedia = { media ->
                    viewModel.saveMedia(media) { success, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                onShareAnywhere = { media -> viewModel.shareMediaAnywhere(media) },
                onShareWhatsApp = { media -> viewModel.shareMediaToWhatsApp(media) },
                onMediaClick = { media ->
                    selectedMedia = media
                    navController.navigate(Screen.Preview.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }
        composable(Screen.Preview.route) {
            selectedMedia?.let { media ->
                MediaPreviewScreen(
                    media = media,
                    onBackClick = { navController.popBackStack() },
                    onSaveClick = { m ->
                        viewModel.saveMedia(m) { success, msg ->
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    },
                    onShareAnywhereClick = { m -> viewModel.shareMediaAnywhere(m) },
                    onShareWhatsAppClick = { m -> viewModel.shareMediaToWhatsApp(m) }
                )
            }
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                folderUri = uiState.folderUri,
                onFolderSelected = { uri -> viewModel.saveFolderUri(uri) },
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
