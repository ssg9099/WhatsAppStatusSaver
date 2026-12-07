package com.statussaver.whatsapp.model

import android.net.Uri

data class StatusMedia(
    val id: String,
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val dateAdded: Long,
    val size: Long,
    val isVideo: Boolean
)
