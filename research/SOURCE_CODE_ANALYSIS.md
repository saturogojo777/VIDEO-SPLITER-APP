# Source Code Analysis

Compiled 2026-12-22. Commits and licenses are in [SOURCE_REGISTRY.md](SOURCE_REGISTRY.md). **Code was read, not built or run.** "Expected" marks behaviour inferred from how a library documents itself, not observed.

## 1. Four ways to cut a video on Android

| Approach | Used by | Cut accuracy | Speed | Main cost |
|---|---|---|---|---|
| Copy samples with `MediaExtractor` + `MediaMuxer` | losslesscut-android, Michaeldcs, StatusSplitter | Keyframes only | Fast | You handle tracks, timestamps and odd files |
| Media3 Transformer | StatusCut, Compressor, open-video-editor (non-lossless) | Exact (re-encodes), or keyframe copy | Fast to slow, by settings | Several key options are "experimental" |
| FFmpeg `-c copy` | StreamClip, LibreCuts, open-video-editor (lossless) | Keyframes only | Fast | Native binary size, licensing, maintenance |
| Own MP4 reader/writer with "smart cut" | simplestCUT | Exact, re-encodes only the edges | Mostly copy | Large, subtle code |

## 2. Media3 behaviour that matters

Read in [androidx/media](https://github.com/androidx/media) at the pinned commit. Latest stable is 1.11.2 (1.12.0 was at release candidate).

- **Exact cut, mostly copied:** `experimentalSetTrimOptimizationEnabled` re-encodes only from the cut point to the next keyframe and copies the rest. It works for a single MP4 item. It is skipped or falls back to a full export in some cases, for example when the clip ends before the next keyframe or the pieces can't be joined. `ExportResult.optimizationResult` says which happened.
- **Pure copy:** a clip that starts after 0 is re-encoded unless it is marked `startsAtKeyFrame` (`TransformerInternal.clippingRequiresTranscode`). Snapping to keyframes and setting that flag allows copying without FFmpeg, as long as nothing else forces re-encoding (effects other than 90° rotations, codec or HDR changes, encoder settings).
- **Edit-list trim:** `experimentalSetMp4EditListTrimEnabled` copies and tells players where to start. Players that ignore edit lists start at the earlier keyframe.
- Since 1.9.0 the default muxer is Media3's own in-app MP4 muxer.

## 3. Project notes

### StreamClip (Apache-2.0)
`app/src/main/java/com/pisces312/streamclip/`

- `service/FFmpegService.kt`: trim is `-i … -ss … -t … -c copy`, output forced to the MOV container.
- **Expected:** because `-ss` comes after `-i`, FFmpeg drops non-keyframes at the start, so video begins at the next keyframe while audio begins on time.
- `fragment/TrimSimpleFragment.kt`: whole seconds only; the job dies if you leave the screen; no percentage or cancel; raw FFmpeg errors shown.
- **Likely bugs** (same file): `videoDurationMs` is never reset, so a second video keeps the first one's length and range; preview clipping is applied once on load, not after the range changes.
- `service/BatchTaskService.kt`: a foreground queue with cancel, worth studying.
- Uses a self-built FFmpeg fork, 64-bit ARM only, and asks for all-files access.

### losslesscut-android (Apache-2.0)
- `engine/.../muxing/MuxingPipeline.kt`: deletes the partial output on any failure.
- `engine/.../muxing/ExtractorSampleCopier.kt`: seeks to the **next** keyframe on purpose, so an unsnapped cut drops footage. The timeline snaps to keyframes while dragging (`app/.../SeekerTouchHandler.kt`).
- Media3 is used for playback only. Android 10+, targets API 36. No export service or free-space check found.

### Michaeldcs/video-splitter (no license: ideas only)
- `core/.../SplitPlanner.kt`: split by duration, count or size; 1 s minimum clip; size mode assumes average bitrate with a 5% margin.
- `core/.../KeyframeSnapper.kt`: moves boundaries to the nearest keyframe so parts stay back to back.
- `engine/StreamCopyEngine.kt`: stream copy with a Transformer fallback.
- `work/ExportWorker.kt`: WorkManager in the foreground, 1–3 parallel copies, deletes partial files, resumes where it stopped.
- Its own test report says the APK was never built (the pure-Kotlin core tests pass).

### StatusCut (MIT)
`app/src/main/java/app/statuscut/`

- `VideoProcessor.kt`: original quality uses trim optimisation; other qualities re-encode at 70%, 50% or 30% of the source bitrate.
- `SplitService.kt`: foreground service; retries a failed fast cut with a full re-encode, **but any other failure deletes every part**.
- Picks videos with the Photo Picker; shares parts in order to WhatsApp or WhatsApp Business, with "Posted" marks and undo. Android 8+.

### simplestCUT (GPL-3.0: ideas only)
- `mp4/Mp4Cutter.kt`: own MP4 reader/writer; copies whole groups of frames, re-encodes cut edges, handles "open" groups, keeps HDR and rotation metadata.
- Android 15+ only.

### open-video-editor (GPL-3.0: ideas only)
`videoeditor/TransformManager.kt`

- Lossless export runs the retired ffmpeg-kit with `-ss` after `-i` and `-c:v copy`. This matches the lost-frames report in [#91](https://github.com/devhyper/open-video-editor/issues/91).
- Retries with AAC audio if the output is 0 bytes. FFmpeg progress is reported as a fixed 50%.

### LibreCuts (MIT code, GPL FFmpeg binary)
- `services/FFmpegRenderEngine.kt`: copy-trim puts `-ss` **before** `-i`, so (expected) clips start at the earlier keyframe, with extra footage.
- Ships `ffmpeg-kit-full-gpl`, and requests media-library and microphone permissions.

## 4. Library and licensing facts

- **ffmpeg-kit** is archived. open-video-editor still depends on it, and an open issue reports that fresh builds fail because its binaries left Maven Central ([#119](https://github.com/devhyper/open-video-editor/issues/119); not reproduced here).
- **FFmpeg** is LGPL-2.1+ unless built with `--enable-gpl`, which makes the build GPL.
- **LiTr** (BSD-2) is an actively updated alternative to Transformer; **deepmedia/Transcoder** (Apache-2.0) has had no commit since 2024-11. Neither was studied in depth.
- **16 KB pages:** apps targeting Android 15+ with native code need 16 KB-aligned libraries, and Play blocks non-compliant updates from 2027-02-01 ([guide](https://developer.android.com/guide/practices/page-sizes)). A Kotlin/Java app using platform codecs is already compliant.

## 5. Traps to avoid

1. **Parts longer than the limit.** StatusCut and Michaeldcs merge a tail under 1 s into the previous part, so a "90 s" part can reach almost 91 s. Nearest-keyframe snapping can also overshoot. WhatsApp cuts Status video at 90 s, so footage would be lost.
2. **Silent start/end shifts** from keyframe copying (see section 3).
3. **One failure discarding all finished parts.**
4. **Export tied to a screen**, so leaving cancels it.
5. **Fake or missing progress**, no cancel, raw engine errors.
6. **No free-space check** (none of the codebases checked has one).

## 6. Reuse rules

- Apache-2.0, MIT, BSD: code may be adapted with the license notice and attribution.
- GPL and unlicensed projects: learn the idea, write our own code.
- No code from any project has been copied into this repository.

## 7. Preliminary direction

To be settled in the architecture phase: **Media3 Transformer as the one engine**, with a fast keyframe-snapped copy mode and an exact mode using trim optimisation, and no FFmpeg unless real files prove it is needed. The open risk is that both modes depend on experimental or device-specific behaviour, so it needs testing on real phones.
