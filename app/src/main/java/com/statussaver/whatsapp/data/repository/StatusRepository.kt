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
import android.content.ClipData
import com.statussaver.whatsapp.domain.Result
import kotlinx.coroutines.CancellationException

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
                                    mimeType = mimeType,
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

    suspend fun savedNames(): Result<Set<String>> = withContext(Dispatchers.IO) {
        attempt {
            val names = mutableSetOf<String>()
            val column = MediaStore.MediaColumns.DISPLAY_NAME
            val selection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "$column LIKE ? AND ${MediaStore.MediaColumns.IS_PENDING} = 0"
            } else {
                "$column LIKE ?"
            }
            for (collection in listOf(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            )) {
                checkNotNull(context.contentResolver.query(
                    collection, arrayOf(column), selection, arrayOf("StatusSaver-%"), null
                )).use { cursor ->
                    while (cursor.moveToNext()) names.add(cursor.getString(0))
                }
            }
            names
        }
    }

    suspend fun saveMediaToGallery(media: StatusMedia): Result<Unit> = withContext(Dispatchers.IO) {
        attempt {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, media.galleryName)
                put(MediaStore.MediaColumns.MIME_TYPE, media.mimeType)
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

            val resolver = context.contentResolver
            val itemUri = checkNotNull(resolver.insert(collection, contentValues))
            try {
                checkNotNull(resolver.openInputStream(media.uri)).use { input ->
                    checkNotNull(resolver.openOutputStream(itemUri)).use { output ->
                        check(input.copyTo(output) > 0)
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    check(resolver.update(itemUri, contentValues, null, null) > 0)
                }
            } catch (error: Exception) {
                resolver.delete(itemUri, null, null)
                throw error
            }
        }
    }

    private inline fun <T> attempt(block: () -> T): Result<T> = try {
        Result.Success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        Result.Failure
    }

    fun shareMediaAnywhere(media: List<StatusMedia>): Result<Unit> = attempt {
        val first = media.first()
        val multiple = media.size > 1
        val intent = Intent(if (multiple) Intent.ACTION_SEND_MULTIPLE else Intent.ACTION_SEND).apply {
            type = when {
                media.all { it.mimeType == first.mimeType } -> first.mimeType
                media.all { it.isVideo } -> "video/*"
                media.none { it.isVideo } -> "image/*"
                else -> "*/*"
            }
            if (multiple) {
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, media.mapTo(ArrayList()) { it.uri })
            } else {
                putExtra(Intent.EXTRA_STREAM, first.uri)
            }
            clipData = ClipData(context.getString(R.string.status), arrayOf(type!!), ClipData.Item(first.uri)).apply {
                media.drop(1).forEach { addItem(ClipData.Item(it.uri)) }
            }
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(intent, context.getString(R.string.share_via))
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        context.startActivity(chooser)
    }

    fun shareMediaToWhatsApp(media: StatusMedia): Result<Unit> {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = media.mimeType
            putExtra(Intent.EXTRA_STREAM, media.uri)
            setPackage("com.whatsapp")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            setClipData(android.content.ClipData.newUri(context.contentResolver, ContextCompat.getString(context, R.string.status), media.uri))
        }
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.startActivity(intent)
            Result.Success(Unit)
        } catch (e: Exception) {
            e.printStackTrace()
            // Fallback to sharing anywhere if WhatsApp is not installed
            shareMediaAnywhere(listOf(media))
        }
    }
}
