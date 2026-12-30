package com.statussaver.whatsapp.ui.navigation

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.flow.collectLatest
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import com.statussaver.whatsapp.ui.settings.LanguagePickerDialog
import com.statussaver.whatsapp.ui.settings.supportedLanguageTag
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.statussaver.whatsapp.model.StatusMedia
import com.statussaver.whatsapp.ui.main.HomeScreen
import com.statussaver.whatsapp.ui.main.MainViewModel
import com.statussaver.whatsapp.ui.main.StatusFilter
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
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(viewModel, context) {
        viewModel.feedback.collectLatest { message ->
            snackbar.showSnackbar(context.getString(message))
        }
    }
    var selectedMediaIndex by remember { mutableIntStateOf(0) }
    var previewStatuses by remember { mutableStateOf<List<StatusMedia>>(emptyList()) }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route
    ) {
        composable(
            route = Screen.Home.route,
            exitTransition = {
                if (targetState.destination.route == Screen.Settings.route) {
                    slideOutHorizontally(tween(300)) { it }
                } else {
                    ExitTransition.None
                }
            },
            popEnterTransition = {
                if (initialState.destination.route == Screen.Settings.route) {
                    slideInHorizontally(tween(300)) { it }
                } else {
                    EnterTransition.None
                }
            }
        ) {
            HomeScreen(
                uiState = uiState,
                onFolderSelected = { uri -> viewModel.saveFolderUri(uri) },
                onRefresh = { viewModel.loadStatuses(showLoadingIndicator = true) },
                onAutoRefresh = { viewModel.loadStatuses(showLoadingIndicator = false) },
                onFilterSelected = { filter -> viewModel.setFilter(filter) },
                snackbar = snackbar,
                onSaveMedia = viewModel::saveMedia,
                onToggleSelection = viewModel::toggleSelection,
                onClearSelection = viewModel::clearSelection,
                onSaveSelected = viewModel::saveSelected,
                onShareSelected = viewModel::shareSelected,
                onMediaClick = { media ->
                    val filteredList = when (uiState.filter) {
                        StatusFilter.ALL -> uiState.statuses
                        StatusFilter.PHOTOS -> uiState.statuses.filter { !it.isVideo }
                        StatusFilter.VIDEOS -> uiState.statuses.filter { it.isVideo }
                    }
                    val index = filteredList.indexOf(media).coerceAtLeast(0)
                    selectedMediaIndex = index
                    previewStatuses = filteredList
                    navController.navigate(Screen.Preview.route)
                },
                onSettingsClick = {
                    navController.navigate(Screen.Settings.route)
                }
            )
        }
        composable(
            route = Screen.Preview.route,
            enterTransition = {
                fadeIn(tween(220)) + slideInHorizontally(tween(260)) { it / 10 }
            },
            exitTransition = {
                fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 12 }
            },
            popEnterTransition = {
                fadeIn(tween(200)) + slideInHorizontally(tween(240)) { -it / 12 }
            },
            popExitTransition = {
                fadeOut(tween(180)) + slideOutHorizontally(tween(220)) { it / 10 }
            }
        ) {
            if (previewStatuses.isNotEmpty()) {
                MediaPreviewScreen(
                    statuses = previewStatuses,
                    initialIndex = selectedMediaIndex,
                    onBackClick = { navController.popBackStack() },
                    snackbar = snackbar,
                    savedNames = uiState.savedNames,
                    savingNames = uiState.savingNames,
                    onSaveClick = viewModel::saveMedia,
                    onShareAnywhereClick = { m -> viewModel.shareMediaAnywhere(m) },
                    onShareWhatsAppClick = { m -> viewModel.shareMediaToWhatsApp(m) }
                )
            }
        }
        composable(
            route = Screen.Settings.route,
            enterTransition = {
                slideInHorizontally(tween(300)) { -it / 4 }
            },
            popExitTransition = {
                slideOutHorizontally(tween(260)) { -it }
            }
        ) {
            var language by remember {
                mutableStateOf(supportedLanguageTag(AppCompatDelegate.getApplicationLocales()[0]))
            }
            var pendingLanguage by rememberSaveable { mutableStateOf<String?>(null) }
            pendingLanguage?.let { selected ->
                LanguagePickerDialog(
                    language = selected,
                    onLanguageChanged = { pendingLanguage = it },
                    onConfirm = {
                        pendingLanguage = null
                        language = selected
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(selected))
                    },
                    onBack = { pendingLanguage = null },
                    canCancel = true
                )
            }
            SettingsScreen(
                language = language,
                onLanguageClick = { pendingLanguage = language },
                isDarkTheme = uiState.isDarkTheme,
                onDarkThemeChanged = viewModel::setDarkTheme,
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}
