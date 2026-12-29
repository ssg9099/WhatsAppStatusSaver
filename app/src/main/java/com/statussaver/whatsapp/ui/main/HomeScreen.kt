@file:OptIn(ExperimentalMaterial3Api::class)

package com.statussaver.whatsapp.ui.main

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.decode.VideoFrameDecoder
import androidx.compose.ui.res.stringResource
import com.statussaver.whatsapp.R
import com.statussaver.whatsapp.model.StatusMedia

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onFolderSelected: (Uri) -> Unit,
    onRefresh: () -> Unit,
    onAutoRefresh: () -> Unit = {},
    onFilterSelected: (StatusFilter) -> Unit,
    onSaveMedia: (StatusMedia) -> Unit,
    onShareAnywhere: (StatusMedia) -> Unit,
    onShareWhatsApp: (StatusMedia) -> Unit,
    onMediaClick: (StatusMedia) -> Unit,
    onSettingsClick: () -> Unit
) {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                onAutoRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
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

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("StatusSaver", color = MaterialTheme.colorScheme.onBackground, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Default.Menu,
                            contentDescription = stringResource(R.string.settings),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Filter Tabs
            if (!uiState.folderUri.isNullOrBlank()) {
                TabRow(
                    selectedTabIndex = uiState.filter.ordinal,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary
                ) {
                    Tab(
                        selected = uiState.filter == StatusFilter.ALL,
                        onClick = { onFilterSelected(StatusFilter.ALL) },
                        text = { Text("All (${uiState.statuses.size})", color = if (uiState.filter == StatusFilter.ALL) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                    )
                    Tab(
                        selected = uiState.filter == StatusFilter.PHOTOS,
                        onClick = { onFilterSelected(StatusFilter.PHOTOS) },
                        text = { Text("Photos (${uiState.statuses.count { !it.isVideo }})", color = if (uiState.filter == StatusFilter.PHOTOS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                    )
                    Tab(
                        selected = uiState.filter == StatusFilter.VIDEOS,
                        onClick = { onFilterSelected(StatusFilter.VIDEOS) },
                        text = { Text("Videos (${uiState.statuses.count { it.isVideo }})", color = if (uiState.filter == StatusFilter.VIDEOS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                    )
                }
            }

            // Content Body
            PullToRefreshBox(
                isRefreshing = uiState.isLoading,
                onRefresh = onRefresh,
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(uiState.filter) {
                        var totalDrag = 0f
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                totalDrag += dragAmount
                            },
                            onDragEnd = {
                                val filters = StatusFilter.entries
                                val currentIndex = uiState.filter.ordinal
                                if (totalDrag < -60f && currentIndex < filters.lastIndex) {
                                    onFilterSelected(filters[currentIndex + 1])
                                } else if (totalDrag > 60f && currentIndex > 0) {
                                    onFilterSelected(filters[currentIndex - 1])
                                }
                                totalDrag = 0f
                            },
                            onDragCancel = { totalDrag = 0f }
                        )
                        }
                ) {
                    AnimatedContent(
                        targetState = uiState.filter,
                        transitionSpec = {
                            val movingForward = targetState.ordinal > initialState.ordinal
                            val enter = slideInHorizontally(
                                animationSpec = tween(240),
                                initialOffsetX = { width -> if (movingForward) width / 6 else -width / 6 }
                            ) + fadeIn(tween(180))
                            val exit = slideOutHorizontally(
                                animationSpec = tween(200),
                                targetOffsetX = { width -> if (movingForward) -width / 8 else width / 8 }
                            ) + fadeOut(tween(160))
                            enter togetherWith exit
                        },
                        label = "statusSectionTransition"
                    ) { sectionFilter ->
                        val sectionStatuses = remember(uiState.statuses, sectionFilter) {
                            when (sectionFilter) {
                                StatusFilter.ALL -> uiState.statuses
                                StatusFilter.PHOTOS -> uiState.statuses.filter { !it.isVideo }
                                StatusFilter.VIDEOS -> uiState.statuses.filter { it.isVideo }
                            }
                        }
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
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Tap below to grant access to the WhatsApp Status folder (Android/media/com.whatsapp/WhatsApp/Media/.Statuses).",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { launchFolderPicker() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("Grant Folder Access", color = MaterialTheme.colorScheme.background, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                    }
                } else if (uiState.isLoading && uiState.statuses.isEmpty()) {
                    Spacer(modifier = Modifier.fillMaxSize())
                } else if (sectionStatuses.isEmpty()) {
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
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Make sure WhatsApp statuses have been viewed recently on your device.",
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text("Refresh", color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(sectionStatuses, key = { it.id }) { media ->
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
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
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
                            .size(30.dp)
                            .align(Alignment.Center)
                            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.65f), shape = MaterialTheme.shapes.small),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play Video",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Bottom action bar with 3 buttons: Save, Share Anywhere, Share on WhatsApp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSave,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Save to Gallery",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onShareAnywhere,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = "Share Anywhere",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onShareWhatsApp,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Share on WhatsApp",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
