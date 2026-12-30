package com.statussaver.whatsapp.model

import android.net.Uri
import java.util.UUID

data class StatusMedia(
    val id: String,
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val dateAdded: Long,
    val size: Long,
    val isVideo: Boolean
) {
    // Stable across launches, without putting the original SAF path in the gallery.
    val galleryName: String by lazy {
        val key = UUID.nameUUIDFromBytes("$id:$dateAdded:$size".toByteArray())
        val extension = if (isVideo) "mp4" else name.substringAfterLast('.', "jpg").lowercase()
        "StatusSaver-$key.$extension"
    }
}
