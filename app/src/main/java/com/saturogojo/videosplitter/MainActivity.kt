package com.saturogojo.videosplitter

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.content.ContextCompat
import androidx.compose.ui.unit.dp
import com.saturogojo.videosplitter.core.DurationPreset
import com.saturogojo.videosplitter.core.PlannedPart
import com.saturogojo.videosplitter.core.SplitPlanner
import com.saturogojo.videosplitter.core.parseDurationSeconds
import com.saturogojo.videosplitter.engine.ExportBatchResult
import com.saturogojo.videosplitter.engine.ExportMode
import com.saturogojo.videosplitter.engine.ExportPart
import com.saturogojo.videosplitter.engine.ExportProgress
import com.saturogojo.videosplitter.engine.ExportRequest
import com.saturogojo.videosplitter.engine.FastBoundaryAnalyzer
import com.saturogojo.videosplitter.engine.FastBoundaryAssessment
import com.saturogojo.videosplitter.engine.FailedClip
import com.saturogojo.videosplitter.engine.SplitEngine
import com.saturogojo.videosplitter.engine.ValidatedClip
import com.saturogojo.videosplitter.media.MediaProbe
import com.saturogojo.videosplitter.media.MediaProbeException
import com.saturogojo.videosplitter.media.VideoMetadata
import com.saturogojo.videosplitter.media.VideoPicker
import com.saturogojo.videosplitter.media.VideoPreview
import com.saturogojo.videosplitter.media.formatBytes
import com.saturogojo.videosplitter.media.formatDuration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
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
    val engine = remember { SplitEngine(context) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var screen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var metadata by remember { mutableStateOf<VideoMetadata?>(null) }
    var isReadingMetadata by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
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
    var exportJob by remember { mutableStateOf<Job?>(null) }
    var cancellationRequested by remember { mutableStateOf(false) }
    var pendingLegacyExport by remember { mutableStateOf<List<ExportPart>?>(null) }
    var legacyPermissionResult by remember { mutableStateOf<Boolean?>(null) }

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
        metadata?.let { buildPlan(it, splitMethod, presetName, customDuration, equalPartCount, trimStart, trimEnd) }
    }
    val plannedParts = planning?.parts.orEmpty()
    val planningError = planning?.error
    val exportParts = remember(plannedParts, splitMethodName, presetName, customDuration) {
        val maxDurationMs = selectedHardLimitMs(splitMethod, presetName, customDuration)
        plannedParts.map { part -> part.toExportPart(maxDurationMs ?: part.range.durationMs) }
    }
    var fastAssessments by remember { mutableStateOf<List<FastBoundaryAssessment>>(emptyList()) }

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

    fun launchVideoPicker() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            photoPickerLauncher.launch(VideoPicker.photoPickerRequest)
        } else {
            documentPickerLauncher.launch(VideoPicker.documentMimeTypes())
        }
    }

    fun startExport(parts: List<ExportPart> = exportParts) {
        val uri = selectedUri ?: return
        if (parts.isEmpty()) {
            errorMessage = planningError ?: "Choose a valid split or trim range first"
            return
        }
        if (
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            pendingLegacyExport = parts
            legacyPermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }
        val request = ExportRequest(
            sourceUri = uri,
            sourceName = metadata?.displayName ?: "video",
            parts = parts,
            mode = exportMode,
        )
        errorMessage = null
        exportResult = null
        cancellationRequested = false
        exportProgress = ExportProgress(0, parts.size, parts.first().index, 0f, "Preparing export")
        screen = AppScreen.EXPORTING
        exportJob = scope.launch {
            val result = runCatching {
                engine.export(request) { progress ->
                    mainHandler.post { exportProgress = progress }
                }
            }
            result.onSuccess {
                exportResult = it
                screen = AppScreen.RESULTS
            }.onFailure {
                errorMessage = it.userMessage()
                screen = AppScreen.RESULTS
            }
        }
    }

    LaunchedEffect(legacyPermissionResult) {
        val granted = legacyPermissionResult ?: return@LaunchedEffect
        legacyPermissionResult = null
        val pending = pendingLegacyExport
        pendingLegacyExport = null
        if (granted && pending != null) {
            startExport(pending)
        } else if (!granted) {
            errorMessage = "Write permission is required on Android 8 or 9 to publish into Movies/VideoSplitter."
        }
    }

    fun retryPart(failedPart: FailedClip) {
        val uri = selectedUri ?: return
        errorMessage = null
        val request = ExportRequest(
            sourceUri = uri,
            sourceName = metadata?.displayName ?: "video",
            parts = listOf(failedPart.part),
            mode = exportMode,
        )
        cancellationRequested = false
        exportProgress = ExportProgress(0, 1, failedPart.part.index, 0f, "Retrying Part ${failedPart.part.index}")
        screen = AppScreen.EXPORTING
        exportJob = scope.launch {
            val retried = runCatching {
                engine.export(request) { progress ->
                    mainHandler.post { exportProgress = progress }
                }
            }
            retried.onSuccess { retryResult ->
                val oldResult = exportResult
                exportResult = if (oldResult == null) {
                    retryResult
                } else {
                    ExportBatchResult(
                        validatedClips = (oldResult.validatedClips + retryResult.validatedClips)
                            .sortedBy { it.part.index },
                        failedClips = (oldResult.failedClips.filter { it.part.index != failedPart.part.index } + retryResult.failedClips)
                            .sortedBy { it.part.index },
                        cancelled = retryResult.cancelled,
                    )
                }
                screen = AppScreen.RESULTS
            }.onFailure {
                errorMessage = it.userMessage()
                screen = AppScreen.RESULTS
            }
        }
    }

    DisposableEffect(engine) {
        onDispose {
            engine.cancel()
            mainHandler.removeCallbacksAndMessages(null)
        }
    }

    LaunchedEffect(selectedUri, exportParts) {
        val uri = selectedUri
        if (uri != null && exportParts.isNotEmpty()) {
            fastAssessments = runCatching {
                withContext(Dispatchers.IO) {
                    FastBoundaryAnalyzer.assess(context, uri, exportParts)
                }
            }.getOrDefault(emptyList())
        } else {
            fastAssessments = emptyList()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Video Splitter") },
                navigationIcon = {
                    if (screen != AppScreen.HOME && screen != AppScreen.EXPORTING) {
                        TextButton(onClick = {
                            engine.cancel()
                            screen = AppScreen.HOME
                        }) { Text("Home") }
                    }
                },
            )
        },
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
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
                    onPresetChange = { presetName = it.name },
                    onCustomDurationChange = { customDuration = it },
                    onEqualPartCountChange = { equalPartCount = it },
                    onTrimStartChange = { trimStart = it },
                    onTrimEndChange = { trimEnd = it },
                    onExportModeChange = { exportModeName = it.name },
                    onExport = { startExport() },
                )

                AppScreen.EXPORTING -> ExportingScreen(
                    modifier = Modifier.fillMaxSize(),
                    progress = exportProgress,
                    mode = exportMode,
                    cancellationRequested = cancellationRequested,
                    onCancel = {
                        cancellationRequested = true
                        engine.cancel()
                    },
                )

                AppScreen.RESULTS -> ResultsScreen(
                    modifier = Modifier.fillMaxSize(),
                    result = exportResult,
                    errorMessage = errorMessage,
                    onShare = { shareVideo(context, it) { errorMessage = it } },
                    onRetry = ::retryPart,
                    onHome = {
                        screen = AppScreen.HOME
                        exportResult = null
                    },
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
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Make a clean copy of a local video", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Offline by design. The source file stays read-only; only closed and validated clips are published.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Button(onClick = onPickVideo, enabled = !isReadingMetadata, modifier = Modifier.fillMaxWidth()) {
            if (isReadingMetadata) {
                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.height(20.dp).width(20.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(if (isReadingMetadata) "Reading video…" else "Choose a video")
        }
        errorMessage?.let { ErrorCard(it) }
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Two explicit modes", style = MaterialTheme.typography.titleMedium)
                Text("Fast", style = MaterialTheme.typography.labelLarge)
                Text("Copies compatible tracks at safe keyframe boundaries. It may start early and never silently re-encodes.")
                Text("Exact", style = MaterialTheme.typography.labelLarge)
                Text("Re-encodes with Media3 Transformer for closer requested cuts. It is slower and can change quality or size.")
            }
        }
        Text("No upload • no account • no ads • no watermark", style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun EditorScreen(
    modifier: Modifier,
    metadata: VideoMetadata?,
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
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        metadata?.let {
            VideoPreview(uri = it.uri)
            Text(it.displayName, style = MaterialTheme.typography.titleLarge)
            Text(
                "${it.readableDuration} • ${it.width}×${it.height} • ${it.readableSize} • " +
                    (if (it.hasAudio) "audio" else "no audio") +
                    " • rotation ${it.rotationDegrees}°",
                style = MaterialTheme.typography.bodyMedium,
            )
        }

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
            }

            SplitMethod.EQUAL_PARTS -> NumberField(
                label = "Number of parts",
                value = equalPartCount,
                onValueChange = onEqualPartCountChange,
            )

            SplitMethod.TRIM -> {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    NumberField("Start seconds", trimStart, onTrimStartChange, Modifier.weight(1f))
                    NumberField("End seconds", trimEnd, onTrimEndChange, Modifier.weight(1f))
                }
            }
        }

        planningError?.let { ErrorCard(it) }
        Text("Review ${plannedParts.size} part(s)", style = MaterialTheme.typography.titleLarge)
        if (plannedParts.isEmpty() && planningError == null) {
            Text("Enter a valid range to see the planned parts.")
        }
        plannedParts.forEach { part ->
            val warning = fastAssessments.firstOrNull { it.partIndex == part.index }?.warning
            PartReviewCard(part, warning)
        }

        Text("Export mode", style = MaterialTheme.typography.titleLarge)
        ChoiceRow(
            choices = listOf(ExportMode.FAST to "Fast copy", ExportMode.EXACT to "Exact re-encode"),
            selected = exportMode,
            onSelected = onExportModeChange,
        )
        if (exportMode == ExportMode.FAST) {
            Text(
                "Fast does not silently switch to Exact. A codec or boundary failure is reported and the temporary output is removed.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
            )
        } else {
            Text("Exact can be slower, lossy and larger or smaller because it re-encodes.", style = MaterialTheme.typography.bodyMedium)
        }
        Button(
            onClick = onExport,
            enabled = plannedParts.isNotEmpty() && planningError == null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Export validated clips") }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun ExportingScreen(
    modifier: Modifier,
    progress: ExportProgress,
    mode: ExportMode,
    cancellationRequested: Boolean,
    onCancel: () -> Unit,
) {
    Column(
        modifier = modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Exporting", style = MaterialTheme.typography.headlineMedium)
        Text(if (mode == ExportMode.FAST) "Fast stream copy" else "Exact Media3 re-encode")
        LinearProgressIndicator(
            progress = { progress.overallFraction },
            modifier = Modifier.fillMaxWidth(),
        )
        Text("${(progress.overallFraction * 100).toInt()}% • ${progress.message}")
        Text("Parts completed: ${progress.completedParts}/${progress.totalParts}")
        if (!cancellationRequested) {
            OutlinedButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel and clean temporary output")
            }
        } else {
            Text("Cancelling… temporary output will not be published.", color = MaterialTheme.colorScheme.error)
        }
        Text(
            "A clip appears in the gallery only after the closed file passes duration and track validation.",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun ResultsScreen(
    modifier: Modifier,
    result: ExportBatchResult?,
    errorMessage: String?,
    onShare: (ValidatedClip) -> Unit,
    onRetry: (FailedClip) -> Unit,
    onHome: () -> Unit,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Results", style = MaterialTheme.typography.headlineMedium)
        errorMessage?.let { ErrorCard(it) }
        result?.let { export ->
            if (export.cancelled) {
                Text("Export cancelled. Temporary files were cleaned; validated earlier clips remain shareable.", color = MaterialTheme.colorScheme.error)
            }
            if (export.validatedClips.isEmpty() && export.failedClips.isEmpty()) {
                Text("No clip was published.")
            }
            export.validatedClips.forEach { ValidatedClipCard(it, onShare) }
            export.failedClips.forEach { failed ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Part ${failed.part.index} was not published", style = MaterialTheme.typography.titleMedium)
                        Text(failed.message, color = MaterialTheme.colorScheme.error)
                        Text("The candidate was deleted. Retry only this part.", style = MaterialTheme.typography.bodyMedium)
                        OutlinedButton(onClick = { onRetry(failed) }) { Text("Retry Part ${failed.part.index}") }
                    }
                }
            }
        }
        Button(onClick = onHome, modifier = Modifier.fillMaxWidth()) { Text("Choose another video") }
    }
}

@Composable
private fun ValidatedClipCard(clip: ValidatedClip, onShare: (ValidatedClip) -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(clip.part.fileName, style = MaterialTheme.typography.titleMedium)
            Text("${formatDuration(clip.durationMs)} • ${formatBytes(clip.sizeBytes)} • ${clip.mode.name}")
            clip.warning?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(onClick = { onShare(clip) }) { Text("Share") }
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
private fun <T> ChoiceRow(
    choices: List<Pair<T, String>>,
    selected: T,
    onSelected: (T) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        choices.forEach { (choice, label) ->
            val isSelected = choice == selected
            Button(
                onClick = { onSelected(choice) },
                colors = if (isSelected) {
                    ButtonDefaults.buttonColors()
                } else {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            ) { Text(label) }
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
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
        Text(
            text = message,
            modifier = Modifier.padding(14.dp),
            color = MaterialTheme.colorScheme.error,
        )
    }
}

private data class PlanResult(
    val parts: List<PlannedPart>,
    val error: String?,
)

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
                    customSeconds = if (preset == DurationPreset.CUSTOM) {
                        parseDurationSeconds(customDuration)
                    } else {
                        null
                    },
                )
            }

            SplitMethod.EQUAL_PARTS -> SplitPlanner.splitIntoEqualParts(
                sourceName = metadata.displayName,
                sourceDurationMs = metadata.durationMs,
                partCount = equalPartCount.toIntOrNull() ?: error("Enter at least two parts"),
            )

            SplitMethod.TRIM -> {
                val startSeconds = trimStart.toLongOrNull() ?: error("Enter a trim start")
                val endSeconds = trimEnd.toLongOrNull() ?: error("Enter a trim end")
                SplitPlanner.trim(
                    sourceName = metadata.displayName,
                    sourceDurationMs = metadata.durationMs,
                    startMs = startSeconds * 1_000L,
                    endMs = endSeconds * 1_000L,
                ).let(::listOf)
            }
        }
    }
    return result.fold(
        onSuccess = { PlanResult(it, null) },
        onFailure = { PlanResult(emptyList(), it.message ?: "Enter valid split values") },
    )
}

private fun selectedHardLimitMs(
    splitMethod: SplitMethod,
    presetName: String,
    customDuration: String,
): Long? = when (splitMethod) {
    SplitMethod.DURATION -> {
        val preset = DurationPreset.valueOf(presetName)
        if (preset == DurationPreset.CUSTOM) {
            parseDurationSeconds(customDuration)?.times(1_000L)
        } else {
            preset.seconds?.times(1_000L)
        }
    }

    SplitMethod.EQUAL_PARTS,
    SplitMethod.TRIM -> null
}

private fun PlannedPart.toExportPart(maxDurationMs: Long): ExportPart = ExportPart(
    index = index,
    rangeStartMs = range.startMs,
    rangeEndMs = range.endMs,
    fileName = fileName,
    maxDurationMs = maxDurationMs,
)

private fun Throwable.userMessage(): String = when (this) {
    is MediaProbeException -> message ?: "Could not read the selected video"
    else -> message ?: "The operation could not be completed"
}

private fun shareVideo(context: Context, clip: ValidatedClip, onError: (String) -> Unit) {
    runCatching {
        context.startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "video/mp4"
                    putExtra(Intent.EXTRA_STREAM, clip.uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                },
                "Share ${clip.part.fileName}",
            ),
        )
    }.onFailure { onError(it.userMessage()) }
}
