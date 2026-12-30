@file:OptIn(ExperimentalMaterial3Api::class)

package com.statussaver.whatsapp.ui.main

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import com.statussaver.whatsapp.ui.theme.GalleryBadgeSize
import com.statussaver.whatsapp.ui.theme.GalleryIconSize
import com.statussaver.whatsapp.ui.theme.GallerySpacing
import com.statussaver.whatsapp.ui.theme.GalleryStroke
import com.statussaver.whatsapp.ui.theme.GalleryTouchTarget
import com.statussaver.whatsapp.ui.theme.PrimaryAccent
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
import androidx.compose.ui.platform.LocalInspectionMode
import com.statussaver.whatsapp.ui.preview.RealPhotoMediaThumbnail
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.decode.GifDecoder
import coil.decode.VideoFrameDecoder
import androidx.compose.ui.res.stringResource
import com.statussaver.whatsapp.R
import com.statussaver.whatsapp.model.StatusMedia
import com.statussaver.whatsapp.ui.theme.FolderExamplePadding
import com.statussaver.whatsapp.ui.theme.WhatsAppStatusSaverTheme

@Composable
fun HomeScreen(
    uiState: MainUiState,
    onFolderSelected: (Uri) -> Unit,
    onRefresh: () -> Unit,
    onAutoRefresh: () -> Unit = {},
    onFilterSelected: (StatusFilter) -> Unit,
    onSaveMedia: (StatusMedia) -> Unit,
    snackbar: SnackbarHostState,
    onToggleSelection: (StatusMedia) -> Unit,
    onClearSelection: () -> Unit,
    onSaveSelected: () -> Unit,
    onShareSelected: () -> Unit,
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

    var showFolderAccessGuide by remember { mutableStateOf(false) }

    val launchFolderPicker = {
        val initialUri = Uri.parse("content://com.android.externalstorage.documents/document/primary%3AAndroid%2Fmedia%2Fcom.whatsapp%2FWhatsApp%2FMedia%2F.Statuses")
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            putExtra("android.provider.extra.INITIAL_URI", initialUri)
        }
        folderPickerLauncher.launch(intent)
    }

    if (showFolderAccessGuide) {
        FolderAccessGuideDialog(
            onContinue = {
                showFolderAccessGuide = false
                launchFolderPicker()
            },
            onDismiss = { showFolderAccessGuide = false }
        )
    }

    val selecting = uiState.selectedIds.isNotEmpty()
    BackHandler(enabled = selecting, onBack = onClearSelection)
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (selecting) stringResource(R.string.selection_count, uiState.selectedIds.size)
                        else stringResource(R.string.app_name),
                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold
                    )
                },
                navigationIcon = {
                    if (selecting) {
                        IconButton(onClick = onClearSelection) {
                            Icon(Icons.Default.Close, stringResource(R.string.cancel))
                        }
                    } else {
                        IconButton(onClick = onSettingsClick) {
                            Icon(Icons.Default.Menu, stringResource(R.string.settings))
                        }
                    }
                },
                actions = {
                    if (selecting) {
                        val canSave = uiState.statuses.any {
                            it.id in uiState.selectedIds && it.galleryName !in uiState.savedNames &&
                                it.galleryName !in uiState.savingNames
                        }
                        IconButton(onClick = onSaveSelected, enabled = canSave) {
                            Icon(Icons.Default.Download, stringResource(R.string.save_to_gallery))
                        }
                        IconButton(onClick = onShareSelected) {
                            Icon(Icons.Default.Share, stringResource(R.string.share_anywhere))
                        }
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
            val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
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
                        text = { Text(stringResource(R.string.all_count, uiState.statuses.size), color = if (uiState.filter == StatusFilter.ALL) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                    )
                    Tab(
                        selected = uiState.filter == StatusFilter.PHOTOS,
                        onClick = { onFilterSelected(StatusFilter.PHOTOS) },
                        text = { Text(stringResource(R.string.photos_count, uiState.statuses.count { !it.isVideo }), color = if (uiState.filter == StatusFilter.PHOTOS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
                    )
                    Tab(
                        selected = uiState.filter == StatusFilter.VIDEOS,
                        onClick = { onFilterSelected(StatusFilter.VIDEOS) },
                        text = { Text(stringResource(R.string.videos_count, uiState.statuses.count { it.isVideo }), color = if (uiState.filter == StatusFilter.VIDEOS) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant) }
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
                        .pointerInput(uiState.filter, rtl, selecting) {
                        if (selecting) return@pointerInput
                        var totalDrag = 0f
                        detectHorizontalDragGestures(
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                totalDrag += if (rtl) -dragAmount else dragAmount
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
                            val enterFromRight = (targetState.ordinal > initialState.ordinal) != rtl
                            val enter = slideInHorizontally(
                                animationSpec = tween(240),
                                initialOffsetX = { width -> if (enterFromRight) width / 6 else -width / 6 }
                            ) + fadeIn(tween(180))
                            val exit = slideOutHorizontally(
                                animationSpec = tween(200),
                                targetOffsetX = { width -> if (enterFromRight) -width / 8 else width / 8 }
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
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.folder_disconnected),
                            style = MaterialTheme.typography.titleLarge,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.folder_instructions, stringResource(R.string.status_path)),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { showFolderAccessGuide = true },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(stringResource(R.string.grant_access), color = MaterialTheme.colorScheme.background, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                        }
                    }
                } else if (uiState.isLoading && uiState.statuses.isEmpty()) {
                    Spacer(modifier = Modifier.fillMaxSize())
                } else if (sectionStatuses.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(uiState.errorMessage ?: R.string.no_statuses),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.empty_hint),
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = onRefresh,
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text(stringResource(R.string.refresh), color = MaterialTheme.colorScheme.onBackground)
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(3),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(GallerySpacing),
                        horizontalArrangement = Arrangement.spacedBy(GallerySpacing),
                        verticalArrangement = Arrangement.spacedBy(GallerySpacing)
                    ) {
                        items(sectionStatuses, key = { it.id }) { media ->
                            StatusCard(
                                media = media,
                                saved = media.galleryName in uiState.savedNames,
                                saving = media.galleryName in uiState.savingNames,
                                selecting = selecting,
                                isSelected = media.id in uiState.selectedIds,
                                onClick = { onMediaClick(media) },
                                onSave = { onSaveMedia(media) },
                                onToggle = { onToggleSelection(media) }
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
private fun FolderAccessGuideDialog(
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.folder_access_guide_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FolderPickerIllustration()
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(R.string.folder_access_guide_message),
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onContinue) {
                Text(stringResource(R.string.continue_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.folder_access_guide_dismiss))
            }
        }
    )
}

@Composable
private fun FolderPickerIllustration() {
    val context = LocalContext.current
    // The original animated example contains an English button label.
    if (LocalConfiguration.current.locales[0].language != "en") {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Text(
                text = stringResource(R.string.folder_access_use_this_folder),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(FolderExamplePadding)
            )
        }
        return
    }
    val imageRequest = remember(context) {
        ImageRequest.Builder(context)
            .data(R.drawable.folder_picker_use_folder_animated)
            .decoderFactory(GifDecoder.Factory())
            .build()
    }
    AsyncImage(
        model = imageRequest,
        contentDescription = stringResource(R.string.folder_access_screenshot_description),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp),
        contentScale = ContentScale.FillBounds
    )
}

@Preview(showBackground = true)
@Composable
private fun FolderAccessGuideDialogPreview() {
    WhatsAppStatusSaverTheme {
        FolderAccessGuideDialog(onContinue = {}, onDismiss = {})
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun StatusCard(
    media: StatusMedia,
    saved: Boolean,
    saving: Boolean,
    selecting: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onSave: () -> Unit,
    onToggle: () -> Unit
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

    val savedLabel = stringResource(R.string.saved)
    val shape = MaterialTheme.shapes.small
    val scrim = Color.Black.copy(alpha = 0.6f)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.75f)
            .then(if (isSelected) Modifier.border(GalleryStroke, PrimaryAccent, shape) else Modifier),
        shape = shape,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .combinedClickable(onClick = if (selecting) onToggle else onClick, onLongClick = onToggle)
                .semantics {
                    if (selecting) selected = isSelected
                    if (saved) stateDescription = savedLabel
                }
        ) {
            if (LocalInspectionMode.current) {
                RealPhotoMediaThumbnail(index = media.id.toIntOrNull() ?: 0, isVideo = false)
            } else {
                AsyncImage(
                    model = model,
                    contentDescription = media.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            if (isSelected) {
                Box(Modifier.matchParentSize().background(PrimaryAccent.copy(alpha = 0.22f)))
            }
            if (media.isVideo) {
                Box(
                    Modifier.align(Alignment.Center).size(GalleryBadgeSize).background(scrim, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PlayArrow, stringResource(R.string.play_video),
                        Modifier.size(GalleryIconSize), tint = Color.White)
                }
            }

            val corner = Modifier.align(Alignment.BottomEnd).size(GalleryTouchTarget)
            if (selecting) {
                Box(corner, contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(GalleryIconSize)
                            .background(if (isSelected) PrimaryAccent else scrim, CircleShape)
                            .border(GalleryStroke, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) Icon(Icons.Default.Check, null, tint = Color.Black)
                    }
                }
            } else {
                AnimatedContent(
                    targetState = saved,
                    modifier = corner.wrapContentSize(),
                    contentAlignment = Alignment.Center,
                    label = "gallerySave"
                ) { complete ->
                    val badge = Modifier.size(GalleryBadgeSize).background(scrim, CircleShape)
                    when {
                        complete -> Box(badge, contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Check, null, Modifier.size(GalleryIconSize), tint = PrimaryAccent)
                        }
                        saving -> Box(badge, contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                Modifier.size(GalleryIconSize), color = Color.White, strokeWidth = GalleryStroke
                            )
                        }
                        else -> IconButton(onClick = onSave, modifier = Modifier.size(GalleryTouchTarget)) {
                            Box(badge, contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Download, stringResource(R.string.save_to_gallery),
                                    Modifier.size(GalleryIconSize), tint = Color.White)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, device = "spec:width=360dp,height=540dp,dpi=160")
@Composable
private fun GalleryPreview() {
    val items = List(6) { index ->
        StatusMedia(
            index.toString(), Uri.EMPTY, "Status $index", "image/jpeg", 0L, 0L, index % 2 == 1
        )
    }
    WhatsAppStatusSaverTheme {
        HomeScreen(
            uiState = MainUiState(
                folderUri = "preview", statuses = items,
                savedNames = setOf(items.first().galleryName)
            ),
            snackbar = remember { SnackbarHostState() },
            onFolderSelected = {}, onRefresh = {}, onFilterSelected = {},
            onSaveMedia = {}, onToggleSelection = {}, onClearSelection = {},
            onSaveSelected = {}, onShareSelected = {}, onMediaClick = {}, onSettingsClick = {}
        )
    }
}