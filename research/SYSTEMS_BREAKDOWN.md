# Video Splitter: a systems-level breakdown

## Which “Video Splitter”?

“Video Splitter” here means the **offline Android video splitter and trimmer in this repository** — a Kotlin/Compose app targeting an ordinary Android phone (the user's Oppo A96, Android 13 reported), not a cloud service, a browser video editor, or one of the many unrelated apps with the same name.

There are three distinct artifacts in this repo that are easy to confuse:

| Artifact | What it is |
|---|---|
| `app/` + `core/` | The native Android implementation (Kotlin, Jetpack Compose, Android `MediaExtractor`/`MediaMuxer`, Media3 1.11.2). This is the real system described below. |
| `preview/` | A static HTML/CSS/JS clickable flow reference (plus a single-file `VIDEO-SPLITER-APP_CLICKABLE_PROTOTYPE.html`). It simulates the UI with a filename; it never reads video bytes. |
| `research/` | Design, evidence, source registry and test-plan documents that define the constraints and gates. |

> **In one sentence:** Video Splitter makes an Android phone act as a local, privacy-preserving segment exporter — it reads a picked video read-only, plans non-overlapping time ranges, cuts them through one of two explicit engines, validates the closed files against a hard duration bound, and only then publishes them to the gallery or shares them.

**Status honesty note:** this is a **source-complete first testable half milestone**, not a validated product. No Android compile, unit-test run, APK build, installation, or Oppo A96 device test has run yet. Everything below describes what the code *does* and what the project *requires*, not proven runtime behavior.

---

## 1. Core Purpose & Overview

### What problem does it solve?

A phone holds one long video, but the user needs short, ordered pieces — commonly for WhatsApp Status (90-second segments), but also for general sharing or trimming. Most convenient tools require uploading the file, add watermarks or ads, or silently re-encode and degrade quality. Video Splitter is built around a stricter contract:

- The **source URI is read-only**. The original file is never edited, replaced or deleted.
- **No network access at all** — the manifest has no `INTERNET` permission; no upload, account, ad, watermark, paid API or paid SDK.
- **A chosen maximum is a hard upper bound** on the actual output's longest track, not just a UI label.
- **No corrupt gallery items** — nothing is published until the finished, closed file has been validated.

### Who is it for?

The primary device is the user's **Oppo A96 (CPH2333, Snapdragon 680)**, reported as Android 13. The app supports Android 8.0 (API 26) through target API 36; Android 8/9 need a legacy storage permission and a different publication route. The physical A96 is a mandatory gate for every milestone — an emulator, static analysis or CI result cannot substitute for it.

### What it does—and does not—do

| Does | Does not |
|---|---|
| Split by duration (15/30/60/90 s presets or custom `seconds`/`mm:ss`), split into equal parts, trim one range | Split by **file size** (V2 idea, not implemented) |
| Two explicit export modes: **Fast** (bit-preserving stream copy) and **Exact** (re-encode) | Silently fall back from Fast to Exact |
| Warn before export when Fast must start at an earlier keyframe or cap the end | Guarantee frame-accurate cuts in Fast mode |
| Validate the closed MP4 (container duration, per-track end, video track present) before publication | Trust Media3/Extractor clip endpoints as final-file proof |
| Publish to `Movies/VideoSplitter/`, preview, share one/next/all, retry failed parts | Run a full video editor (filters, text, transitions, merging, cropping, speed) |
| Run offline in a foreground service with cancellation and progress | Process video in the browser preview, upload, or require an account |

---

## 2. System Architecture & Components

The cleanest way to read the system is to separate the **planning layer** (pure arithmetic) from the **media pipeline** (Android codecs and files) and the **publication boundary** (where private temp files become gallery items).

```text
         User  (pick a video, choose method / mode / preset)
            │
            ▼
┌────────────────────── MainActivity (Compose) ────────────────────┐
│  HOME → EDITOR → EXPORTING → RESULTS / SETTINGS                  │
│  Photo Picker / ACTION_OPEN_DOCUMENT   •   ExoPlayer preview     │
│  SettingsStore (DataStore preferences, no media bytes)           │
└──────┬───────────────────────────┬───────────────────────────────┘
       │ read-only Uri             │ ExportRequest (Intent extras)
       ▼                           ▼
  MediaProbe              ┌──── ExportForegroundService ────┐
  (duration, size,        │ notification, wake lock, cancel │
   tracks, rotation)      │ ExportSession StateFlow bridge  │
       │                  └───────────────┬─────────────────┘
       ▼                                  ▼
┌─ core (pure Kotlin) ─┐        ┌──── SplitEngine ────┐
│ SplitPlanner         │───────▶│ one part at a time  │
│ DurationPreset       │ parts  │ private cache temp  │
│ TimeRangeMs / names  │        └──┬───────────────┬──┘
└──────────────────────┘           │               │
                     ExportMode.FAST      ExportMode.EXACT
                           │               │
                           ▼               ▼
             FastBoundaryAnalyzer   ExactTransformerExporter
             FastStreamCopyExporter  (Media3 Transformer 1.11.2)
             (MediaExtractor +       clipping + re-encode
              MediaMuxer, PTS shift) + explicit cancel
                           │               │
                           └───────┬───────┘
                                   ▼
                    OutputBoundsValidator  ← closed temp file
                    (container + every track ≤ maxDurationMs)
                                   │ pass
                                   ▼
                       MediaStorePublisher
                    Android 10+: pending MediaStore row
                    Android 8/9: file + FileProvider URI
                                   │
                                   ▼
               Gallery (Movies/VideoSplitter) → Preview / Share / Retry
```

### A. Module split and build contract

Two Gradle modules plus a static preview:

- **`core`** (`com.saturogojo.videosplitter.core`): plain Kotlin, no Android dependencies. Owns `SplitPlanner`, `TimeRangeMs`, `PlannedPart`, `DurationPreset`, `BuildDefaults`, `ProductStage` and `parseDurationSeconds`. This is where deterministic arithmetic and JUnit tests live without needing a phone.
- **`app`**: everything Android — Compose UI, Media3, foreground service, exporters, storage and settings. `minSdk = 26`, `targetSdk = 36`, `compileSdk = 36`, Java/Kotlin toolchain 17, Compose BOM `2025.10.00`, Media3 `1.11.2`, AGP `8.13.2`, Kotlin `2.2.21`. Packaging sets `useLegacyPackaging = false` so native libraries stay uncompressed and 16 KiB page-aligned.
- **`preview`**: static HTML/CSS/JS design checkpoint, plus root `index.html` / `vercel.json` gateway. No backend and no video processing.

Identity (`Video Splitter` / `com.saturogojo.videosplitter`) and version `0.1.0` are explicitly **provisional** until confirmed before release setup; signing credentials stay outside the repository.

### B. UI shell and settings

`MainActivity.kt` hosts one `ComponentActivity` with `enableEdgeToEdge()` and a Compose `Scaffold`. Screen state is `AppScreen` (`HOME`, `EDITOR`, `EXPORTING`, `RESULTS`, `SETTINGS`), with the screen and most editor fields held in `rememberSaveable` so rotation survives.

- `HomeScreen` — pick a video.
- `EditorScreen` — method (`DURATION`, `EQUAL_PARTS`, `TRIM`), preset, custom duration, part count, trim start/end, `ExportMode`, part list with Fast boundary warnings, storage preflight message and Export button.
- `ExportingScreen` — progress bar, mode label and Cancel.
- `ResultsScreen` — validated clips, failed parts with Retry, inline preview, "Share next" (ordered Status flow), "Share all", per-part share.
- `SettingsScreen` — default mode, default preset, privacy acknowledgement.

`SettingsStore` persists only three preferences in DataStore (`default_mode`, `default_duration_preset`, `privacy_acknowledged`); media bytes and export results never live there. `ExportSession` is a **process-local `MutableStateFlow`** used as a bridge between the foreground service and Compose UI — it is not a persistent job queue.

### C. Picker and metadata probe

`VideoPicker` centralizes the two picker contracts so the app never asks for broad media access:

- Android 13+ (API 33): `ActivityResultContracts.PickVisualMedia` with `VideoOnly`.
- Android 8–12: `ActivityResultContracts.OpenDocument` with `video/*`.

`MediaProbe.read()` takes a persistable read URI permission where available, then uses `MediaMetadataRetriever` for duration, width, height and rotation, `ContentResolver` (`OpenableColumns`) or `AssetFileDescriptor` for display name and size, and `MediaExtractor` to enumerate track MIME types. It rejects files with no readable duration or no video track. `ExoPlayer` / `PlayerView` in `VideoPreview` supplies basic playback preview.

### D. Pure-Kotlin planner (`core`)

`SplitPlanner` converts a source duration and a method into `List<PlannedPart>` — each with a half-open `TimeRangeMs(startMs, endMs)`, a 1-based index and a deterministic sanitized filename (`<base>_part_01.mp4`, `<base>_trim.mp4`).

- `splitByDuration` / `splitByPreset`: walks `startMs` forward to `sourceDurationMs`, clamping the final remainder.
- `splitIntoEqualParts`: uses `floor(duration * index / count)` computed as `whole * index + remainder * index / count` to avoid overflowing a multiplication of two large values, and to preserve every millisecond with no gap or overlap.
- `trim`: validates `0 <= startMs < endMs <= sourceDurationMs`.

`BuildDefaults.whatsappStatusMaximumSeconds = 90L`; `DurationPreset` offers `CUSTOM`, `15`, `30`, `60`, `90` seconds. `parseDurationSeconds` accepts either plain seconds or `mm:ss` and rejects negative or ambiguous input.

> Think of `core` as the **bill of materials** for the export: exact ranges and names, with no knowledge of codecs, keyframes or files.

### E. Fast path: bit-preserving copy

The implemented Fast path uses **platform `MediaExtractor` + `MediaMuxer`**, not Media3 (an earlier design note in `research/ARCHITECTURE.md` proposed `MediaExtractorCompat` — see §5 for this plan-vs-code difference).

1. `FastBoundaryAnalyzer.assess()` inspects the planned parts before export: for each non-zero start it seeks the video track with `SEEK_TO_PREVIOUS_SYNC` and records the previous sync sample time. Any backward move or end cap becomes a **visible warning**, never a silent change.
2. `FastStreamCopyExporter.export()` picks `safeStartMs` (previous keyframe) and `effectiveEndMs = min(rangeEndMs, safeStartMs + maxDurationMs)`, selects video/audio MIME tracks, copies their `MediaFormat`s into an MP4 muxer, preserves the rotation hint (`90/180/270`), and seeks once to `SEEK_TO_PREVIOUS_SYNC`.
3. Samples are looped in timestamp order, skipped before `safeStartMs`, dropped at or after `endUs`, and written with **normalized PTS** (`sampleTimeUs - safeStartMs * 1_000L`) and translated sync/partial flags. Encrypted samples are rejected. Progress is reported from the last copied sample time.

Fast preserves original encoded bits and is quick, but it can only start on a keyframe/sample boundary and can only copy what `MediaMuxer` accepts. If no samples fall inside the range, or the codec/container is unsupported, the part fails with a message suggesting Exact — **it does not switch modes by itself**.

### F. Exact path: Media3 Transformer re-encode

`ExactTransformerExporter` wraps `androidx.media3.transformer.Transformer` (1.11.2) in a `suspendCancellableCoroutine`:

- Constructs `Transformer.Builder(...).experimentalSetTrimOptimizationEnabled(false)` — the implemented code deliberately disables trim optimisation, so Exact is a plain clipped re-encode rather than a hybrid copy.
- Builds a `MediaItem` with `ClippingConfiguration.setStartPositionMs/ setEndPositionMs` and an `EditedMediaItem`.
- Construction, `start()` and `getProgress()` polling (every 150 ms on `Handler(Looper.getMainLooper())`) happen on the main thread; `Transformer.Listener` settles the continuation on completion or `ExportException`.
- Cancellation is cooperative through `ExportCancellationToken`, which invokes a registered cancel action (`transformer.cancel()`); coroutine cancellation also deletes the temp file.

Exact can seek closer to the requested time and handle inputs Fast cannot copy, at the cost of speed, battery, heat and video quality; codec, bitrate, HDR and size may change and are reported in results.

### G. Background execution, orchestration and cancellation

`ExportForegroundService` receives an `ExportRequest` encoded in Intent extras (operation id, source URI/name, mode, parallel arrays for part indexes, starts, ends, names and max-duration limits). `decodeRequest` rejects mismatched array lengths.

- `startAsForeground()` calls `startForeground` with `FOREGROUND_SERVICE_TYPE_MEDIA_PROCESSING` on API 35+, falling back to `DATA_SYNC` if an OEM policy refuses it; `dataSync|mediaProcessing` are declared in the manifest along with `POST_NOTIFICATIONS`, `WAKE_LOCK`, `FOREGROUND_SERVICE*` and `WRITE_EXTERNAL_STORAGE` capped at `maxSdkVersion="28"`. No `INTERNET`.
- A `PowerManager.WakeLock` is held during the run; the notification shows per-part progress and a Cancel action. `START_NOT_STICKY` means a killed service is not auto-restarted.
- `ExportSession` publishes `ExportServiceState` (`IDLE`, `RUNNING`, `COMPLETED`, `CANCELLED`, `FAILED`) for the UI; `MainActivity` consumes the terminal operation once via `handledOperationId`.
- `SplitEngine.export()` runs on `Dispatchers.IO`, cleans stale `videosplitter-*.mp4` cache files, then loops parts **one at a time**: create private temp in `cacheDir` → run Fast or Exact → `OutputBoundsValidator.validate(tempFile, part.maxDurationMs)` → `MediaStorePublisher.publishValidated(...)` → delete temp → report progress. On failure, cancellation or validation rejection it deletes the temp file, records a `FailedClip` with a user-facing message, keeps already-validated parts, and continues or breaks cleanly.
- `StoragePreflight.check()` uses `StatFs` on `cacheDir` and requires `max(128 MiB, sourceSize) + 32 MiB` before starting; it is deliberately conservative.

### H. The publication boundary

`OutputBoundsValidator` is the safety gate. On the **closed** temporary MP4 it checks:

1. Non-empty readable file and positive `maxDurationMs`.
2. `MediaMetadataRetriever.METADATA_KEY_DURATION` ≤ `maxDurationMs`.
3. At least one video track via `MediaExtractor`, with readable samples.
4. For every video/audio track: `max(last observed sample time, declared KEY_DURATION)`, rounded up to milliseconds, ≤ `maxDurationMs`.

Any over-limit container or track throws `OutputValidationException` → temp deleted → nothing reaches the gallery. This exists precisely because a clip endpoint alone is not final-file proof (B-frames can carry frames past the requested end, and AAC encoder frames can leave an audio tail).

`MediaStorePublisher` publishes only validated files:

- **Android 10+ (API 29+)**: insert a `MediaStore.Video.Media` row under `Movies/VideoSplitter` with `IS_PENDING = 1`, stream the temp file into `openOutputStream`, then update `IS_PENDING = 0`. Any error deletes the pending row.
- **Android 8/9**: copy into `Movies/VideoSplitter` (requiring `WRITE_EXTERNAL_STORAGE`), trigger `MediaScannerConnection.scanFile`, and return a `FileProvider` share URI. Any error deletes the destination.

`shareClips()` builds `ACTION_SEND` (single) or `ACTION_SEND_MULTIPLE` (multiple) with `FLAG_GRANT_READ_URI_PERMISSION` and `ClipData` URI grants, sorted by part index for ordered Status posting.

---

## 3. Step-by-Step Working Mechanism

### 1. Pick a video, read-only

The user launches the appropriate picker. The app takes a persistable read URI permission where supported, and `MediaProbe` reads duration, dimensions, rotation, size and track MIME types. The source is never written to.

### 2. Plan the ranges

`MainActivity.buildPlan()` calls `SplitPlanner` with the chosen method:

```text
Pick → MediaProbe → SplitPlanner → PlannedPart list (ranges + names)
                                          │
                     ExportMode.FAST → FastBoundaryAnalyzer (warning?)
                                          │
                     StoragePreflight → permissions → ExportForegroundService
                                          │
              SplitEngine: temp → engine → closed-file validator → publisher
                                          │
                              ExportSession → Progress / Results → Share / Retry
```

A duration split also sets `maxDurationMs` from the selected preset or custom value; equal-part and trim plans use the part's own range duration as the bound.

### 3. Check Fast boundaries and warn

In Fast mode, `FastBoundaryAnalyzer` runs on `Dispatchers.IO` and displays warnings when a start must back up to the previous keyframe or an end must be capped to honor the hard maximum. The user sees this **before** exporting and can switch to Exact.

### 4. Preflight and start background work

`StoragePreflight` checks free space. On Android 8/9 the app asks for `WRITE_EXTERNAL_STORAGE`; on Android 13+ it asks for `POST_NOTIFICATIONS` (continuing with a warning if denied). `ExportForegroundService` is started and calls `SplitEngine.export()` with the serialized part list.

### 5. Execute one part through the chosen engine

Fast copies supported samples with normalized timestamps and keyframe-safe boundaries; Exact clips and re-encodes through Media3 Transformer with trim optimisation disabled. Both report fractional progress and honor `ExportCancellationToken`.

### 6. Validate the closed file

Only after the muxer/Transformer closes does `OutputBoundsValidator` inspect container duration and every track's real end. This is the enforcement point for the "maximum means maximum" invariant.

### 7. Publish or delete

Passing files are streamed into a pending MediaStore row (or legacy folder) under `Movies/VideoSplitter/` and the private temp is deleted. Failing, cancelled or over-limit candidates are deleted and reported as failed parts; previously valid parts are kept.

### 8. Review, retry and share in order

`ExportSession` moves the UI to Results. The user can preview a clip, retry only a failed part (merging the retry result back by part index), share one, "Share next" in part order for WhatsApp Status, or share all validated clips.

---

## 4. Key Technologies & Innovations

| Technique | Where | Why it matters |
|---|---|---|
| Pure-Kotlin deterministic planner | `core/SplitPlanning.kt` | Overflow-safe equal-part arithmetic, unit-testable on a JVM without a phone, sanitized deterministic names |
| Honest dual-path export | `ExportMode`, `FastStreamCopyExporter`, `ExactTransformerExporter` | Quality-preserving copy vs. accurate re-encode are explicit user choices; no silent quality-changing fallback |
| Pre-export keyframe assessment | `FastBoundaryAnalyzer` | Shows approximate boundaries and hard-limit caps before work starts, rather than surprising the user afterwards |
| Closed-file, per-track bound validation | `OutputBoundsValidator` | Enforces the hard maximum on container **and** longest track, catching B-frame and audio-tail overruns before publication |
| Pending MediaStore publication | `MediaStorePublisher` | A partially copied or rejected file is never visible in the gallery on Android 10+ |
| Cooperative cancellation + staged cleanup | `ExportCancellationToken`, `SplitEngine`, service | Cancellation stops sample loops / Transformer and deletes the active temp file; stale temps are cleaned on service start/finish |
| Foreground service with typed foreground service | `ExportForegroundService` | Long media work stays visible with progress and Cancel; API 35 `mediaProcessing` with `dataSync` fallback |
| No-network architecture | Manifest, `preview/`, dependencies | No `INTERNET` permission, no analytics, no uploads, no paid SDK; free Apache-2.0 / open-source stack |
| 16 KiB page alignment | `app/build.gradle.kts` | Keeps native libraries uncompressed and page-aligned for modern Android packaging rules |

**Plan vs. implementation detail worth knowing:** `research/ARCHITECTURE.md` describes keyframe discovery via Media3 `MediaExtractorCompat` and trim optimisation "when validated", whereas the written code uses platform `MediaExtractor`/`MediaMuxer` for Fast and explicitly calls `.experimentalSetTrimOptimizationEnabled(false)` for Exact. The research docs are the design intent; the Kotlin files are the current implementation. The A96 engine trial (M1) is where the engine choice gets measured.

---

## 5. Strengths, Limitations & Real-World Use Cases

### Strengths

- **Privacy by construction:** no `INTERNET` permission means the app physically cannot upload media; the source URI is read-only.
- **Integrity-first pipeline:** private temp → validation → pending publication → delete temp, with cleanup on every failure path.
- **Clear mental model:** Fast and Exact have distinct, documented trade-offs and visible warnings; a failure is shown rather than silently "repaired".
- **Testable core:** split arithmetic, naming and duration parsing are isolated from Android.
- **Practical target fit:** Android 8+ coverage, Photo Picker on modern versions, and an ordered "Share next" flow for WhatsApp Status.

### Limitations and bottlenecks

- **Not compiled or device-validated yet.** This is the biggest limitation: no local Java/Android SDK, no CI run (workflow is `workflow_dispatch`-only pending a free-billing check), no APK, no Oppo A96 evidence. Codec behavior, output correctness, background survival under ColorOS and 4K support are all unproven.
- **Fast cannot cut anywhere.** It depends on keyframe placement and `MediaMuxer`-compatible codecs; sparse keyframes can produce shorter parts or an extra small part.
- **Exact is expensive.** Re-encoding is slower, lossy, heavier on a Snapdragon 680, and may change codec/HDR/size.
- **Bound enforcement depends on real-device validation.** B-frames, AAC tails, VFR and encoder delay are flagged in the test plan, but the actual track-duration behavior on the A96 has not been measured.
- **Process-local state bridge.** `ExportSession` is an in-memory `StateFlow`; a force-close during export cannot resume an in-flight job (stale temps are cleaned when the service next starts).
- **Conservative space estimate** (`max(128 MiB, sourceSize) + 32 MiB`) can refuse work that would technically fit.
- **V1 scope is narrow:** no split-by-file-size, no browser-side splitting, no full editor, and release identity/signing are still unconfirmed.

### Where it fits—and alternatives

| Need | Likely fit | Main trade-off |
|---|---|---|
| Split a long phone video into ≤90 s ordered WhatsApp Status parts without uploading | **Video Splitter (Fast mode)** | Keyframe-limited boundaries; needs real A96 validation first. |
| Cut at an exact second, or handle a codec Fast cannot copy | **Video Splitter (Exact mode)** | Slower, re-encodes, may change quality/codec/size. |
| Trim one range and share offline | **Video Splitter (Trim)** | Single-range output; still subject to closed-file validation. |
| Edit with filters, text, transitions or merge clips | **A full editor** (e.g. an open-source editor supporting those features) | Outside this app's offline V1 scope. |
| Process video in the browser or on a server | **Not this app** | `preview/` is a static UI reference; processing is native and offline only. |

### Bottom line

Video Splitter is best understood as an **offline, integrity-gated segment export pipeline**: a pure-Kotlin planner decides *what* to cut, an explicit Fast-or-Exact engine decides *how* to cut, a post-close validator decides *whether the result is safe*, and a pending-publication boundary decides *when the user can see it*. Its strengths are privacy, honest mode separation and careful failure handling. Its main constraint right now is evidence: the code is written, but compilation, APK creation and the mandatory Oppo A96 gates are still open.

---

*Prepared from the source in `core/`, `app/`, `preview/`, `research/ARCHITECTURE.md`, `research/PROJECT_STATUS.md` and `research/ROADMAP_AND_TEST_PLAN.md`. No runtime test is claimed by this document.*
