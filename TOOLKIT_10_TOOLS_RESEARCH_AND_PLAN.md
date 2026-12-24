# Offline Android 13 media toolkit — 10-tool research and implementation plan

**Date:** 2026-12-22
**Repository:** `saturogojo777/VIDEO-SPLITER-APP`
**Working branch:** `arena/bd0908f0-video-spliter-app`
**Scope of this document:** research, architecture and phased planning only.
**Implementation state:** this document is the approved roadmap for expanding the CI-verified V1 (Splitter & Trimmer) to all ten tools. PR #11 is merged into `main` at `1b9ba54cf4fe325d71199d9098566fcf099833ca`; Actions Run `51276503803` passed the recorded checks. The verified Debug APK is `video-splitter-debug-41d0d6b62205dbd0c2b5a225acff325bbe7ab6d2` (15,941,719 bytes / ~15.2 MB). Physical Oppo A96 installation and runtime testing remain unverified.

## 1. Executive decision

Build the toolkit as a local-only Android application around **Android platform media APIs plus Jetpack Media3 Transformer**, not around FFmpeg by default.

The recommended engine boundary is:

```text
system Photo Picker / SAF
        -> shared probe and preview
        -> tool-specific non-destructive timeline operation
        -> one export contract
        -> app-private temporary output
        -> closed-file validation
        -> pending MediaStore publication
        -> history and share handoff
```

Media3 is the best first engine because the current app already pins `androidx.media3:*` at `1.11.2`, Transformer provides clipping, compositions, effects, progress and cancellation, and the normal path avoids shipping a large native FFmpeg distribution. Android's `MediaExtractor` and `MediaMuxer` remain useful for deliberately narrow, fast stream-copy operations. They must not be presented as arbitrary-frame editors.

The ten tools are:

1. **Splitter** — split by duration, equal parts and later platform/share presets.
2. **Trimmer** — keep an arbitrary in/out range.
3. **Merger** — join compatible clips in timeline order.
4. **Compressor** — reduce resolution, frame rate and/or bitrate with honest estimates.
5. **Crop / Resize** — crop-to-fill, fit, stretch and target-size output.
6. **Rotate / Flip** — clockwise rotation and horizontal/vertical mirroring.
7. **Audio Extractor** — AAC/M4A fast path, WAV decode path and a separately gated MP3 path.
8. **Speed Changer** — constant speed first, then speed ramps with pitch-preserving audio.
9. **GIF Maker** — bounded, downsampled, streaming GIF89a export.
10. **Frame Extractor** — still frames at a timestamp, interval or frame-index policy.

The tools share one picker, probe, preview, timeline, export service, storage publication, history and validation contract. The toolkit must never silently switch from a user-selected fast/lossless-looking path to a quality-changing re-encode.

### What is decided now

- Offline means no app `INTERNET` permission, no upload, no account, no ads, no paid media API and no cloud processing.
- The original URI is read-only. Every edit is a new output.
- Every export is staged privately, closed, inspected and validated before gallery publication.
- A failed, cancelled or over-limit output is deleted. Valid earlier batch outputs remain available.
- Fast and Exact are explicit user choices. Fast may be unavailable or approximate; it never silently becomes Exact.
- The primary real-device acceptance target is Android 13 on the user's Oppo A96 / Snapdragon 680. The exact ColorOS build, codec inventory and free storage still need to be recorded on the device.
- Implementation order is foundation -> Split/Trim -> Merge/Compress -> Crop/Resize/Rotate/Flip -> Audio -> Speed -> Frames -> GIF -> hub polish and release hardening.

### What is not decided or not yet proven

- No codec claim is accepted until it passes on the Oppo A96 and the CI/device matrix.
- Exact duration is not inferred from a clipping request. The closed output must be checked track by track.
- Exact target file size is not promised for compression. A bounded estimator/iteration reports the result and may stop with an explanation.
- MP3 output is not a platform guarantee. It requires a separately reviewed encoder, license plan, native build and 16 KB page-size evidence.
- GIF is deliberately late because palette, memory, CPU, thermal and output-size behavior need a separate acceptance gate.

## 2. Evidence method and confidence labels

The audit combined official Android documentation, the current repository, pinned GitHub source snapshots and license metadata. Repository snapshots were downloaded at exact commits and read locally. They were **not built or executed**. The temporary snapshot directory was `/tmp/oss-study/`; it is not a project deliverable.

Use these labels throughout the plan:

- **Source-inspected:** implementation files at a pinned commit were read; behavior is still not a runtime result.
- **Docs-inspected:** official documentation or a project README was read.
- **Metadata-only / file-listed:** repository metadata or file names were checked but the relevant implementation was not fully read.
- **Planned test:** a required future test, not evidence of a pass.
- **Unobserved:** no direct runtime observation exists.

No source code from the inspected repositories was copied into this project.

## 3. Platform and project baseline

### Current repository baseline

- Android namespace/application ID currently resolve to `com.saturogojo.videosplitter`.
- The app currently has `minSdk = 26`, `targetSdk = 36`, Java/Kotlin toolchain 17 and Media3 `1.11.2`.
- The existing app is a single split-flow proof of concept. It is **not** the ten-tool hub.
- Existing split-specific pieces include `MediaMetadata`, ExoPlayer preview, a foreground export service, fast `MediaExtractor`/`MediaMuxer` copy, Transformer Exact export, storage preflight, MediaStore publication and closed-output validation.
- The current source has not been compiled or installed in this research pass. Existing source should be treated as an implementation starting point, not as validation evidence.
- There is no application-level `INTERNET` permission. Transitive library behavior and the final merged manifest still need a build-time audit.

### Official Android/Media3 facts used by this plan

- [Media3 Transformer](https://developer.android.com/media/media3/transformer) edits, transcodes, clips and applies effects using MediaCodec and OpenGL. It supports Android API 23+ at the library level, but this app's API-26 assumption still needs a resolved-manifest/build check.
- [Transformer getting started](https://developer.android.com/media/media3/transformer/getting-started) documents asynchronous `start`, progress polling through `ProgressHolder`, and `cancel`. Transformer instances must be accessed from one application thread/Looper; the worker service therefore needs a main/Looper-owned Transformer bridge rather than constructing and polling it from arbitrary IO threads.
- [Transformer transformations](https://developer.android.com/media/media3/transformer/transformations) documents clipping, trim optimization, `Presentation`, `ScaleAndRotateTransformation`, audio processors and the distinction between transmuxing/copying and re-encoding.
- [Composition](https://developer.android.com/media/media3/transformer/composition) provides ordered `EditedMediaItemSequence` inputs for merge/join and layered audio/video use cases.
- [Transformer customization](https://developer.android.com/media/media3/transformer/customization) exposes encoder settings and custom muxer/encoder factories, but each customization increases device and upgrade risk.
- [MediaExtractor](https://developer.android.com/reference/android/media/MediaExtractor) provides track formats, sample timestamps, sync seeking and encoded sample reads. `SEEK_TO_PREVIOUS_SYNC` is a safe source-boundary primitive, not arbitrary-frame seeking.
- [MediaMuxer](https://developer.android.com/reference/android/media/MediaMuxer) supports MP4, WebM and 3GP outputs with API/container restrictions. Its write contract requires correct track formats, timestamps and flags; it does not enforce this project's duration limit.
- [MediaMetadataRetriever](https://developer.android.com/reference/android/media/MediaMetadataRetriever) is suitable for metadata, thumbnails and practical still-frame extraction. `OPTION_CLOSEST` and `OPTION_CLOSEST_SYNC` have different accuracy semantics; the UI must state which policy is used.
- [MediaCodec](https://developer.android.com/reference/android/media/MediaCodec) supplies the platform decoder/encoder path. Encoder support is device-specific and must be probed or handled as a clear failure.
- [SonicAudioProcessor](https://developer.android.com/reference/androidx/media3/common/audio/SonicAudioProcessor) supports speed, pitch and sample-rate processing. It is the preferred pitch-preserving audio building block for the Speed tool.
- [Android supported formats](https://developer.android.com/media/platform/supported-formats) lists MP3 as a platform decoder format, not a universal platform MP3 encoder guarantee. MP3 output therefore cannot be promised from Media3 alone.
- [Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker) grants access to selected media only and falls back to `ACTION_OPEN_DOCUMENT` where needed. The app should persist the returned URI read grant for queued/background work.

## 4. Shared architecture contract

### 4.1 Modules and responsibilities

| Module | Responsibility | Must not do |
|---|---|---|
| `SharedPicker` | Photo Picker, SAF fallback, URI grant persistence, display name and MIME lookup | Request broad library access merely to pick one item |
| `MediaProbe` | Duration, dimensions, rotation, tracks, MIME, bitrate/fps where available, HDR/color hints, size and timing metadata | Treat missing metadata as a precise fact |
| `SharedPreview` | ExoPlayer/Media3 preview for source and edit configuration; poster/filmstrip loading | Decode full-resolution filmstrips on the main thread |
| `TimelineEngine` | Non-destructive clip/range/effect/speed models, overlap/gap policy, output naming | Modify the source file |
| `ToolRegistry` | Ten tool definitions, capabilities, input/output contracts and feature flags | Hide an unsupported path behind a generic button |
| `ExportForegroundService` | One durable queue, notification, wake/background policy, cancel and resume state | Publish incomplete files or depend on a screen staying open |
| `ExportEngine` | Media3/Android implementation of one tool operation; reports actual conversion path | Decide UI policy or silently change modes |
| `OutputBoundsValidator` | Closed-file container/track/sample checks before publication | Trust the requested clip end alone |
| `StoragePreflight` | Cache/public-storage space estimate with margin | Guarantee that a stale free-space check cannot fail later |
| `MediaStorePublisher` | `IS_PENDING` on modern Android; legacy safe temporary naming/scanning on API 26–28 | Expose `.part` or corrupt outputs to Gallery |
| `ExportHistory` | Durable result, tool, source fingerprint, output URI, codec, warnings and failures | Store source bytes or upload job data |
| `LicenseNotices` | Keep Apache/MIT/BSD/native codec notices and source offers accurate | Claim all native components are Apache or platform code |

### 4.2 Common job and result model

Each job should persist enough state to resume or explain termination:

```text
jobId
sourceUri + persisted-read-grant state
source display name and probe fingerprint
ToolId + operation parameters
requested ranges / maximum duration / output format
selected engine mode (FAST, EXACT, PLATFORM, NATIVE_GATED)
status: QUEUED | RUNNING | CANCEL_REQUESTED | COMPLETED | FAILED | CANCELLED | INCOMPLETE
current item and progress
private temp path
validated result metadata and published content URI
warnings, actual codecs, optimization result and error code
```

The source fingerprint is metadata plus size and, where practical, a bounded read-only fingerprint. It is used to detect a changed/revoked input, not to copy the source into the project.

### 4.3 Output lifecycle invariant

```text
probe -> preflight -> create private temp -> export -> close/release -> validate all tracks
     -> publish pending MediaStore row -> copy/stream -> verify -> clear pending -> history
```

On every exception, cancellation, process termination handler or validation failure:

1. cancel/release the codec/Transformer;
2. delete the private temp file;
3. delete any pending MediaStore row;
4. leave already validated batch outputs untouched;
5. persist a user-readable reason and a retryable item where possible.

## 5. Final ten-tool decision matrix

The table describes the recommended first implementation, not completed functionality.

| # | Tool | User promise | Fast / copy path | Exact / render path | Output and disclosure | Priority |
|---:|---|---|---|---|---|---|
| 1 | **Splitter** | Split one source into numbered, non-overlapping parts | `MediaExtractor` + `MediaMuxer` only when each cut is safe and the selected tracks/container are compatible; previous-sync boundaries can make a part start early | Transformer clipping and re-encode for requested boundaries | Hard maximum applies to every video and audio track; show requested vs actual boundary | P1 |
| 2 | **Trimmer** | Keep an arbitrary in/out range from one source | Optional explicit Fast approximation for a keyframe-aligned range | Transformer clipping/re-encode; trim optimization is an optimization, not a bound proof | Default UI should make Exact the clear arbitrary-range choice; never hide an early/late keyframe | P1 |
| 3 | **Merger** | Join clips in the selected order | Composition/transmux only after codec, resolution, rotation, timing, audio layout, HDR and container compatibility probe | Normalize/re-encode incompatible items through one Composition | Report whether tracks were copied or normalized; preserve source clips | P2 |
| 4 | **Compressor** | Make a smaller, usable video with a quality preset | No-op/copy only when the requested output is not actually a compression operation | Transformer `VideoEncoderSettings`, resolution/fps caps and bounded target-size iterations | Exact MB is not guaranteed. Show source size, final size, bitrate, resolution and any quality trade-off | P2 |
| 5 | **Crop / Resize** | Produce a chosen aspect ratio or pixel size | Not generally safe as compressed-sample copy | Transformer `Crop` and `Presentation` effects; fit, crop-to-fill and stretch must be separate semantics | Rotation metadata and display dimensions must be handled before geometry; re-encode warning | P3 |
| 6 | **Rotate / Flip** | Turn or mirror the output without changing the source | Metadata-only rotation is possible only if the desired behavior is explicitly metadata-compatible and tested; do not promise it as universal | `ScaleAndRotateTransformation` with rotation and negative scale for flips | Re-encode by default; verify upright display and output dimensions on A96 | P3 |
| 7 | **Audio Extractor** | Save the audio track as a shareable audio file | AAC in M4A/MP4 can be copied when the source track and muxer allow it | WAV requires MediaCodec decode to PCM and a WAV writer; MP3 requires a separately cleared native/clean-room encoder | UI must distinguish copy, PCM decode and MP3 re-encode; no universal Android MP3 encoder claim | P4 |
| 8 | **Speed Changer** | Change constant speed first; add ramps later | No safe copy path for changed timing | `SpeedParameters`/`SpeedProvider`, `SonicAudioProcessor` for pitch policy and re-encode | Report output duration and whether pitch was preserved; speed changes are render operations | P5 |
| 9 | **GIF Maker** | Convert a short clip to a bounded animated GIF | None | Decode/downsample frames, quantize to <=256 colors and stream GIF89a output; validate header, blocks and Android decode | Limit duration/fps/size before starting; show color-loss, memory and size warnings | P7 |
| 10 | **Frame Extractor** | Export stills at a timestamp, interval or frame index | `MediaMetadataRetriever` for practical thumbnails/stills | Sequential `MediaCodec` decode for controlled batches and VFR/frame-index policy | Label timestamp-vs-frame semantics and actual selected PTS; PNG/JPEG output | P6 |

### Tool-specific research conclusions

#### Splitter and Trimmer

The project should maintain two visible policies:

- **Fast:** preserves compressed samples, generally starts on a previous sync sample and may include early footage. It is only valid if the end policy and all selected tracks stay within the hard maximum. If no positive safe part exists, Fast is unavailable.
- **Exact:** uses Media3 clipping and re-encoding for closer requested boundaries. The closed-file validator measures the final output, including audio tails and B-frame effects.

A preview boundary is a plan. It becomes a result only after the output is closed and inspected.

#### Merger

Media3 `Composition` is the clean model: one `EditedMediaItem` per clip, one ordered video/audio sequence, and optional normalization settings. Passthrough/transmux is not a generic merge optimization. Incompatible time bases, rotation, codec, sample rate, channel layout, HDR mode or container requirements force normalization.

The merger should show a preflight card such as `Copy-compatible` or `Normalize required` before export. It should not claim lossless output when any item is re-encoded.

#### Compressor

The JoshAtticus Compressor source is useful for three ideas: probe encoder availability, use `Presentation` and `VideoEncoderSettings`, and iterate a target-size estimate. A practical implementation should use a bounded number of attempts (for example, three to five), remember each attempt, and report the final measured size. A target such as “under 25 MB” is a best-effort constraint, not a mathematical guarantee across VBR/device encoders.

Avoid a default H.265 promise. The A96's actual encoder support and playback/share compatibility must decide whether H.264 remains the safe default.

#### Crop, Resize, Rotate and Flip

`Presentation` can fit, crop-to-fill or stretch into a target geometry. `Crop` is useful for a user-selected normalized crop. `ScaleAndRotateTransformation` handles rotation and axis mirroring. These operations change pixels and therefore normally require render/re-encode. Preview and export must share the same transform order:

```text
source rotation normalization -> user crop/zoom/pan -> aspect fit/fill/stretch
-> rotate/flip policy -> overlays/effects -> frame-rate/audio policy -> encode
```

The first release should avoid arbitrary multi-layer overlays until the shared geometry contract is stable.

#### Audio extraction

The safest first audio outputs are:

1. AAC/M4A track copy when the source audio and output container are compatible;
2. WAV/PCM decode for maximum interoperability, with a larger file warning;
3. MP3 behind a legal/codec gate.

The `audio2mp3-core` repository is the most promising candidate found for an Apache-2.0 OR MIT clean-room-style path. Its source claims a Rust encoder, C API, JNI direct buffers, independent decoder round-trip tests and an Android build script that checks 16 KB segment alignment. It was not built in this sandbox; its quality, native integration, Android ABI set, performance and redistribution notice still require a dedicated spike. LAME wrappers were technically useful but carry GPL/LGPL obligations or unresolved metadata and are not selected for the default app.

#### Speed

Use constant speed first because it has a smaller UI and test surface. A speed curve can be sampled into a `SpeedProvider`, but the product must define whether the curve is based on source time or output time. Pitch preservation uses Sonic and costs more than simple timestamp scaling. Speed output always requires a render path and a real device test for audio sync.

#### GIF

GIF is not “video in another container.” It requires a frame policy, downsampling, palette quantization, LZW writing, delay rounding, loop policy, cancellation and strict memory limits. The Apache Square `gifencoder` source demonstrates median-cut/Floyd–Steinberg/LZW building blocks but collects images and lacks transparency. The unlicensed `gif-maker` and `vidsize` sources demonstrate more complete Android streaming/delta-frame approaches but cannot be copied until their licensing is clarified. The recommendation is a small clean-room streaming writer, with Square's Apache implementation considered only if its notice and API trade-offs are accepted.

#### Frame extraction

`MediaMetadataRetriever` is the practical first path for single stills and thumbnails. For a large interval export, repeated random retrieval can repeat keyframe decode work. A sequential MediaCodec decoder with bounded ARGB buffers is the scalable path, but YUV plane strides, color range, rotation, HDR and VFR semantics require device tests. The MIT Sela project is a useful architecture reference for separate preview/thumbnail executors, bounded caches, sequence tokens and resume state. It is not a drop-in engine for this Kotlin/Compose project.

## 6. Open-source and license audit

This is a planning/engineering screen, not legal advice. A release still needs a final notice and dependency review.

| Repository / pin | License evidence | What was learned | Disposition |
|---|---|---|---|
| `androidx/media@c2ad13e8f34b72c4b4bf63bfa0af811e0f129e14` | Apache-2.0 | Transformer, Composition, effects, progress/cancel, muxer/encoder factories, Sonic integration | Use as dependency; pin and retest on upgrades |
| `JoshAtticus/Compressor@a2ac1b8d044bdd799dc37ad05cce6094ba449df7` | MIT | Probe-driven presets, `Presentation`, `VideoEncoderSettings`, target-size iteration and MediaStore workflow | Read-only reference; adapt ideas with notice if code is ever reused |
| `deepmedia/Transcoder@a28e1eaf575181f2911f857d978e539b41625de0` | Apache-2.0 | Codec wrappers, trim data source, resizers, audio remix/resampling, speed interpolation | Reference only; avoid adding a second engine without a measured need |
| `Guiwan12/My_Editor@a07e52f0f59f4260ef3c04306db6076ad0db88bf` | No license metadata reported | Clip/timeline model, speed curve UI, Composition export shape | Ideas only; no code copying |
| `square/gifencoder@4accfa10f209bd4bdedf1b52725673f335f1ac1f` | Apache-2.0 | Pure-Java GIF89a, median-cut, dithering and LZW; non-Android and non-transparent | Possible attributed reference; streaming/memory gaps remain |
| `vanukrishnans-source/gif-maker@42b1aa9f9b55a666cd0aa95b1eb12c53637e54fd` | No license metadata found | Kotlin streaming GIF writer, delta rectangles, independent validator and MediaCodec/retriever fallback | Do not copy until license clarified; architecture reference only |
| `FDzaki-dev/vidsize@8380e2ec7cbe5ec7e17f86e3280ee97e2811e6e7` | No license metadata found | Sequential YUV decoder, filmstrip, Media3 resize effects, GIF pipeline and MediaStore history | Do not copy; useful risk/architecture reference |
| `reynierlabaut/audio2mp3-core@31e56e982556e080f5db354ae1335911af00f21e` | MIT OR Apache-2.0 in repository | Clean-room-style Rust MP3 encoder, direct-buffer JNI, explicit flush/info frame and 16 KB checks | Best MP3 spike candidate; build and legal/quality gate required |
| `nedhuohuo/android-lame-mp3@5b42f14031f514d017046c80ad0b6d31b33f2d20` | API metadata `NOASSERTION`; README/source claims LGPL LAME path | Per-instance LAME context, CBR streaming, flush and native tests | Do not select until exact component licensing and redistribution are cleared |
| `HE-SOFT/lame-for-android@db9cd61ca487224426a2a43e4f282d76ace57cb4` | API reports LGPL-3.0; repository license follows original LAME project | JNI/service wrapper and flush API | Reference only; copyleft/native obligations unresolved for this product |
| `naman14/TAndroidLame@59616bf8f046623df23f58ecba4301e30a4baa4c` | GPL-3.0 in source/README | Mature LAME wrapper and streaming API | Reference only; no code or binary |
| `jcodec/jcodec@4ba922aca445c4df59f99e183c79d0538e5cb53f` | BSD-2-Clause | Android frame grab and sequence encoder APIs; pure Java codec library | Possible frame reference, but size/format/device cost needs spike |
| `aozora-b/Sela@8fdb62c0da640403e73fe90774cc1ff339e69937` | MIT | Frame stepping, bounded caches, executor separation, URI picker and resume UI | Architecture reference with attribution if code is reused |
| `bilibili/BurstLinker@b527b5c1a3cfdd82f0396332724d36363c4649d5` | Apache-2.0 | Native streaming GIF encoder, quantizers/ditherers and JNI shape | Not selected; native/16 KB and memory cost require extra work |
| `wseemann/FFmpegMediaMetadataRetriever@b22f62c82f0639506555bfba7eff51c04cb0f0b6` | Apache wrapper plus bundled FFmpeg stated as LGPL-2.1; API metadata absent | Broad frame/metadata format coverage and ABI packaging | Not default; native size/license/source obligations are too large for the first plan |
| `JMR-dev/LibreMediaConverter@64d5cbf738956c8750cb3be133bfb810241d6c47` | MIT app; distributed APK described as GPL-3.0 because of FFmpeg/x264/x265 | Explicit Media3/FFmpeg router and format matrix | Reference only; not a dependency for this no-copyleft default |
| `tharunbirla/LibreCuts@a510390371fae96f0b44b833c941213bba8f3570` | MIT app; bundled FFmpeg path requires separate review | Rich editor features and FFmpeg render routing | Reference only; do not copy its FFmpeg binary |
| `devhyper/open-video-editor@8433439dc2cfbb8946155c86a808a0587a6c2d6f` | GPL-3.0 | Media3 UI/effects plus FFmpeg lossless-cut trade-offs | Ideas only |
| `EmmaCoded/Compresor-Android@2b006f472e702d38cfb5e30d2c27b69fa9e52360` | GPL-3.0 | Compression UI/preset patterns | Ideas only |

### Licensing rule for implementation

- Apache-2.0, MIT and BSD code can be considered only with required notices and after checking transitive components.
- GPL, AGPL, unlicensed and `NOASSERTION` repositories are idea/reference-only until a deliberate product/license decision clears them.
- A repository's app license does not automatically cover bundled FFmpeg, x264, x265, LAME, prebuilt AARs or generated native libraries.
- Native dependencies must provide source/notice/provenance, ABI coverage and 16 KB page-size evidence before they enter a release build.

## 7. Validation and acceptance plan

### 7.1 Automated contracts

- Pure planner tests: duration presets, equal parts, trim bounds, no overlap, no accidental gap, deterministic names and maximum-duration arithmetic.
- Probe tests: missing metadata, no audio, rotated portrait, variable frame rate, fragmented/container oddities and revoked URI.
- Engine tests: one tool operation at a time, progress, cancellation, closed-file inspection and temp cleanup.
- Output validator tests: container duration, every supported track's final timestamp, empty/truncated file, missing video, unsupported track and audio tail.
- Storage/publication tests: pending row deletion on failure, no visible `.part` file, legacy API-26 publication and URI shareability.
- Static checks: no `INTERNET`, dependency notices, min/target SDK, merged manifest, native ABI/page alignment, no secrets and no paid SDK.

### 7.2 Hard-bound media matrix

Every split/trim/export candidate must include:

- H.264 with B-frames, cut just before/exactly at/just after a keyframe;
- sparse keyframes longer than the selected part limit;
- AAC frame tails that cross the requested end;
- VFR recording and a non-zero source start time;
- no audio and unusual audio codec;
- portrait rotation metadata;
- low-bitrate input to detect Exact output growth;
- damaged/truncated input and a revoked/cloud-only URI;
- cancellation during encode, validation and publication.

A part that exceeds the hard maximum is a failed export even if a player displays a shorter rounded duration.

### 7.3 Ten-tool acceptance examples

| Tool | Minimum acceptance evidence |
|---|---|
| Splitter | Planned boundaries, actual video/audio ends, Fast warning or Exact report, numbered outputs, no source mutation |
| Trimmer | In/out comparison to actual first/last usable frames, no hidden early/late footage claim, output below limit |
| Merger | Ordered clips, compatible/incompatible route, audio sync, output playable after app restart |
| Compressor | Source/final size, codec/resolution/fps/bitrate, quality warning, bounded iteration log |
| Crop/Resize | Fit/fill/stretch semantics, even encoder dimensions, upright portrait and no unintended crop |
| Rotate/Flip | Four rotations and both mirror axes, metadata/display orientation, re-encode disclosure |
| Audio | AAC copy, WAV decode, MP3 gate result, sample rate/channels/duration and share intent |
| Speed | 0.5x/1x/2x constant speed, pitch policy, output duration, audio/video sync and cancellation |
| GIF | Header/structural validator, Android decode, frame count/delay, memory/size guard, cancellation cleanup |
| Frames | Timestamp vs frame-index policy, VFR behavior, output dimensions/orientation, bounded cache and batch progress |

### 7.4 Oppo A96 gate

Before calling any milestone complete, record:

- model `CPH2333`, Android version, exact ColorOS/build, available storage and battery state;
- app version/build identifier and dependency versions;
- input identity and source metadata, not the private media bytes;
- tool, parameters, engine path, measured result, warnings and failure code;
- screen-off/app-switch/battery-saver behavior for long jobs;
- gallery publication and share handoff behavior;
- temperature/thermal observations for GIF, Exact and long compression jobs.

An emulator, source inspection or CI build cannot substitute for this physical gate.

## 8. Risk register

| Risk | Consequence | Mitigation / gate |
|---|---|---|
| B-frame or audio-tail overrun | A part exceeds a promised maximum | Track-level closed-file validator; reject before publication; boundary test matrix |
| Keyframe approximation | Extra or missing footage | Separate Fast/Exact labels, actual boundary warning and no silent fallback |
| Media3 Transformer is Looper/thread-affine | Deadlock, crash or missing progress | One main/Looper-owned adapter; service communicates through a job state bridge |
| Device codec gaps/quirks | Exact, HEVC, HDR or VFR export fails | Probe, clear error, H.264 safe default, A96 matrix, no universal codec promise |
| Merge incompatibility | Audio drift, bad rotation or broken output | Compatibility probe, normalize through Composition, inspect final tracks |
| Compression estimate misses target | User expects exact MB | Bounded attempts, measured result, “best effort” copy and no false guarantee |
| MP3 license/native burden | Release cannot lawfully ship or meet 16 KB rules | AAC/WAV first; audio2mp3 spike only after source/build/legal/ABI gate |
| GIF memory/thermal/size | OOM, slow job, battery drain or unusable file | Short-duration/fps/size limits, streaming frames, bounded buffers, A96 thermal test |
| Frame timestamp ambiguity | User receives a nearby rather than exact frame | Timestamp/frame-index policy in UI and result; VFR tests; sequential decoder only where needed |
| OEM background killing | Long jobs stop or lose state | Foreground service, persistent job state, wake lock only while needed, A96 screen-off test |
| Android storage/picker revocation | Queue cannot reopen source | Persist URI grants; actionable “re-pick source” state; never copy source silently |
| Native 16 KB alignment | Android 15+/Play install/update failure | Avoid native by default; run `check_16kb_apk.py` and inspect every `.so` if native enters |
| Stale or conflicting project status | Ten-tool expansion may be confused with the CI-verified V1 | This report, tracker and index distinguish the built Splitter/Trimmer V1 from the unimplemented expansion and pending A96 runtime gate |
| License transitive drift | Notice or copyleft obligations missed | Lock dependency versions, generate release notice inventory and inspect AAR/native contents |

## 9. Phased implementation order

Each phase stops at its gate. A phase is not “done” because its source compiles; it needs the evidence named below.

### Phase 0 — freeze contracts and legal/build baseline

- Add/confirm `ToolId`, shared job/result models, capability matrix and output lifecycle.
- Record Media3 1.11.2, min/target SDK, merged manifest and dependency notices.
- Verify API-26 assumption, Android 13 baseline and 16 KB checker in a free CI run.
- Record Oppo A96/ColorOS details before media claims.

**Gate:** source/build evidence exists; no native or paid dependency is introduced accidentally.

### Phase 1 — Shared foundation plus Splitter and Trimmer

- Generalize the existing picker/probe/preview/service/publisher/validator rather than building a second flow.
- Keep Fast stream-copy and Exact Transformer paths behind a common `ExportEngine` interface.
- Add generated B-frame/AAC-tail/sparse-keyframe fixtures and result reports.
- Make the hard-bound validator reject before MediaStore publication.

**Gate:** one source can be split and trimmed on the A96 with valid earlier batch parts retained after a forced failure; no over-limit output is visible.

### Phase 2 — Merger and Compressor

- Build a compatibility probe and Composition-based ordered timeline.
- Add H.264-first compression presets and bounded target-size iterations.
- Persist actual encoder, bitrate, size and normalization decisions.

**Gate:** mixed compatible/incompatible clips merge without silent mode changes; compressor results show measured size and remain playable on A96.

### Phase 3 — Crop/Resize and Rotate/Flip

- Implement shared display-orientation normalization and geometry semantics.
- Add `Crop`, `Presentation` and `ScaleAndRotateTransformation` with preview parity.
- Test portrait rotation, odd dimensions, fit/fill/stretch and both flips.

**Gate:** screenshots/posters and closed output agree on A96; no source mutation and no unexplained aspect change.

### Phase 4 — Audio Extractor

- Ship AAC/M4A copy and WAV decode first.
- Define audio metadata, channel/sample-rate policy and MediaStore collection.
- Run an isolated MP3 spike with `audio2mp3-core`; do not merge it until Rust/NDK, ABI, size, 16 KB, quality, duration and licensing evidence are complete.

**Gate:** AAC/WAV are stable; MP3 is either explicitly supported with notices and tests or remains visibly unavailable.

### Phase 5 — Speed Changer

- Start with constant 0.5x/1x/2x speed.
- Add pitch-preserving option with Sonic; only then consider sampled speed curves.
- Define source-time/output-time curve semantics, progress and output duration.

**Gate:** audio/video sync, pitch policy and cancellation pass on A96 with screen off.

### Phase 6 — Frame Extractor

- Implement retriever-based stills and filmstrip first.
- Add sequential MediaCodec batching only if measured performance or frame-index accuracy requires it.
- Add bounded cache, superseded-request cancellation and timestamp/frame-index disclosure.

**Gate:** VFR, rotation, HDR fallback and batch memory behavior are recorded on A96.

### Phase 7 — GIF Maker

- Freeze short-clip limits, output-size warning and quality presets.
- Implement or adopt a license-cleared streaming GIF89a writer with structural and Android decode validation.
- Use bounded frame buffers and cancel-safe temp cleanup.

**Gate:** GIFs decode in Gallery/Android, do not exceed memory/thermal limits in the A96 matrix, and all encoder notices are complete.

### Phase 8 — Ten-tool hub, history, accessibility and release hardening

- Add the home hub and tool cards only after each tool has a real capability state.
- Unify settings, history, share/open actions, retry, error reports and privacy copy.
- Test large fonts, reduced motion, TalkBack semantics, API-26 legacy storage, Android 13 picker, airplane mode, no notification permission and app restart.
- Keep the browser preview as a design/reference artifact; it is not media-processing evidence.

**Gate:** every tool has a real status (available/unsupported/experimental), all A96 gates are evidenced, and the release notice/native audit is complete.

## 10. Immediate next actions after this report

1. Review this report and its ten-tool matrix as the canonical planning artifact.
2. Keep the ten-tool expansion staged; complete the physical Oppo A96 V1 installation/runtime gate and confirm the next implementation authorization and free build/test quota before adding tools.
3. When authorized, begin at Phase 0; do not jump directly to GIF, MP3 or FFmpeg.
4. Update the Drive Research Index and Master Tracker so no row says “implementation underway” while no compile/APK/device evidence exists.
5. Preserve the current branch and report link in all future tracker entries; do not use older branch names as evidence.

## 11. Source links

### Official Android / Media3

- [Media3 Transformer](https://developer.android.com/media/media3/transformer)
- [Transformer getting started](https://developer.android.com/media/media3/transformer/getting-started)
- [Transformer transformations](https://developer.android.com/media/media3/transformer/transformations)
- [Transformer Composition](https://developer.android.com/media/media3/transformer/composition)
- [Transformer customization](https://developer.android.com/media/media3/transformer/customization)
- [Media3 supported formats](https://developer.android.com/media/media3/transformer/supported-formats)
- [MediaExtractor reference](https://developer.android.com/reference/android/media/MediaExtractor)
- [MediaMuxer reference](https://developer.android.com/reference/android/media/MediaMuxer)
- [MediaMetadataRetriever reference](https://developer.android.com/reference/android/media/MediaMetadataRetriever)
- [MediaCodec reference](https://developer.android.com/reference/android/media/MediaCodec)
- [SonicAudioProcessor reference](https://developer.android.com/reference/androidx/media3/common/audio/SonicAudioProcessor)
- [Android platform supported formats](https://developer.android.com/media/platform/supported-formats)
- [Android Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker)
- [Android shared media storage](https://developer.android.com/training/data-storage/shared/media)
- [Android 16 job quota behavior](https://developer.android.com/about/versions/16/behavior-changes-all)
- [Android 15 foreground service types](https://developer.android.com/about/versions/15/changes/foreground-service-types)
- [16 KB page sizes](https://developer.android.com/guide/practices/page-sizes)

### Pinned repositories

- [androidx/media](https://github.com/androidx/media/tree/c2ad13e8f34b72c4b4bf63bfa0af811e0f129e14)
- [JoshAtticus/Compressor](https://github.com/JoshAtticus/Compressor/tree/a2ac1b8d044bdd799dc37ad05cce6094ba449df7)
- [deepmedia/Transcoder](https://github.com/deepmedia/Transcoder/tree/a28e1eaf575181f2911f857d978e539b41625de0)
- [Guiwan12/My_Editor](https://github.com/Guiwan12/My_Editor/tree/a07e52f0f59f4260ef3c04306db6076ad0db88bf)
- [square/gifencoder](https://github.com/square/gifencoder/tree/4accfa10f209bd4bdedf1b52725673f335f1ac1f)
- [vanukrishnans-source/gif-maker](https://github.com/vanukrishnans-source/gif-maker/tree/42b1aa9f9b55a666cd0aa95b1eb12c53637e54fd)
- [FDzaki-dev/vidsize](https://github.com/FDzaki-dev/vidsize/tree/8380e2ec7cbe5ec7e17f86e3280ee97e2811e6e7)
- [reynierlabaut/audio2mp3-core](https://github.com/reynierlabaut/audio2mp3-core/tree/31e56e982556e080f5db354ae1335911af00f21e)
- [nedhuohuo/android-lame-mp3](https://github.com/nedhuohuo/android-lame-mp3/tree/5b42f14031f514d017046c80ad0b6d31b33f2d20)
- [HE-SOFT/lame-for-android](https://github.com/HE-SOFT/lame-for-android/tree/db9cd61ca487224426a2a43e4f282d76ace57cb4)
- [naman14/TAndroidLame](https://github.com/naman14/TAndroidLame/tree/59616bf8f046623df23f58ecba4301e30a4baa4c)
- [jcodec/jcodec](https://github.com/jcodec/jcodec/tree/4ba922aca445c4df59f99e183c79d0538e5cb53f)
- [aozora-b/Sela](https://github.com/aozora-b/Sela/tree/8fdb62c0da640403e73fe90774cc1ff339e69937)
- [bilibili/BurstLinker](https://github.com/bilibili/BurstLinker/tree/b527b5c1a3cfdd82f0396332724d36363c4649d5)
- [wseemann/FFmpegMediaMetadataRetriever](https://github.com/wseemann/FFmpegMediaMetadataRetriever/tree/b22f62c82f0639506555bfba7eff51c04cb0f0b6)
- [JMR-dev/LibreMediaConverter](https://github.com/JMR-dev/LibreMediaConverter/tree/64d5cbf738956c8750cb3be133bfb810241d6c47)
- [tharunbirla/LibreCuts](https://github.com/tharunbirla/LibreCuts/tree/a510390371fa96f0b44b833c941213bba8f3570)
- [devhyper/open-video-editor](https://github.com/devhyper/open-video-editor/tree/8433439dc2cfbb8946155c86a808a0587a6c2d6f)
- [EmmaCoded/Compresor-Android](https://github.com/EmmaCoded/Compresor-Android/tree/2b006f472e702d38cfb5e30d2c27b69fa9e52360)

## Final status

This document is a complete research and planning deliverable for the offline ten-tool Android toolkit. It does not authorize ten-tool implementation by itself or convert source inspection into ten-tool build or device evidence. Separately, V1 Splitter & Trimmer is CI-verified on `main` at `1b9ba54cf4fe325d71199d9098566fcf099833ca`; only physical Oppo A96 installation and runtime testing remains unverified.
