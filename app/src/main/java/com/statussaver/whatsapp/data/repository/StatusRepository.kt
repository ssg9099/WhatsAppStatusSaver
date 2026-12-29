package com.statussaver.whatsapp.data.repository

import android.content.ContentValues
import android.content.Context
import androidx.core.content.ContextCompat
import com.statussaver.whatsapp.R
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.documentfile.provider.DocumentFile
import com.statussaver.whatsapp.model.StatusMedia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class StatusRepository(private val context: Context) {

    suspend fun getStatuses(folderUriString: String?): List<StatusMedia> = withContext(Dispatchers.IO) {
        if (folderUriString.isNullOrBlank()) return@withContext emptyList()

        val list = mutableListOf<StatusMedia>()
        try {
            val treeUri = Uri.parse(folderUriString)
            val documentFile = DocumentFile.fromTreeUri(context, treeUri)

            if (documentFile != null && documentFile.exists() && documentFile.isDirectory) {
                val files = documentFile.listFiles()
                for (file in files) {
                    if (file.isFile) {
                        val name = file.name ?: continue
                        // Skip .nomedia or hidden files
                        if (name.startsWith(".")) continue

                        val mimeType = file.type ?: getMimeTypeFromName(name)
                        val isVideo = mimeType.startsWith("video") || name.endsWith(".mp4", ignoreCase = true)
                        val isImage = mimeType.startsWith("image") || name.endsWith(".jpg", ignoreCase = true) || name.endsWith(".jpeg", ignoreCase = true) || name.endsWith(".png", ignoreCase = true)

                        if (isVideo || isImage) {
                            list.add(
                                StatusMedia(
                                    id = file.uri.toString(),
                                    uri = file.uri,
                                    name = name,
                                    mimeType = if (isVideo) "video/mp4" else "image/jpeg",
                                    dateAdded = file.lastModified(),
                                    size = file.length(),
                                    isVideo = isVideo
                                )
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Sort by newest first
        list.sortedByDescending { it.dateAdded }
    }

    private fun getMimeTypeFromName(name: String): String {
        return when {
            name.endsWith(".mp4", ignoreCase = true) -> "video/mp4"
            name.endsWith(".jpg", ignoreCase = true) || name.endsWith(".jpeg", ignoreCase = true) -> "image/jpeg"
            name.endsWith(".png", ignoreCase = true) -> "image/png"
            else -> "*/*"
        }
    }

    suspend fun saveMediaToGallery(context: Context, media: StatusMedia): Boolean = withContext(Dispatchers.IO) {
        try {
            val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.getDefault()).format(Date())
            val filename = if (media.isVideo) "VID_$timeStamp.mp4" else "IMG_$timeStamp.jpg"
            val mimeType = media.mimeType

            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val relativePath = if (media.isVideo) {
                        Environment.DIRECTORY_MOVIES + File.separator + "StatusSaver"
                    } else {
                        Environment.DIRECTORY_PICTURES + File.separator + "StatusSaver"
                    }
                    put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val collection = if (media.isVideo) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                }
            } else {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
                } else {
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI
                }
            }

            val itemUri = context.contentResolver.insert(collection, contentValues) ?: return@withContext false

            context.contentResolver.openOutputStream(itemUri)?.use { outputStream ->
                context.contentResolver.openInputStream(media.uri)?.use { inputStream ->
                    inputStream.copyTo(outputStream)
                } ?: return@withContext false
            } ?: return@withContext false

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                context.contentResolver.update(itemUri, contentValues, null, null)
            }

            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun shareMediaAnywhere(context: Context, media: StatusMedia) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = media.mimeType
            putExtra(Intent.EXTRA_STREAM, media.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setClipData(android.content.ClipData.newUri(context.contentResolver, ContextCompat.getString(context, R.string.status), media.uri))
        }
        val chooser = Intent.createChooser(intent, ContextCompat.getString(context, R.string.share_via))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        chooser.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(chooser)
    }

    fun shareMediaToWhatsApp(context: Context, media: StatusMedia) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = media.mimeType
            putExtra(Intent.EXTRA_STREAM, media.uri)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setClipData(android.content.ClipData.newUri(context.contentResolver, ContextCompat.getString(context, R.string.status), media.uri))
        }
        try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(intent)
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback to sharing anywhere if WhatsApp is not installed
            shareMediaAnywhere(context, media)
        }
    }
}
