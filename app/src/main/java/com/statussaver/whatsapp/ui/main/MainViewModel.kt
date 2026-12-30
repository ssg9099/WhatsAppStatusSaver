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
import com.statussaver.whatsapp.domain.Result
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow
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
    val selectedIds: Set<String> = emptySet(),
    val savedNames: Set<String> = emptySet(),
    val savingNames: Set<String> = emptySet(),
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
    private val messages = Channel<Int>(Channel.CONFLATED)
    val feedback = messages.receiveAsFlow()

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
                    loadStatuses(showLoadingIndicator = false, checkGallery = false)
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

    fun loadStatuses(showLoadingIndicator: Boolean = true, checkGallery: Boolean = true) {
        viewModelScope.launch {
            if (showLoadingIndicator || _uiState.value.statuses.isEmpty()) {
                _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            }
            try {
                val folderUri = _uiState.value.folderUri
                val statuses = repository.getStatuses(folderUri)
                val before = _uiState.value.savedNames
                val gallery = if (checkGallery) repository.savedNames() else null
                _uiState.update { state ->
                    // Retain saves that finished while MediaStore was being queried.
                    val saved = if (gallery is Result.Success) {
                        gallery.value + (state.savedNames - before)
                    } else state.savedNames
                    state.copy(
                        statuses = statuses,
                        selectedIds = state.selectedIds.filterTo(mutableSetOf()) { id ->
                            statuses.any { it.id == id }
                        },
                        savedNames = saved,
                        isLoading = false,
                        errorMessage = null
                    )
                }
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
        _uiState.update { it.copy(filter = filter, selectedIds = emptySet()) }
    }

    fun toggleSelection(media: StatusMedia) {
        _uiState.update {
            val ids = it.selectedIds
            it.copy(selectedIds = if (media.id in ids) ids - media.id else ids + media.id)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedIds = emptySet()) }
    }

    private fun selectedMedia(): List<StatusMedia> {
        val state = uiState.value
        return state.statuses.filter { it.id in state.selectedIds }
    }

    fun saveSelected() {
        saveBatch(selectedMedia())
        clearSelection()
    }

    fun saveMedia(media: StatusMedia) = saveBatch(listOf(media))

    private fun saveBatch(items: List<StatusMedia>) {
        val state = uiState.value
        val pending = items.filter {
            it.galleryName !in state.savedNames && it.galleryName !in state.savingNames
        }
        if (pending.isEmpty()) return
        _uiState.update { it.copy(savingNames = it.savingNames + pending.map(StatusMedia::galleryName)) }
        viewModelScope.launch {
            var failed = false
            for (media in pending) {
                val success = repository.saveMediaToGallery(media) is Result.Success
                if (!success) failed = true
                _uiState.update {
                    it.copy(
                        savingNames = it.savingNames - media.galleryName,
                        savedNames = if (success) it.savedNames + media.galleryName else it.savedNames
                    )
                }
            }
            messages.send(if (failed) R.string.save_failed else R.string.save_success)
        }
    }

    fun shareSelected() {
        if (reportShare(repository.shareMediaAnywhere(selectedMedia()))) clearSelection()
    }

    fun shareMediaAnywhere(media: StatusMedia) {
        reportShare(repository.shareMediaAnywhere(listOf(media)))
    }

    fun shareMediaToWhatsApp(media: StatusMedia) {
        reportShare(repository.shareMediaToWhatsApp(media))
    }

    private fun reportShare(result: Result<Unit>): Boolean {
        if (result is Result.Failure) messages.trySend(R.string.share_failed)
        return result is Result.Success
    }
}