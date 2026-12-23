package com.saturogojo.videosplitter.engine

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File

/**
 * Explicit Exact path: Media3 Transformer clips and re-encodes the requested range. It is never
 * used as an implicit fallback for Fast.
 */
@OptIn(UnstableApi::class, ExperimentalApi::class)
class ExactTransformerExporter(private val context: Context) {
    suspend fun export(
        uri: android.net.Uri,
        part: ExportPart,
        outputFile: File,
        token: ExportCancellationToken,
        onProgress: (Float) -> Unit,
    ) {
        if (outputFile.exists()) outputFile.delete()
        suspendCancellableCoroutine<Unit> { continuation ->
            val handler = Handler(Looper.getMainLooper())
            var pollRunnable: Runnable? = null
            lateinit var transformer: Transformer
            var settled = false

            fun settle(result: Result<Unit>) {
                if (settled) return
                settled = true
                pollRunnable?.let(handler::removeCallbacks)
                token.setCancelAction(null)
                if (continuation.isActive) continuation.resumeWith(result)
            }

            val listener = object : Transformer.Listener {
                override fun onCompleted(
                    composition: androidx.media3.transformer.Composition,
                    exportResult: androidx.media3.transformer.ExportResult,
                ) {
                    onProgress(1f)
                    settle(Result.success(Unit))
                }

                override fun onError(
                    composition: androidx.media3.transformer.Composition,
                    exportResult: androidx.media3.transformer.ExportResult,
                    exportException: ExportException,
                ) {
                    settle(Result.failure(exportException))
                }
            }

            transformer = Transformer.Builder(context.applicationContext)
                .experimentalSetTrimOptimizationEnabled(false)
                .addListener(listener)
                .build()

            val mediaItem = MediaItem.Builder()
                .setUri(uri)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(part.rangeStartMs)
                        .setEndPositionMs(part.rangeEndMs)
                        .build(),
                )
                .build()
            val editedMediaItem = EditedMediaItem.Builder(mediaItem).build()

            val progressHolder = ProgressHolder()
            pollRunnable = object : Runnable {
                override fun run() {
                    if (settled) return
                    val progressState = transformer.getProgress(progressHolder)
                    if (progressState == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress((progressHolder.progress / 100f).coerceIn(0f, 0.99f))
                    }
                    handler.postDelayed(this, 150L)
                }
            }

            val startRunnable = Runnable {
                if (token.isCancelled) {
                    settle(Result.failure(ExportCancelledException()))
                    return@Runnable
                }
                token.setCancelAction {
                    handler.post {
                        if (!settled) {
                            transformer.cancel()
                            settle(Result.failure(ExportCancelledException()))
                        }
                    }
                }
                try {
                    transformer.start(editedMediaItem, outputFile.absolutePath)
                    handler.post(pollRunnable!!)
                } catch (error: Throwable) {
                    settle(Result.failure(error))
                }
            }
            handler.post(startRunnable)

            continuation.invokeOnCancellation {
                token.setCancelAction(null)
                handler.removeCallbacks(startRunnable)
                pollRunnable?.let(handler::removeCallbacks)
                handler.post { runCatching { transformer.cancel() } }
                outputFile.delete()
            }
        }
    }
}
