package com.statussaver.whatsapp.ui.main

import android.app.Application
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import java.io.IOException
import com.statussaver.whatsapp.R
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.statussaver.whatsapp.data.datastore.PreferencesManager
import com.statussaver.whatsapp.data.repository.StatusRepository
import com.statussaver.whatsapp.model.StatusMedia
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class StatusFilter {
    ALL, PHOTOS, VIDEOS
}

data class MainUiState(
    val folderUri: String? = null,
    val statuses: List<StatusMedia> = emptyList(),
    val isLoading: Boolean = false,
    val filter: StatusFilter = StatusFilter.ALL,
    @StringRes val errorMessage: Int? = null,
    val showLanguagePicker: Boolean? = null,
    val isDarkTheme: Boolean = true
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferencesManager = PreferencesManager(application)
    private val repository = StatusRepository(application)

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val showPicker = try {
                AppCompatDelegate.getApplicationLocales().isEmpty &&
                    preferencesManager.needsLanguageSelection()
            } catch (_: IOException) {
                false
            }
            _uiState.update { it.copy(showLanguagePicker = showPicker) }
        }

        viewModelScope.launch {
            preferencesManager.darkThemeFlow.collect { isDark ->
                _uiState.update { it.copy(isDarkTheme = isDark) }
            }
        }

        viewModelScope.launch {
            preferencesManager.statusFolderUriFlow.collect { uriStr ->
                _uiState.update { it.copy(folderUri = uriStr) }
                if (!uriStr.isNullOrBlank()) {
                    loadStatuses(showLoadingIndicator = true)
                }
            }
        }

        // Periodic auto-refresh every 5 seconds so new statuses are auto-loaded silently
        viewModelScope.launch {
            while (isActive) {
                delay(5000)
                val uri = _uiState.value.folderUri
                if (!uri.isNullOrBlank()) {
                    loadStatuses(showLoadingIndicator = false)
                }
            }
        }
    }

    fun saveFolderUri(uri: Uri, grantPersistable: Boolean = true) {
        viewModelScope.launch {
            val context = getApplication<Application>()
            if (grantPersistable) {
                try {
                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    context.contentResolver.takePersistableUriPermission(uri, flags)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
            preferencesManager.saveStatusFolderUri(uri.toString())
            loadStatuses(showLoadingIndicator = true)
        }
    }

    fun loadStatuses(showLoadingIndicator: Boolean = true) {
        viewModelScope.launch {
            if (showLoadingIndicator || _uiState.value.statuses.isEmpty()) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            try {
                val folderUri = _uiState.value.folderUri
                val statuses = repository.getStatuses(folderUri)
                _uiState.update { it.copy(statuses = statuses, isLoading = false, errorMessage = null) }
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, errorMessage = R.string.load_failed) }
            }
        }
    }

    fun confirmLanguage() {
        _uiState.update { it.copy(showLanguagePicker = false) }
        viewModelScope.launch {
            try {
                preferencesManager.confirmLanguage()
            } catch (_: IOException) {
                // The selection still applies for this session.
            }
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch {
            preferencesManager.saveDarkTheme(enabled)
        }
    }

    fun setFilter(filter: StatusFilter) {
        _uiState.update { it.copy(filter = filter) }
    }

    fun saveMedia(media: StatusMedia, onResult: (Boolean, Int) -> Unit) {
        viewModelScope.launch {
            val success = repository.saveMediaToGallery(getApplication(), media)
            if (success) {
                onResult(true, R.string.save_success)
            } else {
                onResult(false, R.string.save_failed)
            }
        }
    }

    fun shareMediaAnywhere(media: StatusMedia) {
        repository.shareMediaAnywhere(getApplication(), media)
    }

    fun shareMediaToWhatsApp(media: StatusMedia) {
        repository.shareMediaToWhatsApp(getApplication(), media)
    }
}
