package com.saturogojo.videosplitter.engine

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

/** Publishes only a validated, closed temporary file to Movies/VideoSplitter. */
class MediaStorePublisher(private val context: Context) {
    fun publishValidated(
        sourceFile: File,
        displayName: String,
        mimeType: String = "video/mp4",
    ): PublishedVideo {
        if (!sourceFile.isFile || sourceFile.length() <= 0L) {
            throw IOException("Only a non-empty validated file may be published")
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            publishPending(sourceFile, displayName, mimeType)
        } else {
            publishLegacy(sourceFile, displayName, mimeType)
        }
    }

    private fun publishPending(
        sourceFile: File,
        displayName: String,
        mimeType: String,
    ): PublishedVideo {
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
            put(MediaStore.Video.Media.MIME_TYPE, mimeType)
            put(
                MediaStore.Video.Media.RELATIVE_PATH,
                "${Environment.DIRECTORY_MOVIES}/VideoSplitter",
            )
            put(MediaStore.Video.Media.IS_PENDING, 1)
        }
        val destination = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IOException("Could not create a pending gallery row")
        try {
            resolver.openOutputStream(destination, "w")?.use { output ->
                sourceFile.inputStream().use { input -> input.copyTo(output) }
            } ?: throw IOException("Could not open the pending gallery row")
            val publishedRows = resolver.update(
                destination,
                ContentValues().apply { put(MediaStore.Video.Media.IS_PENDING, 0) },
                null,
                null,
            )
            if (publishedRows != 1) throw IOException("Could not finalize the pending gallery row")
            return PublishedVideo(uri = destination, displayName = displayName)
        } catch (error: Throwable) {
            resolver.delete(destination, null, null)
            throw IOException("Could not publish the validated video", error)
        }
    }

    @Suppress("DEPRECATION")
    private fun publishLegacy(
        sourceFile: File,
        displayName: String,
        mimeType: String,
    ): PublishedVideo {
        val directory = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
            "VideoSplitter",
        )
        if (!directory.exists() && !directory.mkdirs()) {
            throw IOException("Could not create the Movies/VideoSplitter folder")
        }
        val destination = File(directory, displayName)
        try {
            sourceFile.copyTo(destination, overwrite = true)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(destination.absolutePath),
                arrayOf(mimeType),
                null,
            )
            val shareUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                destination,
            )
            return PublishedVideo(uri = shareUri, displayName = displayName)
        } catch (error: Throwable) {
            destination.delete()
            throw IOException("Could not publish the validated video", error)
        }
    }
}

data class PublishedVideo(
    val uri: Uri,
    val displayName: String,
)
