package com.statussaver.whatsapp.ui.preview

import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.statussaver.whatsapp.R
import com.statussaver.whatsapp.model.StatusMedia
import com.statussaver.whatsapp.ui.main.StatusFilter
import com.statussaver.whatsapp.ui.theme.*

private val RealPhotoDrawables = listOf(
    R.drawable.sample_mountain,
    R.drawable.sample_tea,
    R.drawable.sample_river,
    R.drawable.sample_animal,
    R.drawable.sample_beach,
    R.drawable.sample_waterfall
)

@Composable
fun RealPhotoMediaThumbnail(index: Int, isVideo: Boolean) {
    val drawableRes = RealPhotoDrawables[index % RealPhotoDrawables.size]
    Box(modifier = Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = stringResource(R.string.status_photo),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        if (isVideo) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .align(Alignment.Center)
                    .background(DarkBackground.copy(alpha = 0.65f), shape = MaterialTheme.shapes.small),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = stringResource(R.string.play_video),
                    tint = PrimaryAccent,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockHomeScreen(filter: StatusFilter) {
    val sampleStatuses = listOf(
        StatusMedia("1", Uri.EMPTY, "mountain_landscape.jpg", "image/jpeg", 1700000000000L, 1024000L, isVideo = false),
        StatusMedia("2", Uri.EMPTY, "hot_tea_coffee.mp4", "video/mp4", 1700000050000L, 5024000L, isVideo = true),
        StatusMedia("3", Uri.EMPTY, "river_valley.jpg", "image/jpeg", 1700000100000L, 2024000L, isVideo = false),
        StatusMedia("4", Uri.EMPTY, "wildlife_animal.mp4", "video/mp4", 1700000150000L, 4024000L, isVideo = true),
        StatusMedia("5", Uri.EMPTY, "sunset_beach.jpg", "image/jpeg", 1700000200000L, 3024000L, isVideo = false),
        StatusMedia("6", Uri.EMPTY, "waterfall_nature.jpg", "image/jpeg", 1700000250000L, 1524000L, isVideo = false)
    )

    val filtered = when (filter) {
        StatusFilter.ALL -> sampleStatuses
        StatusFilter.PHOTOS -> sampleStatuses.filter { !it.isVideo }
        StatusFilter.VIDEOS -> sampleStatuses.filter { it.isVideo }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), color = PrimaryText, fontWeight = FontWeight.Bold, fontSize = 22.sp) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface),
                actions = {
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Refresh, contentDescription = stringResource(R.string.refresh), tint = PrimaryAccent)
                    }
                    IconButton(onClick = {}) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings), tint = SecondaryText)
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
            TabRow(
                selectedTabIndex = filter.ordinal,
                containerColor = DarkSurface,
                contentColor = PrimaryAccent
            ) {
                Tab(
                    selected = filter == StatusFilter.ALL,
                    onClick = {},
                    text = { Text(stringResource(R.string.all_count, 6), color = if (filter == StatusFilter.ALL) PrimaryAccent else SecondaryText, fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = filter == StatusFilter.PHOTOS,
                    onClick = {},
                    text = { Text(stringResource(R.string.photos_count, 4), color = if (filter == StatusFilter.PHOTOS) PrimaryAccent else SecondaryText, fontWeight = FontWeight.SemiBold) }
                )
                Tab(
                    selected = filter == StatusFilter.VIDEOS,
                    onClick = {},
                    text = { Text(stringResource(R.string.videos_count, 2), color = if (filter == StatusFilter.VIDEOS) PrimaryAccent else SecondaryText, fontWeight = FontWeight.SemiBold) }
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filtered) { media ->
                    val index = sampleStatuses.indexOf(media)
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
                            ) {
                                RealPhotoMediaThumbnail(index = index, isVideo = media.isVideo)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(DarkSurface)
                                    .padding(horizontal = 2.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {}, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Default.Save, contentDescription = stringResource(R.string.save), tint = PrimaryAccent, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = {}, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.Default.Share, contentDescription = stringResource(R.string.share), tint = PrimaryText, modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = {}, modifier = Modifier.size(30.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.repost), tint = PrimaryAccent, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockPreviewScreen(sceneIndex: Int, isVideo: Boolean) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.preview_position, stringResource(if (isVideo) R.string.video_preview else R.string.photo_preview), if (isVideo) 2 else 1, 6), color = PrimaryText, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {}) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = PrimaryText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        bottomBar = {
            Surface(
                color = DarkSurface,
                tonalElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = {},
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            tint = DarkBackground,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.save),
                            color = DarkBackground,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }

                    Button(
                        onClick = {},
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkCard),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = PrimaryText,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.share),
                            color = PrimaryText,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }

                    Button(
                        onClick = {},
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = DarkCard),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            tint = PrimaryAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.repost),
                            color = PrimaryAccent,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            RealPhotoMediaThumbnail(index = sceneIndex, isVideo = isVideo)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MockSettingsScreen() {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings), color = PrimaryText, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = {}) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back), tint = PrimaryText)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = DarkSurface)
            )
        },
        containerColor = DarkBackground
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.status_folder),
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryText,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.status_path),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Button(
                        onClick = {},
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryAccent)
                    ) {
                        Text(stringResource(R.string.connected), color = DarkBackground, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = DarkCard),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.about_app),
                        style = MaterialTheme.typography.titleLarge,
                        color = PrimaryText,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.about_version),
                        style = MaterialTheme.typography.bodyLarge,
                        color = PrimaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.developed_by),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PrimaryAccent
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.about_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SecondaryText
                    )
                }
            }
        }
    }
}

@Preview(name = "PlayStore_1_AllStatuses", device = "spec:width=1080px,height=1920px,dpi=480", showSystemUi = true)
@Composable
fun Screenshot1_AllStatusesPreview() {
    WhatsAppStatusSaverTheme {
        MockHomeScreen(filter = StatusFilter.ALL)
    }
}

@Preview(name = "PlayStore_2_PhotosTab", device = "spec:width=1080px,height=1920px,dpi=480", showSystemUi = true)
@Composable
fun Screenshot2_PhotosTabPreview() {
    WhatsAppStatusSaverTheme {
        MockHomeScreen(filter = StatusFilter.PHOTOS)
    }
}

@Preview(name = "PlayStore_3_FullMediaPreview", device = "spec:width=1080px,height=1920px,dpi=480", showSystemUi = true)
@Composable
fun Screenshot3_FullMediaPreview() {
    WhatsAppStatusSaverTheme {
        MockPreviewScreen(sceneIndex = 1, isVideo = true) // Hot Tea Video Preview
    }
}

@Preview(name = "PlayStore_4_Settings", device = "spec:width=1080px,height=1920px,dpi=480", showSystemUi = true)
@Composable
fun Screenshot4_SettingsPreview() {
    WhatsAppStatusSaverTheme {
        MockSettingsScreen()
    }
}
