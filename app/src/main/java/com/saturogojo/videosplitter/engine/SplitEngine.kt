package com.saturogojo.videosplitter.engine

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Orchestrates one part at a time: private temp output, explicit engine, closed-file validation,
 * pending publication, and cleanup on every non-success path.
 */
class SplitEngine(context: Context) {
    private val appContext = context.applicationContext
    private val publisher = MediaStorePublisher(appContext)
    private val fastExporter = FastStreamCopyExporter(appContext)
    private val exactExporter = ExactTransformerExporter(appContext)

    @Volatile
    private var activeToken: ExportCancellationToken? = null

    fun cancel() {
        activeToken?.cancel()
    }

    suspend fun export(
        request: ExportRequest,
        onProgress: (ExportProgress) -> Unit = {},
    ): ExportBatchResult = withContext(Dispatchers.IO) {
        cleanupStaleTempFiles()
        val token = ExportCancellationToken()
        activeToken = token
        val validated = mutableListOf<ValidatedClip>()
        val failures = mutableListOf<FailedClip>()
        var cancelled = false
        var activeTempFile: File? = null

        try {
            for ((completedParts, part) in request.parts.withIndex()) {
                token.throwIfCancelled()
                val tempFile = tempFileFor(part)
                activeTempFile = tempFile
                var warning: String? = null
                try {
                    onProgress(
                        ExportProgress(
                            completedParts = completedParts,
                            totalParts = request.parts.size,
                            currentPartIndex = part.index,
                            currentFraction = 0f,
                            message = "Preparing Part ${part.index}",
                        ),
                    )
                    when (request.mode) {
                        ExportMode.FAST -> {
                            val assessment = fastExporter.export(
                                uri = request.sourceUri,
                                part = part,
                                outputFile = tempFile,
                                token = token,
                            ) { fraction ->
                                onProgress(
                                    ExportProgress(
                                        completedParts = completedParts,
                                        totalParts = request.parts.size,
                                        currentPartIndex = part.index,
                                        currentFraction = fraction,
                                        message = "Fast copy · Part ${part.index}",
                                    ),
                                )
                            }
                            warning = assessment.warning
                        }

                        ExportMode.EXACT -> {
                            exactExporter.export(
                                uri = request.sourceUri,
                                part = part,
                                outputFile = tempFile,
                                token = token,
                            ) { fraction ->
                                onProgress(
                                    ExportProgress(
                                        completedParts = completedParts,
                                        totalParts = request.parts.size,
                                        currentPartIndex = part.index,
                                        currentFraction = fraction,
                                        message = "Exact re-encode · Part ${part.index}",
                                    ),
                                )
                            }
                        }
                    }
                    token.throwIfCancelled()
                    val report = OutputBoundsValidator.validate(tempFile, part.maxDurationMs)
                    val published = publisher.publishValidated(
                        sourceFile = tempFile,
                        displayName = part.fileName,
                    )
                    validated += ValidatedClip(
                        part = part,
                        uri = published.uri,
                        durationMs = report.containerDurationMs,
                        sizeBytes = report.sizeBytes,
                        mode = request.mode,
                        warning = warning,
                    )
                    tempFile.delete()
                    onProgress(
                        ExportProgress(
                            completedParts = completedParts + 1,
                            totalParts = request.parts.size,
                            currentPartIndex = part.index,
                            currentFraction = 1f,
                            message = "Validated Part ${part.index}",
                        ),
                    )
                } catch (error: ExportCancelledException) {
                    tempFile.delete()
                    cancelled = true
                    break
                } catch (error: CancellationException) {
                    tempFile.delete()
                    throw error
                } catch (error: Throwable) {
                    tempFile.delete()
                    failures += FailedClip(
                        part = part,
                        message = error.message ?: "The part could not be validated and was removed",
                    )
                } finally {
                    tempFile.delete()
                    activeTempFile = null
                }
                if (cancelled) break
            }
        } catch (error: ExportCancelledException) {
            cancelled = true
        } catch (error: CancellationException) {
            cancelled = true
        } finally {
            activeTempFile?.delete()
            activeTempFile = null
            activeToken = null
        }
        ExportBatchResult(
            validatedClips = validated.toList(),
            failedClips = failures.toList(),
            cancelled = cancelled,
        )
    }

    private fun tempFileFor(part: ExportPart): File = File(
        appContext.cacheDir,
        "videosplitter-${part.index}-${UUID.randomUUID()}.mp4",
    )

    private fun cleanupStaleTempFiles() {
        appContext.cacheDir.listFiles()
            ?.filter { it.name.startsWith("videosplitter-") && it.extension == "mp4" }
            ?.forEach(File::delete)
    }
}
