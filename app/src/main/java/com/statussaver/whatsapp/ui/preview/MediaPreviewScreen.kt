@file:OptIn(ExperimentalMaterial3Api::class)

package com.statussaver.whatsapp.ui.preview

import android.view.LayoutInflater
import android.view.View
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.statussaver.whatsapp.ui.theme.GalleryIconSize
import com.statussaver.whatsapp.ui.theme.GallerySpacing
import com.statussaver.whatsapp.ui.theme.GalleryStroke
import com.statussaver.whatsapp.ui.theme.PreviewActionPadding
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import androidx.media3.ui.R as Media3R
import coil.compose.AsyncImage
import coil.decode.VideoFrameDecoder
import coil.request.ImageRequest
import com.statussaver.whatsapp.R
import com.statussaver.whatsapp.model.StatusMedia

@Composable
fun MediaPreviewScreen(
    statuses: List<StatusMedia>,
    initialIndex: Int = 0,
    snackbar: SnackbarHostState,
    savedNames: Set<String>,
    savingNames: Set<String>,
    onBackClick: () -> Unit,
    onSaveClick: (StatusMedia) -> Unit,
    onShareAnywhereClick: (StatusMedia) -> Unit,
    onShareWhatsAppClick: (StatusMedia) -> Unit
) {
    val context = LocalContext.current
    val safeInitialIndex = remember(initialIndex, statuses) {
        initialIndex.coerceIn(0, (statuses.size - 1).coerceAtLeast(0))
    }
    val pagerState = rememberPagerState(
        initialPage = safeInitialIndex,
        pageCount = { statuses.size }
    )

    val currentMedia = remember(pagerState.currentPage, statuses) {
        statuses.getOrNull(pagerState.currentPage)
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = {
                    val titleText = currentMedia?.let {
                        val mediaType = if (it.isVideo) stringResource(R.string.video_preview) else stringResource(R.string.photo_preview)
                        if (statuses.size > 1) {
                            stringResource(
                                R.string.preview_position,
                                mediaType,
                                pagerState.currentPage + 1,
                                statuses.size
                            )
                        } else {
                            mediaType
                        }
                    } ?: stringResource(R.string.preview)
                    Text(titleText, color = MaterialTheme.colorScheme.onBackground, fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = MaterialTheme.colorScheme.onBackground)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        bottomBar = {
            currentMedia?.let { media ->
                val saved = media.galleryName in savedNames
                val saving = media.galleryName in savingNames
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(PreviewActionPadding),
                        horizontalArrangement = Arrangement.spacedBy(GallerySpacing),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = { onSaveClick(media) },
                            enabled = !saved && !saving,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(PreviewActionPadding)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                if (saving) {
                                    CircularProgressIndicator(
                                        Modifier.size(GalleryIconSize),
                                        strokeWidth = GalleryStroke,
                                        color = LocalContentColor.current
                                    )
                                } else {
                                    Icon(
                                        if (saved) Icons.Default.Check else Icons.Default.Download,
                                        null, Modifier.size(GalleryIconSize)
                                    )
                                }
                                Text(stringResource(if (saved) R.string.saved else R.string.save))
                            }
                        }
                        TextButton(
                            onClick = { onShareAnywhereClick(media) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(PreviewActionPadding)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Share, null, Modifier.size(GalleryIconSize))
                                Text(stringResource(R.string.share))
                            }
                        }
                        TextButton(
                            onClick = { onShareWhatsAppClick(media) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(PreviewActionPadding)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.AutoMirrored.Filled.Send, null, Modifier.size(GalleryIconSize))
                                Text(stringResource(R.string.whatsapp_label))
                            }
                        }
                    }
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { paddingValues ->
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) { page ->
            val media = statuses.getOrNull(page) ?: return@HorizontalPager
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (media.isVideo) {
                    val isCurrentPage = pagerState.currentPage == page
                    if (isCurrentPage) {
                        val exoPlayer = remember(media.uri) {
                            ExoPlayer.Builder(context).build().apply {
                                setMediaItem(MediaItem.fromUri(media.uri))
                                prepare()
                                playWhenReady = true
                            }
                        }

                        DisposableEffect(exoPlayer) {
                            onDispose {
                                exoPlayer.release()
                            }
                        }

                        val zoom = remember(exoPlayer) { MediaZoomState() }
                        var playerView by remember { mutableStateOf<PlayerView?>(null) }
                        AndroidView(
                            factory = { ctx ->
                                val view = LayoutInflater.from(ctx)
                                    .inflate(R.layout.preview_video_player, null) as PlayerView
                                // Leave buttons and the seek bar clickable. Compose handles
                                // taps on the video to distinguish single and double taps.
                                view.isClickable = false
                                playerView = view
                                val frame = view.findViewById<View>(Media3R.id.exo_content_frame)
                                frame.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                                    zoom.resize(mediaSize = Size(v.width.toFloat(), v.height.toFloat()))
                                }
                                view
                            },
                            modifier = Modifier
                                .fillMaxSize()
                                .mediaZoomGestures(zoom) { playerView?.performClick() }
                                .semantics {
                                    onClick {
                                        playerView?.performClick()
                                        true
                                    }
                                },
                            onRelease = { it.player = null },
                            update = { view ->
                                view.player = exoPlayer
                                val frame = view.findViewById<View>(Media3R.id.exo_content_frame)
                                frame.scaleX = zoom.scale
                                frame.scaleY = zoom.scale
                                frame.translationX = zoom.offset.x
                                frame.translationY = zoom.offset.y
                            }
                        )
                    } else {
                        val model = remember(media) {
                            ImageRequest.Builder(context)
                                .data(media.uri)
                                .decoderFactory(VideoFrameDecoder.Factory())
                                .crossfade(true)
                                .build()
                        }
                        AsyncImage(
                            model = model,
                            contentDescription = media.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit
                        )
                    }
                } else {
                    val zoom = remember(media.uri) { MediaZoomState() }
                    AsyncImage(
                        model = media.uri,
                        contentDescription = media.name,
                        onSuccess = { zoom.resize(mediaSize = it.painter.intrinsicSize) },
                        modifier = Modifier.fillMaxSize().photoZoom(zoom),
                        contentScale = ContentScale.Fit
                    )
                }
            }
        }
    }
}
