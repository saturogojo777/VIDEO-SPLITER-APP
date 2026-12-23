package com.saturogojo.videosplitter

import android.Manifest
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.saturogojo.videosplitter.core.DurationPreset
import com.saturogojo.videosplitter.core.PlannedPart
import com.saturogojo.videosplitter.core.SplitPlanner
import com.saturogojo.videosplitter.core.parseDurationSeconds
import com.saturogojo.videosplitter.engine.ExportBatchResult
import com.saturogojo.videosplitter.engine.ExportMode
import com.saturogojo.videosplitter.engine.ExportPart
import com.saturogojo.videosplitter.engine.ExportPhase
import com.saturogojo.videosplitter.engine.ExportProgress
import com.saturogojo.videosplitter.engine.ExportRequest
import com.saturogojo.videosplitter.engine.ExportServiceContract
import com.saturogojo.videosplitter.engine.ExportSession
import com.saturogojo.videosplitter.engine.FailedClip
import com.saturogojo.videosplitter.engine.FastBoundaryAnalyzer
import com.saturogojo.videosplitter.engine.FastBoundaryAssessment
import com.saturogojo.videosplitter.engine.StoragePreflight
import com.saturogojo.videosplitter.engine.ValidatedClip
import com.saturogojo.videosplitter.media.MediaProbe
import com.saturogojo.videosplitter.media.MediaProbeException
import com.saturogojo.videosplitter.media.VideoMetadata
import com.saturogojo.videosplitter.media.VideoPicker
import com.saturogojo.videosplitter.media.VideoPreview
import com.saturogojo.videosplitter.media.formatBytes
import com.saturogojo.videosplitter.media.formatDuration
import com.saturogojo.videosplitter.settings.AppSettings
import com.saturogojo.videosplitter.settings.SettingsStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VideoSplitterTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    VideoSplitterApp()
                }
            }
        }
    }
}

private enum class AppScreen {
    HOME,
    EDITOR,
    EXPORTING,
    RESULTS,
    SETTINGS,
}

private enum class SplitMethod {
    DURATION,
    EQUAL_PARTS,
    TRIM,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VideoSplitterApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settingsStore = remember { SettingsStore(context) }
    val settings by settingsStore.settings.collectAsState(initial = AppSettings())
    val serviceState by ExportSession.state.collectAsState()

    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var metadata by remember { mutableStateOf<VideoMetadata?>(null) }
    var isReadingMetadata by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var settingsHydrated by rememberSaveable { mutableStateOf(false) }
    var splitMethodName by rememberSaveable { mutableStateOf(SplitMethod.DURATION.name) }
    var presetName by rememberSaveable { mutableStateOf(DurationPreset.SECONDS_30.name) }
    var customDuration by rememberSaveable { mutableStateOf("30") }
    var equalPartCount by rememberSaveable { mutableStateOf("3") }
    var trimStart by rememberSaveable { mutableStateOf("0") }
    var trimEnd by rememberSaveable { mutableStateOf("15") }
    var exportModeName by rememberSaveable { mutableStateOf(ExportMode.FAST.name) }
    var exportProgress by remember {
        mutableStateOf(ExportProgress(0, 1, 1, 0f, "Waiting to export"))
    }
    var exportResult by remember { mutableStateOf<ExportBatchResult?>(null) }
    var retryingPartIndex by remember { mutableStateOf<Int?>(null) }
    var handledOperationId by remember { mutableStateOf<String?>(null) }
    var previewClip by remember { mutableStateOf<ValidatedClip?>(null) }
    var sharedPartIndexes by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var pendingPermissionRequest by remember { mutableStateOf<ExportRequest?>(null) }
    var notificationPermissionAsked by rememberSaveable { mutableStateOf(false) }
    var legacyPermissionResult by remember { mutableStateOf<Boolean?>(null) }
    var notificationPermissionResult by remember { mutableStateOf<Boolean?>(null) }
    var fastAssessments by remember { mutableStateOf<List<FastBoundaryAssessment>>(emptyList()) }

    LaunchedEffect(settings) {
        if (!settingsHydrated) {
            exportModeName = settings.defaultMode.name
            presetName = settings.defaultDurationPreset.name
            settingsHydrated = true
        }
    }

    LaunchedEffect(serviceState) {
        serviceState.progress?.let { exportProgress = it }
        val operationId = serviceState.operationId
        if (operationId == null || operationId == handledOperationId) return@LaunchedEffect
        when (serviceState.phase) {
            ExportPhase.COMPLETED,
            ExportPhase.CANCELLED -> {
                val incoming = serviceState.result
                if (incoming != null) {
                    exportResult = if (retryingPartIndex != null && exportResult != null) {
                        mergeRetryResult(exportResult!!, incoming, retryingPartIndex!!)
                    } else {
                        incoming
                    }
                }
                retryingPartIndex = null
                handledOperationId = operationId
                errorMessage = serviceState.errorMessage
                screen = AppScreen.RESULTS
            }

            ExportPhase.FAILED -> {
                handledOperationId = operationId
                errorMessage = serviceState.errorMessage ?: "The background export failed."
                screen = AppScreen.RESULTS
            }

            else -> Unit
        }
    }

    val splitMethod = SplitMethod.valueOf(splitMethodName)
    val exportMode = ExportMode.valueOf(exportModeName)
    val planning = remember(
        metadata,
        splitMethodName,
        presetName,
        customDuration,
        equalPartCount,
        trimStart,
        trimEnd,
    ) {
        metadata?.let {
            buildPlan(it, splitMethod, presetName, customDuration, equalPartCount, trimStart, trimEnd)
        }
    }
    val plannedParts = planning?.parts.orEmpty()
    val planningError = planning?.error
    val exportParts = remember(
        plannedParts,
        splitMethodName,
        presetName,
        customDuration,
        equalPartCount,
        trimStart,
        trimEnd,
    ) {
        val maxDurationMs = selectedHardLimitMs(splitMethod, presetName, customDuration)
        plannedParts.map { part -> part.toExportPart(maxDurationMs ?: part.range.durationMs) }
    }

    val acceptPickedUri: (Uri?) -> Unit = { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            selectedUri = uri
            metadata = null
            errorMessage = null
            isReadingMetadata = true
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) { MediaProbe.read(context, uri) }
                }
                result.onSuccess {
                    metadata = it
                    screen = AppScreen.EDITOR
                }.onFailure {
                    errorMessage = it.userMessage()
                }
                isReadingMetadata = false
            }
        }
    }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = acceptPickedUri,
    )
    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = acceptPickedUri,
    )
    val legacyPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { legacyPermissionResult = it },
    )
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { notificationPermissionResult = it },
    )

    fun launchVideoPicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            photoPickerLauncher.launch(VideoPicker.photoPickerRequest)
        } else {
            documentPickerLauncher.launch(VideoPicker.documentMimeTypes())
        }
    }

    fun actuallyStartExport(request: ExportRequest) {
        val intent = ExportServiceContract.startIntent(context, request)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            ContextCompat.startForegroundService(context, intent)
        } else {
            context.startService(intent)
        }
        errorMessage = null
        exportResult = null
        sharedPartIndexes = emptySet()
        exportProgress = ExportProgress(0, request.parts.size, request.parts.first().index, 0f, "Preparing export")
        screen = AppScreen.EXPORTING
    }

    fun prepareExportStart(request: ExportRequest) {
        if (
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingPermissionRequest = request
            legacyPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationPermissionAsked &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingPermissionRequest = request
            notificationPermissionAsked = true
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }
        actuallyStartExport(request)
    }

    LaunchedEffect(legacyPermissionResult) {
        val result = legacyPermissionResult ?: return@LaunchedEffect
        legacyPermissionResult = null
        val request = pendingPermissionRequest
        pendingPermissionRequest = null
        if (result && request != null) {
            prepareExportStart(request)
        } else if (!result) {
            errorMessage = "Storage permission is required on Android 8 or 9 to publish into Movies/VideoSplitter."
        }
    }

    LaunchedEffect(notificationPermissionResult) {
        val result = notificationPermissionResult ?: return@LaunchedEffect
        notificationPermissionResult = null
        val request = pendingPermissionRequest
        pendingPermissionRequest = null
        if (!result) {
            errorMessage = "Notifications are disabled; the export can continue, but progress will be less visible."
        }
        request?.let(::actuallyStartExport)
    }

    fun startExport(parts: List<ExportPart> = exportParts) {
        val uri = selectedUri ?: return
        if (parts.isEmpty()) {
            errorMessage = planningError ?: "Choose a valid split or trim range first"
            return
        }
        val request = ExportRequest(
            sourceUri = uri,
            sourceName = metadata?.displayName ?: "video",
            parts = parts,
            mode = exportMode,
        )
        val storage = StoragePreflight.check(context, metadata?.sizeBytes)
        if (!storage.sufficient) {
            errorMessage = storage.message
            return
        }
        prepareExportStart(request)
    }

    fun retryPart(failedPart: FailedClip) {
        val uri = selectedUri ?: return
        retryingPartIndex = failedPart.part.index
        val request = ExportRequest(
            sourceUri = uri,
            sourceName = metadata?.displayName ?: "video",
            parts = listOf(failedPart.part),
            mode = exportMode,
        )
        val storage = StoragePreflight.check(context, metadata?.sizeBytes)
        if (!storage.sufficient) {
            errorMessage = storage.message
            retryingPartIndex = null
            return
        }
        prepareExportStart(request)
    }

    LaunchedEffect(selectedUri, exportParts, exportModeName) {
        val uri = selectedUri
        if (exportMode == ExportMode.FAST && uri != null && exportParts.isNotEmpty()) {
            fastAssessments = runCatching {
                withContext(Dispatchers.IO) { FastBoundaryAnalyzer.assess(context, uri, exportParts) }
            }.getOrDefault(emptyList())
        } else {
            fastAssessments = emptyList()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (screen == AppScreen.SETTINGS) "Settings" else "Video Splitter") },
                navigationIcon = {
                    if (screen != AppScreen.HOME && screen != AppScreen.EXPORTING) {
                        TextButton(onClick = { screen = AppScreen.HOME }) { Text("Home") }
                    }
                },
                actions = {
                    if (screen != AppScreen.SETTINGS && screen != AppScreen.EXPORTING) {
                        TextButton(onClick = { screen = AppScreen.SETTINGS }) { Text("Settings") }
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            when (screen) {
                AppScreen.HOME -> HomeScreen(
                    modifier = Modifier.fillMaxSize(),
                    isReadingMetadata = isReadingMetadata,
                    errorMessage = errorMessage,
                    onPickVideo = ::launchVideoPicker,
                )

                AppScreen.EDITOR -> EditorScreen(
                    modifier = Modifier.fillMaxSize(),
                    metadata = metadata,
                    errorMessage = errorMessage,
                    splitMethod = splitMethod,
                    presetName = presetName,
                    customDuration = customDuration,
                    equalPartCount = equalPartCount,
                    trimStart = trimStart,
                    trimEnd = trimEnd,
                    exportMode = exportMode,
                    plannedParts = plannedParts,
                    planningError = planningError,
                    fastAssessments = fastAssessments,
                    onSplitMethodChange = { splitMethodName = it.name },
                    onPresetChange = {
                        presetName = it.name
                        scope.launch { settingsStore.setDefaultDurationPreset(it) }
                    },
                    onCustomDurationChange = { customDuration = it },
                    onEqualPartCountChange = { equalPartCount = it },
                    onTrimStartChange = { trimStart = it },
                    onTrimEndChange = { trimEnd = it },
                    onExportModeChange = {
                        exportModeName = it.name
                        scope.launch { settingsStore.setDefaultMode(it) }
                    },
                    onExport = { startExport() },
                )

                AppScreen.EXPORTING -> ExportingScreen(
                    modifier = Modifier.fillMaxSize(),
                    progress = exportProgress,
                    mode = exportMode,
                    onCancel = { context.startService(ExportServiceContract.cancelIntent(context)) },
                )

                AppScreen.RESULTS -> ResultsScreen(
                    modifier = Modifier.fillMaxSize(),
                    result = exportResult,
                    errorMessage = errorMessage,
                    previewClip = previewClip,
                    sharedPartIndexes = sharedPartIndexes,
                    onPreview = { previewClip = it },
                    onClosePreview = { previewClip = null },
                    onShare = { clip ->
                        if (shareClips(context, listOf(clip), "Share ${clip.part.fileName}")) {
                            sharedPartIndexes = sharedPartIndexes + clip.part.index
                        }
                    },
                    onShareNext = {
                        val next = exportResult?.validatedClips.orEmpty()
                            .sortedBy { it.part.index }
                            .firstOrNull { it.part.index !in sharedPartIndexes }
                        if (next == null) {
                            errorMessage = "All validated parts have already been prepared for sharing."
                        } else if (shareClips(context, listOf(next), "Share Part ${next.part.index}")) {
                            sharedPartIndexes = sharedPartIndexes + next.part.index
                        }
                    },
                    onShareAll = {
                        val clips = exportResult?.validatedClips.orEmpty().sortedBy { it.part.index }
                        if (clips.isNotEmpty() && shareClips(context, clips, "Share all validated parts")) {
                            sharedPartIndexes = sharedPartIndexes + clips.map { it.part.index }
                        }
                    },
                    onRetry = ::retryPart,
                    onHome = {
                        selectedUri = null
                        metadata = null
                        exportResult = null
                        previewClip = null
                        errorMessage = null
                        screen = AppScreen.HOME
                    },
                )

                AppScreen.SETTINGS -> SettingsScreen(
                    modifier = Modifier.fillMaxSize(),
                    settings = settings,
                    onModeChange = {
                        exportModeName = it.name
                        scope.launch { settingsStore.setDefaultMode(it) }
                    },
                    onPresetChange = {
                        presetName = it.name
                        scope.launch { settingsStore.setDefaultDurationPreset(it) }
                    },
                    onPrivacyChange = { scope.launch { settingsStore.setPrivacyAcknowledged(it) } },
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(
    modifier: Modifier,
    isReadingMetadata: Boolean,
    errorMessage: String?,
    onPickVideo: () -> Unit,
) {
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Make the next share easy.", style = MaterialTheme.typography.headlineLarge)
        Text(
            "Split one local video into numbered parts, keep the source read-only, and publish only closed files that pass validation.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Button(onClick = onPickVideo, enabled = !isReadingMetadata, modifier = Modifier.fillMaxWidth().height(52.dp)) {
            if (isReadingMetadata) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.width(20.dp).height(20.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(if (isReadingMetadata) "Reading video…" else "Choose a local video")
        }
        errorMessage?.let { ErrorCard(it) }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Offline by design", style = MaterialTheme.typography.titleLarge)
                Text("No INTERNET permission, account, ads, watermark or paid SDK. Your original URI is never modified.")
                HorizontalDivider()
                Text("Fast", fontWeight = FontWeight.Bold)
                Text("Copies compatible tracks from a safe keyframe. It never silently switches to Exact.")
                Text("Exact", fontWeight = FontWeight.Bold)
                Text("Uses Media3 Transformer for closer timing. It may be slower or change quality and size.")
            }
        }
    }
}

@Composable
private fun EditorScreen(
    modifier: Modifier,
    metadata: VideoMetadata?,
    errorMessage: String?,
    splitMethod: SplitMethod,
    presetName: String,
    customDuration: String,
    equalPartCount: String,
    trimStart: String,
    trimEnd: String,
    exportMode: ExportMode,
    plannedParts: List<PlannedPart>,
    planningError: String?,
    fastAssessments: List<FastBoundaryAssessment>,
    onSplitMethodChange: (SplitMethod) -> Unit,
    onPresetChange: (DurationPreset) -> Unit,
    onCustomDurationChange: (String) -> Unit,
    onEqualPartCountChange: (String) -> Unit,
    onTrimStartChange: (String) -> Unit,
    onTrimEndChange: (String) -> Unit,
    onExportModeChange: (ExportMode) -> Unit,
    onExport: () -> Unit,
) {
    val currentPreset = DurationPreset.valueOf(presetName)
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        metadata?.let {
            VideoPreview(uri = it.uri)
            Text(it.displayName, style = MaterialTheme.typography.titleLarge)
            Text(
                "${it.readableDuration} • ${it.width}×${it.height} • ${it.readableSize} • " +
                    (if (it.hasAudio) "audio" else "silent video") + " • rotation ${it.rotationDegrees}°",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        errorMessage?.let { ErrorCard(it) }
        Text("Split or trim", style = MaterialTheme.typography.titleLarge)
        ChoiceRow(
            choices = listOf(
                SplitMethod.DURATION to "Duration",
                SplitMethod.EQUAL_PARTS to "Equal parts",
                SplitMethod.TRIM to "One trim",
            ),
            selected = splitMethod,
            onSelected = onSplitMethodChange,
        )
        when (splitMethod) {
            SplitMethod.DURATION -> {
                ChoiceRow(
                    choices = listOf(
                        DurationPreset.CUSTOM to "Custom",
                        DurationPreset.SECONDS_15 to "15s",
                        DurationPreset.SECONDS_30 to "30s",
                        DurationPreset.SECONDS_60 to "60s",
                        DurationPreset.SECONDS_90 to "90s",
                    ),
                    selected = currentPreset,
                    onSelected = onPresetChange,
                )
                if (currentPreset == DurationPreset.CUSTOM) {
                    NumberField("Part duration in seconds", customDuration, onCustomDurationChange)
                }
                Text(
                    "Status preset is a configurable maximum; WhatsApp or another recipient may apply its own duration rules.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            SplitMethod.EQUAL_PARTS -> NumberField(
                label = "Number of parts",
                value = equalPartCount,
                onValueChange = onEqualPartCountChange,
            )

            SplitMethod.TRIM -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                NumberField("Start seconds", trimStart, onTrimStartChange, Modifier.weight(1f))
                NumberField("End seconds", trimEnd, onTrimEndChange, Modifier.weight(1f))
            }
        }
        planningError?.let { ErrorCard(it) }
        Text("Review ${plannedParts.size} part(s)", style = MaterialTheme.typography.titleLarge)
        plannedParts.forEach { part ->
            PartReviewCard(part, fastAssessments.firstOrNull { it.partIndex == part.index }?.warning)
        }
        Text("Export mode", style = MaterialTheme.typography.titleLarge)
        ChoiceRow(
            choices = listOf(ExportMode.FAST to "Fast copy", ExportMode.EXACT to "Exact re-encode"),
            selected = exportMode,
            onSelected = onExportModeChange,
        )
        Text(
            if (exportMode == ExportMode.FAST) {
                "Fast reports unsupported codecs and approximate keyframe starts instead of silently re-encoding."
            } else {
                "Exact runs Media3 Transformer on the main Looper and is validated after it closes."
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Button(
            onClick = onExport,
            enabled = plannedParts.isNotEmpty() && planningError == null,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Export in background") }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ExportingScreen(
    modifier: Modifier,
    progress: ExportProgress,
    mode: ExportMode,
    onCancel: () -> Unit,
) {
    Column(modifier = modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Exporting safely", style = MaterialTheme.typography.headlineMedium)
        Text(if (mode == ExportMode.FAST) "Fast stream copy" else "Exact Media3 re-encode")
        LinearProgressIndicator(progress = { progress.overallFraction }, modifier = Modifier.fillMaxWidth())
        Text("${(progress.overallFraction * 100).toInt()}% • ${progress.message}")
        Text("Part ${progress.currentPartIndex} of ${progress.totalParts} • ${progress.completedParts} validated")
        OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth().height(50.dp)) {
            Text("Cancel from app or notification")
        }
        Text("The foreground notification keeps the export visible while the app is backgrounded. Temporary files are removed on cancellation or failure.")
    }
}

@Composable
private fun ResultsScreen(
    modifier: Modifier,
    result: ExportBatchResult?,
    errorMessage: String?,
    previewClip: ValidatedClip?,
    sharedPartIndexes: Set<Int>,
    onPreview: (ValidatedClip) -> Unit,
    onClosePreview: () -> Unit,
    onShare: (ValidatedClip) -> Unit,
    onShareNext: () -> Unit,
    onShareAll: () -> Unit,
    onRetry: (FailedClip) -> Unit,
    onHome: () -> Unit,
) {
    val validated = result?.validatedClips.orEmpty().sortedBy { it.part.index }
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Results", style = MaterialTheme.typography.headlineMedium)
        errorMessage?.let { ErrorCard(it) }
        result?.let {
            if (it.cancelled) Text("Canceled safely. Earlier validated parts remain available.", color = MaterialTheme.colorScheme.error)
            if (validated.isNotEmpty()) {
                Text("${validated.size} validated part(s) ready", style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = onShareNext, modifier = Modifier.weight(1f)) { Text("Share next") }
                    OutlinedButton(onClick = onShareAll, modifier = Modifier.weight(1f)) { Text("Share all") }
                }
                Text("Share all sends the validated parts in numeric order. The share sheet decides whether WhatsApp Status accepts them.", style = MaterialTheme.typography.bodySmall)
            }
            if (previewClip != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Quick preview · ${previewClip.part.fileName}", style = MaterialTheme.typography.titleMedium)
                        VideoPreview(uri = previewClip.uri)
                        TextButton(onClick = onClosePreview) { Text("Close preview") }
                    }
                }
            }
            validated.forEach { clip ->
                ValidatedClipCard(
                    clip = clip,
                    shared = clip.part.index in sharedPartIndexes,
                    onPreview = { onPreview(clip) },
                    onShare = { onShare(clip) },
                )
            }
            it.failedClips.sortedBy { failed -> failed.part.index }.forEach { failed ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Part ${failed.part.index} needs a retry", style = MaterialTheme.typography.titleMedium)
                        Text(failed.message, color = MaterialTheme.colorScheme.error)
                        Text("Earlier validated parts are preserved; this candidate was deleted.")
                        OutlinedButton(onClick = { onRetry(failed) }) { Text("Retry Part ${failed.part.index}") }
                    }
                }
            }
            if (validated.isEmpty() && it.failedClips.isEmpty()) Text("No clip was published.")
        } ?: Text("No export result yet.")
        Button(onClick = onHome, modifier = Modifier.fillMaxWidth().height(50.dp)) { Text("Choose another video") }
    }
}

@Composable
private fun ValidatedClipCard(
    clip: ValidatedClip,
    shared: Boolean,
    onPreview: () -> Unit,
    onShare: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(clip.part.fileName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                if (shared) Text("Shared", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
            Text("${formatDuration(clip.durationMs)} • ${formatBytes(clip.sizeBytes)} • ${clip.mode.name}")
            clip.warning?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onPreview, modifier = Modifier.weight(1f)) { Text("Preview") }
                Button(onClick = onShare, modifier = Modifier.weight(1f)) { Text(if (shared) "Share again" else "Share") }
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    modifier: Modifier,
    settings: AppSettings,
    onModeChange: (ExportMode) -> Unit,
    onPresetChange: (DurationPreset) -> Unit,
    onPrivacyChange: (Boolean) -> Unit,
) {
    Column(modifier = modifier.verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Defaults", style = MaterialTheme.typography.headlineMedium)
        Text("These preferences only change the next export; they never upload or store source media.")
        Text("Default mode", style = MaterialTheme.typography.titleMedium)
        ChoiceRow(
            choices = listOf(ExportMode.FAST to "Fast", ExportMode.EXACT to "Exact"),
            selected = settings.defaultMode,
            onSelected = onModeChange,
        )
        Text("Default duration preset", style = MaterialTheme.typography.titleMedium)
        ChoiceRow(
            choices = listOf(
                DurationPreset.SECONDS_15 to "15s",
                DurationPreset.SECONDS_30 to "30s",
                DurationPreset.SECONDS_60 to "60s",
                DurationPreset.SECONDS_90 to "90s",
            ),
            selected = settings.defaultDurationPreset,
            onSelected = onPresetChange,
        )
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Offline privacy pledge", style = MaterialTheme.typography.titleMedium)
                Text("VideoSplitter has no INTERNET permission. Source URIs are read-only, processing stays on-device, and only validated outputs are published to the device gallery.")
                OutlinedButton(onClick = { onPrivacyChange(!settings.privacyAcknowledged) }) {
                    Text(if (settings.privacyAcknowledged) "Privacy pledge acknowledged" else "Acknowledge privacy pledge")
                }
            }
        }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("About and notices", style = MaterialTheme.typography.titleMedium)
                Text("Video Splitter V1 • offline-first utility")
                Text("Media3, AndroidX and Compose are open-source dependencies under their respective Apache-2.0 notices. No GPL code is copied into this app.")
                Text("The WhatsApp Status preset is only a configurable duration suggestion; WhatsApp controls the final share destination rules.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun PartReviewCard(part: PlannedPart, warning: String?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("Part ${part.index}: ${part.fileName}", style = MaterialTheme.typography.titleMedium)
            Text("${formatDuration(part.range.startMs)} → ${formatDuration(part.range.endMs)} (${formatDuration(part.range.durationMs)})")
            warning?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun <T> ChoiceRow(choices: List<Pair<T, String>>, selected: T, onSelected: (T) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        choices.forEach { (choice, label) ->
            val isSelected = choice == selected
            Button(
                onClick = { onSelected(choice) },
                colors = if (isSelected) ButtonDefaults.buttonColors() else ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
                modifier = Modifier.height(48.dp),
            ) { Text(label) }
        }
    }
}

@Composable
private fun NumberField(label: String, value: String, onValueChange: (String) -> Unit, modifier: Modifier = Modifier.fillMaxWidth()) {
    OutlinedTextField(
        value = value,
        onValueChange = { input -> onValueChange(input.filter(Char::isDigit).take(6)) },
        label = { Text(label) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = modifier,
    )
}

@Composable
private fun ErrorCard(message: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(message, modifier = Modifier.padding(14.dp), color = MaterialTheme.colorScheme.error)
    }
}

private data class PlanResult(val parts: List<PlannedPart>, val error: String?)

private fun buildPlan(
    metadata: VideoMetadata,
    splitMethod: SplitMethod,
    presetName: String,
    customDuration: String,
    equalPartCount: String,
    trimStart: String,
    trimEnd: String,
): PlanResult {
    val result = runCatching {
        when (splitMethod) {
            SplitMethod.DURATION -> {
                val preset = DurationPreset.valueOf(presetName)
                SplitPlanner.splitByPreset(
                    sourceName = metadata.displayName,
                    sourceDurationMs = metadata.durationMs,
                    preset = preset,
                    customSeconds = if (preset == DurationPreset.CUSTOM) parseDurationSeconds(customDuration) else null,
                )
            }

            SplitMethod.EQUAL_PARTS -> SplitPlanner.splitIntoEqualParts(
                sourceName = metadata.displayName,
                sourceDurationMs = metadata.durationMs,
                partCount = equalPartCount.toIntOrNull() ?: error("Enter at least two parts"),
            )

            SplitMethod.TRIM -> SplitPlanner.trim(
                sourceName = metadata.displayName,
                sourceDurationMs = metadata.durationMs,
                startMs = (trimStart.toLongOrNull() ?: error("Enter a trim start")) * 1_000L,
                endMs = (trimEnd.toLongOrNull() ?: error("Enter a trim end")) * 1_000L,
            ).let(::listOf)
        }
    }
    return result.fold({ PlanResult(it, null) }, { PlanResult(emptyList(), it.message ?: "Enter valid split values") })
}

private fun selectedHardLimitMs(splitMethod: SplitMethod, presetName: String, customDuration: String): Long? = when (splitMethod) {
    SplitMethod.DURATION -> {
        val preset = DurationPreset.valueOf(presetName)
        if (preset == DurationPreset.CUSTOM) parseDurationSeconds(customDuration)?.times(1_000L) else preset.seconds?.times(1_000L)
    }
    SplitMethod.EQUAL_PARTS, SplitMethod.TRIM -> null
}

private fun PlannedPart.toExportPart(maxDurationMs: Long): ExportPart = ExportPart(index, range.startMs, range.endMs, fileName, maxDurationMs)

private fun Throwable.userMessage(): String = when (this) {
    is MediaProbeException -> message ?: "Could not read the selected video"
    else -> message ?: "The operation could not be completed"
}

private fun mergeRetryResult(old: ExportBatchResult, retry: ExportBatchResult, partIndex: Int): ExportBatchResult = ExportBatchResult(
    validatedClips = (old.validatedClips.filter { it.part.index != partIndex } + retry.validatedClips).sortedBy { it.part.index },
    failedClips = (old.failedClips.filter { it.part.index != partIndex } + retry.failedClips).sortedBy { it.part.index },
    cancelled = retry.cancelled,
)

private fun shareClips(context: Context, clips: List<ValidatedClip>, title: String): Boolean {
    if (clips.isEmpty()) return false
    val uris = clips.sortedBy { it.part.index }.map { it.uri }
    val shareIntent = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).apply {
            type = "video/mp4"
            putExtra(Intent.EXTRA_STREAM, uris.single())
        }
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "video/mp4"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
        }
    }.apply {
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        var grants = ClipData.newRawUri(title, uris.first())
        uris.drop(1).forEach { grants.addItem(ClipData.Item(it)) }
        clipData = grants
    }
    return runCatching {
        context.startActivity(Intent.createChooser(shareIntent, title))
        true
    }.getOrDefault(false)
}
