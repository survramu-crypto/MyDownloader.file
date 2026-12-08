package com.mydownloader.app.core

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.mydownloader.app.model.DownloadMediaType
import com.mydownloader.app.model.SavedMediaItem
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

data class PublishedMediaResult(
    val displayName: String,
    val sizeBytes: Long,
    val mimeType: String,
    val openUri: Uri,
    val absolutePath: String?
)

object StorageHelper {

    private const val ROOT_FOLDER = "MyDownloader"
    private const val MUSIC_SUBFOLDER = "Music"
    private const val VIDEO_SUBFOLDER = "Video"

    fun createWorkDir(context: Context, taskId: String): File {
        val base = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.cacheDir, "tmp_$taskId")
        if (!base.exists()) base.mkdirs()
        return base
    }

    fun getMimeType(fileName: String, mediaType: DownloadMediaType): String {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val guessed = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        if (!guessed.isNullOrBlank()) return guessed
        return when (ext) {
            "mp3" -> "audio/mpeg"
            "m4a" -> "audio/mp4"
            "aac" -> "audio/aac"
            "mp4" -> "video/mp4"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            "3gp" -> "video/3gpp"
            else -> if (mediaType == DownloadMediaType.AUDIO) "audio/*" else "video/*"
        }
    }

    /**
     * Publishes the finished merged file into Downloads/MyDownloader/Music or Downloads/MyDownloader/Video,
     * scans it so Gallery and Music apps immediately detect it, and returns a playable FileProvider/Content URI.
     */
    fun publishToDownloads(
        context: Context,
        sourceFile: File,
        mediaType: DownloadMediaType
    ): PublishedMediaResult {
        val subFolder = if (mediaType == DownloadMediaType.AUDIO) MUSIC_SUBFOLDER else VIDEO_SUBFOLDER
        val cleanName = sanitizeFileName(sourceFile.name)
        val mimeType = getMimeType(cleanName, mediaType)
        val fileSize = sourceFile.length()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val relativePath = "${Environment.DIRECTORY_DOWNLOADS}/$ROOT_FOLDER/$subFolder"
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, cleanName)
                put(MediaStore.Downloads.MIME_TYPE, mimeType)
                put(MediaStore.Downloads.RELATIVE_PATH, relativePath)
                put(MediaStore.Downloads.IS_PENDING, 1)
            }

            val resolver = context.contentResolver
            val insertedUri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Unable to create MediaStore entry in $relativePath")

            resolver.openOutputStream(insertedUri)?.use { out ->
                FileInputStream(sourceFile).use { input ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            } ?: throw IllegalStateException("Unable to open output stream for $insertedUri")

            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(insertedUri, values, null, null)

            // Resolve real path and trigger MediaScanner so Gallery/Music apps refresh immediately
            val publicFile = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "$ROOT_FOLDER/$subFolder/$cleanName"
            )
            if (publicFile.exists()) {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(publicFile.absolutePath),
                    arrayOf(mimeType),
                    null
                )
            }

            // Use FileProvider when the physical file is readable, falling back safely to MediaStore URI
            val openUri = if (publicFile.exists() && publicFile.canRead()) {
                runCatching { getFileProviderUri(context, publicFile) }.getOrDefault(insertedUri)
            } else {
                insertedUri
            }

            return PublishedMediaResult(
                displayName = cleanName,
                sizeBytes = fileSize,
                mimeType = mimeType,
                openUri = openUri,
                absolutePath = publicFile.takeIf { it.exists() }?.absolutePath
            )
        } else {
            @Suppress("DEPRECATION")
            val targetDir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "$ROOT_FOLDER/$subFolder"
            )
            if (!targetDir.exists()) targetDir.mkdirs()

            val destFile = resolveUniqueFile(targetDir, cleanName)
            FileInputStream(sourceFile).use { input ->
                FileOutputStream(destFile).use { out ->
                    input.copyTo(out, bufferSize = 64 * 1024)
                }
            }

            MediaScannerConnection.scanFile(
                context,
                arrayOf(destFile.absolutePath),
                arrayOf(mimeType),
                null
            )

            return PublishedMediaResult(
                displayName = destFile.name,
                sizeBytes = destFile.length(),
                mimeType = mimeType,
                openUri = getFileProviderUri(context, destFile),
                absolutePath = destFile.absolutePath
            )
        }
    }

    fun getFileProviderUri(context: Context, file: File): Uri {
        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
    }

    /**
     * Lists completed files from Downloads/MyDownloader/Music and Downloads/MyDownloader/Video.
     */
    fun listCompletedDownloads(context: Context): List<SavedMediaItem> {
        val items = mutableListOf<SavedMediaItem>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val projection = arrayOf(
                MediaStore.Downloads._ID,
                MediaStore.Downloads.DISPLAY_NAME,
                MediaStore.Downloads.SIZE,
                MediaStore.Downloads.DATE_ADDED,
                MediaStore.Downloads.MIME_TYPE,
                MediaStore.Downloads.RELATIVE_PATH
            )
            val selection = "${MediaStore.Downloads.RELATIVE_PATH} LIKE ?"
            val selectionArgs = arrayOf("%$ROOT_FOLDER%")
            val sortOrder = "${MediaStore.Downloads.DATE_ADDED} DESC"

            context.contentResolver.query(
                MediaStore.Downloads.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                selectionArgs,
                sortOrder
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DISPLAY_NAME)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.SIZE)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.DATE_ADDED)
                val mimeCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.MIME_TYPE)
                val pathCol = cursor.getColumnIndexOrThrow(MediaStore.Downloads.RELATIVE_PATH)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val name = cursor.getString(nameCol) ?: continue
                    val size = cursor.getLong(sizeCol)
                    val dateAdded = cursor.getLong(dateCol) * 1000L
                    val relPath = cursor.getString(pathCol) ?: ""
                    val isMusic = relPath.contains(MUSIC_SUBFOLDER, ignoreCase = true)
                    val type = if (isMusic) DownloadMediaType.AUDIO else DownloadMediaType.VIDEO
                    val mime = cursor.getString(mimeCol)?.takeIf { it.isNotBlank() }
                        ?: getMimeType(name, type)
                    val contentUri = ContentUris.withAppendedId(MediaStore.Downloads.EXTERNAL_CONTENT_URI, id)

                    items.add(
                        SavedMediaItem(
                            id = id.toString(),
                            displayName = name,
                            sizeBytes = size,
                            dateAddedMillis = dateAdded,
                            mediaType = type,
                            mimeType = mime,
                            uri = contentUri,
                            filePath = null
                        )
                    )
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val downloadsRoot = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val dirs = listOf(
                File(downloadsRoot, "$ROOT_FOLDER/$MUSIC_SUBFOLDER") to DownloadMediaType.AUDIO,
                File(downloadsRoot, "$ROOT_FOLDER/$VIDEO_SUBFOLDER") to DownloadMediaType.VIDEO
            )
            dirs.forEach { (dir, type) ->
                dir.listFiles()?.filter { it.isFile }?.forEach { file ->
                    val mime = getMimeType(file.name, type)
                    items.add(
                        SavedMediaItem(
                            id = file.absolutePath,
                            displayName = file.name,
                            sizeBytes = file.length(),
                            dateAddedMillis = file.lastModified(),
                            mediaType = type,
                            mimeType = mime,
                            uri = getFileProviderUri(context, file),
                            filePath = file.absolutePath
                        )
                    )
                }
            }
            items.sortByDescending { it.dateAddedMillis }
        }

        return items
    }

    private fun resolveUniqueFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val base = fileName.substringBeforeLast('.')
        val ext = fileName.substringAfterLast('.', "")
        var counter = 1
        while (candidate.exists()) {
            val suffixed = if (ext.isNotEmpty()) "${base}_$counter.$ext" else "${base}_$counter"
            candidate = File(dir, suffixed)
            counter++
        }
        return candidate
    }

    private fun sanitizeFileName(raw: String): String {
        return raw.replace(Regex("""[\\/:*?"<>|]"""), "_").trim().ifEmpty { "download_${System.currentTimeMillis()}" }
    }
}
