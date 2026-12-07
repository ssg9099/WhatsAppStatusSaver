@file:OptIn(ExperimentalMaterial3Api::class)

package com.statussaver.whatsapp.ui.main

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.decode.VideoFrameDecoder
import com.statussaver.whatsapp.model.StatusMedia
import com.statussaver.whatsapp.ui.theme.*

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onFolderSelected: (Uri) -> Unit,
    onRefresh: () -> Unit,
    onFilterSelected: (StatusFilter) -> Unit,
    onSaveMedia: (StatusMedia) -> Unit,
    onShareAnywhere: (StatusMedia) -> Unit,
    onShareWhatsApp: (StatusMedia) -> Unit,
    onMediaClick: (StatusMedia) -> Unit,
    onSettingsClick: () -> Unit
) {
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.data?.let { uri ->
                onFolderSelected(uri)
            }
        }
    }

    val launchFolderPicker = {
        val initialUri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3AAndroid%2Fmedia%2Fcom.whatsapp%2FWhatsApp%2FMedia%2F.Statuses")
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            putExtra("android.provider.extra.INITIAL_URI", initialUri)
        }
        folderPickerLauncher.launch(intent)
    }

    val filteredStatuses = remember(uiState.statuses, uiState.filter) {
        when (uiState.filter) {
            StatusFilter.ALL -> uiState.statuses
            StatusFilter.PHOTOS -> uiState.statuses.filter { !it.isVideo }
            StatusFilter.VIDEOS -> uiState.statuses.filter { it.isVideo }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Status Saver", color = PrimaryText, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface),
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = PrimaryAccent)
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = SecondaryText)
                    }
                }
            )
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Filter Tabs
            if (!uiState.folderUri.isNullOrBlank()) {
                ScrollableTabRow(
                    selectedTabIndex = uiState.filter.ordinal,
                    containerColor = DarkSurface,
                    contentColor = PrimaryAccent,
                    edgePadding = 16.dp
                ) {
                    Tab(
                        selected = uiState.filter == StatusFilter.ALL,
                        onClick = { onFilterSelected(StatusFilter.ALL) },
                        text = { Text("All (${uiState.statuses.size})", color = if (uiState.filter == StatusFilter.ALL) PrimaryAccent else SecondaryText) }
                    )
                    Tab(
                        selected = uiState.filter == StatusFilter.PHOTOS,
                        onClick = { onFilterSelected(StatusFilter.PHOTOS) },
                        text = { Text("Photos (${uiState.statuses.count { !it.isVideo }})", color = if (uiState.filter == StatusFilter.PHOTOS) PrimaryAccent else SecondaryText) }
                    )
                    Tab(
                        selected = uiState.filter == StatusFilter.VIDEOS,
                        onClick = { onFilterSelected(StatusFilter.VIDEOS) },
                        text = { Text("Videos (${uiState.statuses.count { it.isVideo }})", color = if (uiState.filter == StatusFilter.VIDEOS) PrimaryAccent else SecondaryText) }
                    )
                }
            }

            // Content Body
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                if (uiState.folderUri.isNullOrBlank()) {
                    // Not connected state
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "WhatsApp status folder is not connected.",
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            color = PrimaryText
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Tap below to grant access to the WhatsApp Status folder (Android/media/com.whatsapp/WhatsApp/Media/.Statuses).",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = SecondaryText
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { launchFolderPicker() },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                        ) {
                            Text("Grant Folder Access", color = DarkBackground, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                    }
                } else if (uiState.isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = PrimaryAccent
                    )
                } else if (filteredStatuses.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "No statuses found",
                            style = MaterialTheme.typography.titleLarge,
                            color = PrimaryText
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Make sure WhatsApp statuses have been viewed recently on your device.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = SecondaryText
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(containerColor = DarkCard)
                        ) {
                            Text("Refresh", color = PrimaryText)
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredStatuses, key = { it.id }) { media ->
                            StatusCard(
                                media = media,
                                onClick = { onMediaClick(media) },
                                onSave = { onSaveMedia(media) },
                                onShareAnywhere = { onShareAnywhere(media) },
                                onShareWhatsApp = { onShareWhatsApp(media) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusCard(
    media: StatusMedia,
    onClick: () -> Unit,
    onSave: () -> Unit,
    onShareAnywhere: () -> Unit,
    onShareWhatsApp: () -> Unit
) {
    val context = LocalContext.current
    val model = remember(media) {
        if (media.isVideo) {
            ImageRequest.Builder(context)
                .data(media.uri)
                .decoderFactory(VideoFrameDecoder.Factory())
                .crossfade(true)
                .build()
        } else {
            media.uri
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.72f),
        colors = CardDefaults.cardColors(containerColor = DarkCard),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clickable(onClick = onClick)
            ) {
                AsyncImage(
                    model = model,
                    contentDescription = media.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                if (media.isVideo) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .align(Alignment.Center)
                            .background(DarkBackground.copy(alpha = 0.6f), shape = MaterialTheme.shapes.small),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play Video",
                            tint = PrimaryAccent
                        )
                    }
                }
            }

            // Bottom action bar with 3 buttons: Save, Share Anywhere, Share on WhatsApp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DarkSurface)
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSave,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Save to Gallery",
                        tint = PrimaryAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onShareAnywhere,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Anywhere",
                        tint = PrimaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = onShareWhatsApp,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Share on WhatsApp",
                        tint = PrimaryAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
