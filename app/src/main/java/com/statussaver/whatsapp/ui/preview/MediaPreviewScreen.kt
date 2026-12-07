@file:OptIn(ExperimentalMaterial3Api::class)

package com.statussaver.whatsapp.ui.preview

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import coil.compose.AsyncImage
import com.statussaver.whatsapp.model.StatusMedia
import com.statussaver.whatsapp.ui.theme.*

@Composable
fun MediaPreviewScreen(
    media: StatusMedia,
    onBackClick: () -> Unit,
    onSaveClick: (StatusMedia) -> Unit,
    onShareAnywhereClick: (StatusMedia) -> Unit,
    onShareWhatsAppClick: (StatusMedia) -> Unit
) {
    val context = LocalContext.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (media.isVideo) "Video Preview" else "Photo Preview", color = PrimaryText) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = PrimaryText)
                    }
                },
                actions = {
                    IconButton(onClick = { onSaveClick(media) }) {
                        Icon(Icons.Default.Save, contentDescription = "Save to Gallery", tint = PrimaryAccent)
                    }
                    IconButton(onClick = { onShareAnywhereClick(media) }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Anywhere", tint = PrimaryText)
                    }
                    IconButton(onClick = { onShareWhatsAppClick(media) }) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Share on WhatsApp", tint = PrimaryAccent)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentAlignment = Alignment.Center
        ) {
            if (media.isVideo) {
                val exoPlayer = remember {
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

                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = true
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                AsyncImage(
                    model = media.uri,
                    contentDescription = media.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Fit
                )
            }
        }
    }
}
