package com.saturogojo.videosplitter.engine

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.saturogojo.videosplitter.MainActivity
import com.saturogojo.videosplitter.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID

object ExportServiceContract {
    const val ACTION_START = "com.saturogojo.videosplitter.action.START_EXPORT"
    const val ACTION_CANCEL = "com.saturogojo.videosplitter.action.CANCEL_EXPORT"

    private const val EXTRA_OPERATION_ID = "operation_id"
    private const val EXTRA_SOURCE_URI = "source_uri"
    private const val EXTRA_SOURCE_NAME = "source_name"
    private const val EXTRA_MODE = "mode"
    private const val EXTRA_INDEXES = "part_indexes"
    private const val EXTRA_STARTS = "part_starts"
    private const val EXTRA_ENDS = "part_ends"
    private const val EXTRA_NAMES = "part_names"
    private const val EXTRA_LIMITS = "part_limits"

    fun startIntent(context: Context, request: ExportRequest): Intent =
        Intent(context, ExportForegroundService::class.java).apply {
            action = ACTION_START
            putExtra(EXTRA_OPERATION_ID, UUID.randomUUID().toString())
            putExtra(EXTRA_SOURCE_URI, request.sourceUri.toString())
            putExtra(EXTRA_SOURCE_NAME, request.sourceName)
            putExtra(EXTRA_MODE, request.mode.name)
            putIntegerArrayListExtra(EXTRA_INDEXES, ArrayList(request.parts.map { it.index }))
            putLongArrayListExtra(EXTRA_STARTS, ArrayList(request.parts.map { it.rangeStartMs }))
            putLongArrayListExtra(EXTRA_ENDS, ArrayList(request.parts.map { it.rangeEndMs }))
            putStringArrayListExtra(EXTRA_NAMES, ArrayList(request.parts.map { it.fileName }))
            putLongArrayListExtra(EXTRA_LIMITS, ArrayList(request.parts.map { it.maxDurationMs }))
        }

    fun cancelIntent(context: Context): Intent =
        Intent(context, ExportForegroundService::class.java).setAction(ACTION_CANCEL)

    fun decodeRequest(intent: Intent): Pair<String, ExportRequest>? {
        val operationId = intent.getStringExtra(EXTRA_OPERATION_ID) ?: return null
        val sourceUri = intent.getStringExtra(EXTRA_SOURCE_URI)?.let(android.net.Uri::parse) ?: return null
        val sourceName = intent.getStringExtra(EXTRA_SOURCE_NAME) ?: "video"
        val mode = intent.getStringExtra(EXTRA_MODE)
            ?.let { runCatching { ExportMode.valueOf(it) }.getOrNull() }
            ?: return null
        val indexes = intent.getIntegerArrayListExtra(EXTRA_INDEXES).orEmpty()
        val starts = intent.getLongArrayListExtra(EXTRA_STARTS).orEmpty()
        val ends = intent.getLongArrayListExtra(EXTRA_ENDS).orEmpty()
        val names = intent.getStringArrayListExtra(EXTRA_NAMES).orEmpty()
        val limits = intent.getLongArrayListExtra(EXTRA_LIMITS).orEmpty()
        if (indexes.isEmpty() || listOf(starts.size, ends.size, names.size, limits.size).any { it != indexes.size }) {
            return null
        }
        val parts = indexes.indices.map { index ->
            ExportPart(
                index = indexes[index],
                rangeStartMs = starts[index],
                rangeEndMs = ends[index],
                fileName = names[index],
                maxDurationMs = limits[index],
            )
        }
        return operationId to ExportRequest(sourceUri, sourceName, parts, mode)
    }
}

class ExportForegroundService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var engine: SplitEngine
    private var exportJob: Job? = null
    private var wakeLock: PowerManager.WakeLock? = null

    override fun onCreate() {
        super.onCreate()
        engine = SplitEngine(applicationContext)
        // Cache is private and disposable: remove abandoned outputs before accepting new work.
        engine.cleanupTemporaryFiles()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ExportServiceContract.ACTION_CANCEL -> {
                engine.cancel()
                updateNotification("Canceling safely…", null, cancellable = false)
                return START_NOT_STICKY
            }

            ExportServiceContract.ACTION_START -> {
                if (exportJob?.isActive == true) return START_NOT_STICKY
                val decoded = runCatching { ExportServiceContract.decodeRequest(intent) }.getOrNull()
                if (decoded == null) {
                    ExportSession.publish(
                        ExportServiceState(phase = ExportPhase.FAILED, errorMessage = "The export request was incomplete."),
                    )
                    stopSelf(startId)
                    return START_NOT_STICKY
                }
                val (operationId, request) = decoded
                startAsForeground(request.parts.size)
                exportJob = serviceScope.launch {
                    runExport(operationId, request)
                    stopSelf(startId)
                }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun runExport(operationId: String, request: ExportRequest) {
        try {
            acquireWakeLock()
            val initialProgress = ExportProgress(0, request.parts.size, request.parts.first().index, 0f, "Preparing export")
            ExportSession.publish(
                ExportServiceState(operationId = operationId, phase = ExportPhase.RUNNING, progress = initialProgress),
            )
            updateNotification("Part 1 of ${request.parts.size} · preparing", initialProgress, cancellable = true)
            val result = engine.export(request) { progress ->
                ExportSession.publish(
                    ExportServiceState(operationId = operationId, phase = ExportPhase.RUNNING, progress = progress),
                )
                updateNotification(
                    "Part ${progress.currentPartIndex} of ${progress.totalParts} · ${progress.message}",
                    progress,
                    cancellable = true,
                )
            }
            val phase = if (result.cancelled) ExportPhase.CANCELLED else ExportPhase.COMPLETED
            ExportSession.publish(
                ExportServiceState(operationId = operationId, phase = phase, result = result),
            )
            updateNotification(
                if (result.cancelled) {
                    "Canceled safely · ${result.validatedClips.size} part(s) kept"
                } else {
                    "Export complete · ${result.validatedClips.size} part(s) ready"
                },
                null,
                cancellable = false,
            )
            delay(900L)
        } catch (error: CancellationException) {
            engine.cancel()
            ExportSession.publish(
                ExportServiceState(operationId = operationId, phase = ExportPhase.CANCELLED, errorMessage = "Export canceled safely."),
            )
        } catch (error: Throwable) {
            engine.cleanupTemporaryFiles()
            ExportSession.publish(
                ExportServiceState(
                    operationId = operationId,
                    phase = ExportPhase.FAILED,
                    errorMessage = error.message ?: "The background export failed.",
                ),
            )
            updateNotification("Export failed", null, cancellable = false)
            delay(900L)
        } finally {
            releaseWakeLock()
            engine.cleanupTemporaryFiles()
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        }
    }

    private fun startAsForeground(totalParts: Int) {
        val notification = buildNotification(
            text = "Preparing ${totalParts.coerceAtLeast(1)} part(s)…",
            progress = null,
            cancellable = true,
        )
        when {
            Build.VERSION.SDK_INT >= 35 -> {
                // ServiceCompat versions available to this app mask out the API 35 type on
                // Android 15/16. Call the framework API directly so mediaProcessing is preserved.
                try {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING,
                    )
                } catch (_: RuntimeException) {
                    // A device policy/OEM may refuse mediaProcessing; dataSync is declared too.
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                    )
                }
            }
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
                )
            }
            else -> startForeground(NOTIFICATION_ID, notification)
        }
    }

    @SuppressLint("MissingPermission")
    private fun updateNotification(text: String, progress: ExportProgress?, cancellable: Boolean) {
        getSystemService(NotificationManager::class.java).notify(
            NOTIFICATION_ID,
            buildNotification(text, progress, cancellable),
        )
    }

    private fun buildNotification(text: String, progress: ExportProgress?, cancellable: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            10,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_video)
            .setContentTitle("Video Splitter")
            .setContentText(text)
            .setContentIntent(openIntent)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setOnlyAlertOnce(true)
            .setOngoing(cancellable)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        progress?.let {
            builder.setProgress(100, (it.overallFraction * 100).toInt(), false)
        }
        if (cancellable) {
            val cancelIntent = PendingIntent.getService(
                this,
                11,
                ExportServiceContract.cancelIntent(this),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            builder.addAction(NotificationCompat.Action(R.drawable.ic_stat_video, "Cancel", cancelIntent))
        }
        return builder.build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Video exports", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Progress and cancellation for offline video exports"
                },
            )
        }
    }

    private fun acquireWakeLock() {
        val manager = getSystemService(POWER_SERVICE) as PowerManager
        wakeLock = manager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "$packageName:video-export").apply {
            setReferenceCounted(false)
            acquire(6L * 60L * 60L * 1_000L)
        }
    }

    private fun releaseWakeLock() {
        wakeLock?.let { lock ->
            if (lock.isHeld) lock.release()
        }
        wakeLock = null
    }

    override fun onDestroy() {
        engine.cancel()
        serviceScope.coroutineContext.cancel()
        engine.cleanupTemporaryFiles()
        releaseWakeLock()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private companion object {
        const val CHANNEL_ID = "video_export_progress"
        const val NOTIFICATION_ID = 7001
    }
}
