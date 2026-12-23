# Architecture and Video Engine

Compiled 2026-12-22. Based on Media3 source at commit `c2ad13e` and Android documentation. The user approved the plan; M0 shell files and a static M0.5 preview exist, but the engine and full Android UI are not built. **No Android build, install or device test has run.**

## Non-negotiable invariants

1. A selected maximum segment duration is a hard upper bound. No video or audio track may be published beyond it.
2. The input URI is read-only. The original file is never edited, replaced, deleted or re-muxed in place.
3. A failed, cancelled or over-limit export is deleted from temporary storage and is never left as a corrupt gallery item.
4. Fast and Exact are visible, deliberately different modes. A quality-changing fallback is never silent.
5. Processing is offline, with no `INTERNET` permission, no uploads, no watermarks, no ads or paid APIs in Version 1.
6. Release signing credentials stay outside the repository.
7. A real Oppo A96 test is a mandatory gate for each Android milestone; an emulator or an unverified CI build cannot substitute for it.

## Decisions

| Area | Choice | Main reason |
|---|---|---|
| Language and UI | Kotlin, Jetpack Compose after the web preview | Standard for a new Android app; the flow is reviewed before the full Android UI |
| Engine | Media3 Transformer 1.11.2 first | Apache-2.0, uses the phone's codecs, no FFmpeg binary |
| Default cut | Fast: copy compatible tracks, cut only at safe boundaries | Original quality, quick, low resource use |
| Exact cut | Re-encode, using trim optimisation only when validated | Requested cut positions |
| Background work | Foreground service | Long media work must remain visible and resumable |
| Saving | Private temporary file, validate, then publish to the gallery | No half-written/corrupt gallery outputs |
| Android versions | Minimum 8.0 (API 26), target API 36 | Reach; Play currently requires target 36 |
| Network | No `INTERNET` permission | The app cannot upload or fetch media |
| Cost | Free libraries and included CI quota only | No paid service or accidental charge |

**Web preview first.** Before implementing the full Android interface, review the small local web interaction preview in `preview/` of picker → mode choice → part list → export state → results. It is a design/flow checkpoint, not a browser video editor; it creates no media files and does not upload the selected name.

**Why Android 8.** It covers about 98% of Android use in [Pakistan](https://gs.statcounter.com/android-version-market-share/all/pakistan) (StatCounter page views, November 2026) and 99% of devices [worldwide](https://theuptimereport.com/android-market-share-by-version/) (Google's October 2026 figures). Starting at Android 10 would give about 92% and 94%. The cost is one storage permission and a second way of saving on Android 8 and 9.

**Media3 minimum SDK check.** The pinned Media3 checkout has hardcoded `minSdk = 29` in `demos/surface/build.gradle.kts`, but the same grep found no such hardcode in the selected `transformer`, `common`, `exoplayer`, `muxer` or `inspector` library modules. The app still verifies the resolved dependency manifests and installs on API 26 at M0; this is a checked plan assumption, not a claim that an API-26 build has already run.

**Oppo A96 gate.** The target device is the user's Oppo A96 (CPH2333, Snapdragon 680). The user reports Android 13; M0 records the exact ColorOS version/build, free storage and model details from the phone. Its 1080p capability is the baseline; 4K input/output is not assumed until measured. Every Android milestone requires this physical device gate.

**Why not FFmpeg.** ffmpeg-kit is archived, it adds large native libraries, and it brings LGPL or GPL duties. A pure Media3/Android-codec route is smaller and easier to keep offline.

**Fallback.** If Transformer fails the M1 spike, write a separate copy loop with Media3's `MediaExtractorCompat` and `Mp4Muxer`, still behind the same `ExportEngine` interface. The fallback must implement the same hard-bound validation and cleanup rules; it is not permission to relax them.

## Structure

```
Picker → MediaProbe → SplitPlanner → Preview list
                                          │ Export
                                          ▼
              ExportService (foreground, one part at a time)
                ExportEngine → private temp → bound validator → gallery
                                          │
                                          ▼
                   Job file → Progress and Results screens
```

Two modules: `core` (plain Kotlin: planner, names, times, bounds and size estimates; testable without a phone) and `app` (everything Android). The web preview is a separate small design artifact and is completed before the full Compose UI.

| Component | Job |
|---|---|
| MediaProbe | Duration, tracks, codecs, rotation, HDR, size, keyframes and track timing |
| SplitPlanner | Turns a split mode and cut mode into non-overlapping ranges and hard bounds |
| ExportEngine | Exports one part with Transformer or the fallback; reports actual conversion, progress and cancel |
| OutputBoundsValidator | Reads the completed temporary MP4 and rejects any video/audio end beyond its bound |
| ExportService | Queue, notification, failures, resume and cleanup |
| Output | Names, space check, atomic-ish publish protocol, gallery indexing and sharing |

## Fast and Exact behaviour

### Fast

Fast copies compatible encoded tracks. It preserves source quality and is usually much quicker, but it cannot create a new intra frame at an arbitrary time. It is compatible only with inputs and tracks the selected MP4 muxer can copy. Unsupported codecs, unusual timing or a required non-keyframe start are reported as Fast-unavailable rather than silently transcoded.

### Exact

Exact decodes and re-encodes the part when needed. It can cut near the requested time and can make inputs that Fast cannot handle usable, but it is slower, lossy in the video track, more demanding on the A96, and may change codec, bitrate, HDR or size. The result screen reports the actual conversion. The user is told before export when Exact is selected; no silent Fast-to-Exact switch is allowed.

Media3's trim optimisation may re-encode the beginning up to a keyframe and copy the remainder. It can fail or be abandoned because of keyframe placement, extraction or format mismatch, in which case a normal full re-encode proceeds only in explicitly selected Exact mode. `ExportResult.optimizationResult` is recorded for the report.

## Cutting and the hard maximum

### What the Media3 source shows

- `ClippingMediaPeriod` stops a clipped sample stream when a read returns a buffer at or beyond `endUs` and then sends end-of-stream. That is a source-stream boundary, not an independent proof about the final MP4's duration.
- The Transformer sample path passes accepted samples to `MuxerWrapper`; the wrapper coordinates tracks and records the greatest presentation timestamp, but it does not receive this app's maximum as a final-file safety limit.
- Media3 issue [#3647](https://github.com/androidx/media/issues/3647) reports a copied H.264 clip with B-frames containing frames past the requested end. The issue's exact result depended on the frame/keyframe layout. Therefore a requested clip end alone is not enough for Fast mode.
- The audio graph/exporter drains complete audio data and encoder frames. An audio frame/tail can therefore outlast the video boundary even when the video stream stops at the requested time. The app must count audio too; it must not rely on WhatsApp dropping a tail.

### Planned bound algorithm

For every part with a selected maximum, store an absolute source range and a `maxOutputDurationUs`/absolute end in the job file:

1. SplitPlanner uses half-open ranges and selects a boundary at or before the maximum for Fast. Equal-part targets are also checked against any configured maximum.
2. ExportEngine passes explicit clipping to Media3. Fast is allowed only for a safe keyframe/sample plan established by `MediaProbe`; if video and audio copy boundaries cannot both satisfy the bound, offer Exact.
3. Exact passes the requested end to the decoded path and uses an audio end policy that stops/encodes at the same bound. If the phone's codec still emits a tail, the candidate is rejected instead of published.
4. OutputBoundsValidator runs after the muxer closes and before gallery insertion/publication. It checks the final container, every track's timestamps/duration, and the expected start/end. The hard bound is applied to the longest track and is not replaced by a rounded UI duration.
5. If validation fails, delete the temporary output, write a diagnostic to the job report, retain previously completed valid parts, and offer a user-visible retry. Do not shorten, merge, relabel, or silently change mode.

The validator is a safety net, not a reason to accept a bad Fast plan. Unit tests and real A96 tests must include B-frames, sparse keyframes, AAC tails, variable frame rate and boundaries immediately before/after keyframes. The exact track-duration measurement and any codec-specific sample-duration handling are an M1 implementation decision, recorded with test evidence.

### Finding keyframes

`MediaExtractorCompat` (Media3 `inspector` module), video track only: `seekTo(time, SEEK_TO_PREVIOUS_SYNC)`. That is one seek per cut, with no full scan, using the same Media3 file readers as Transformer so the times should agree (test). Only a previous safe boundary is acceptable for a hard maximum.

### Fast planner rules

- **Duration and WhatsApp:** next cut = the last safe keyframe/sample boundary at or before `start + limit`. If it is not after the start, Fast cannot make a valid part; offer Exact.
- **Equal parts:** target each `k × length ÷ N`, then choose a safe boundary. If the result exceeds a configured maximum or two cuts land on the same boundary, offer Exact.
- **Trim:** the start may move back to the keyframe before the chosen start; the selected trim end is checked by the same output-bound policy if a maximum applies. The UI shows the actual start.

## Exact-mode details and compatibility

- Transformer re-encodes a part that starts after zero unless an edit-list trim or another supported path is deliberately used. MP4 edit-list trimming is not the default because players that ignore it can start at the earlier keyframe.
- If no bitrate is set, the encoder's bitrate comes from resolution and frame rate, not necessarily the source: about 8.7 Mbps for 1080p30 and 3.9 Mbps for 720p30 in the inspected Media3 defaults. A low-bitrate input could grow. The result reports this; any source-bitrate wrapper is an M1 experiment, not assumed.
- HDR preservation depends on the device encoder and API. If HDR cannot be kept, the app says that Exact may tone-map to SDR; it does not claim original quality.
- Codec fallback, resolution fallback or a different MIME type must be visible in the export report. If the fallback would violate the selected mode's promise, fail and ask the user to choose Exact.

## Background export

- A foreground service exports one part at a time and holds a wake lock so the phone does not sleep mid-part.
- Service type: `mediaProcessing` on Android 15+, `dataSync` on Android 10 to 14, subject to the final platform declarations.
- Not WorkManager: on Android 16, jobs [keep a runtime quota even alongside a foreground service](https://developer.android.com/about/versions/16/behavior-changes-all#job-quota-opt), and WorkManager workers are jobs.
- Android 15 [limits `mediaProcessing` services](https://developer.android.com/about/versions/15/changes/foreground-service-types) to 6 hours in 24; on timeout the app saves its state and stops. The UI reports an incomplete job rather than claiming success.
- A small job file records the source, ranges, selected mode, bounds and results. If the app is killed, it offers to finish remaining parts. Read access to the picked video is [persisted](https://developer.android.com/training/data-storage/shared/photo-picker/standard) for this.
- If notifications are denied, the export still runs, but Android shows it [only in the Task Manager](https://developer.android.com/develop/ui/views/notifications/notification-permission).
- A failed, cancelled or over-limit part removes its private temporary file and any legacy public `.part` file. It does not delete valid completed parts or touch the source.

## Saving, gallery publication and sharing

- Export each part to app-private storage, close it, validate it, then publish it to `Movies/<app name>/`.
- Android 10+: insert the MediaStore row with `IS_PENDING=1`; publish (`IS_PENDING=0`) only after validation and a complete write. Delete the row on failure/cancel.
- Android 8 and 9: write/copy under a non-media `.part` name, delete it on every failure/cancel, rename to the final `.mp4` only after validation, then scan the completed file. The gallery must be checked for absence of failed output in tests.
- Before starting, require free space for expected output, one extra part/temporary copy and a margin. If the check becomes stale and writing fails, cleanup still runs.
- The original URI is opened read-only. Capture a source fingerprint/metadata for the job and verify it is unchanged after a run.
- WhatsApp: open it with one validated part attached (`ACTION_SEND`); the user chooses My status. "Share next part" advances only after the user reports posting.

## Permissions

| Permission | When | For |
|---|---|---|
| None | | System photo/file picker selection |
| `POST_NOTIFICATIONS` | Android 13+, optional | Progress notification |
| `FOREGROUND_SERVICE` and type permissions | | Export service |
| `WAKE_LOCK` | | Exporting with the screen off |
| `WRITE_EXTERNAL_STORAGE` | Android 8 and 9 only | Saving to legacy public Movies |
| `ACCESS_NETWORK_STATE` | Added by some Media3 modules | Reads connection status; cannot send data |

There is no `INTERNET` permission. The app has no cloud account or paid API.

## Input support

- Main target: MP4 and MOV with H.264 or H.265 video and AAC audio.
- Other readable containers (MKV, WebM, 3GP, TS) come out as MP4. Fast mode can copy only what the selected MP4 muxer accepts (H.264, H.265, AV1, VP9, MPEG-4, H.263, Dolby Vision; AAC, AMR, Opus, Vorbis and raw audio). Anything else is Exact or a clear unsupported-input error.
- A video that cannot be read or decoded gets a clear message at import.

## Risks and gates

| Risk | Effect | Response |
|---|---|---|
| Media3 clipping does not itself prove final duration | Over-limit file | Hard planner boundary plus track-level post-export validator; delete before publication |
| B-frame or audio-tail overrun | User receives a part above the maximum | Dedicated tests; reject candidate; offer Exact or re-plan |
| Trim optimisation rarely works | Exact is slow | Exact is explicit; measure in M1 and report actual path |
| Screen recordings with long still stretches can time out ([#3357](https://github.com/androidx/media/issues/3357)) | Failed parts | Test file; preserve valid parts; report retry/limitations |
| Phone makers stop background apps | Export stops | Foreground service, wake lock, resume; mandatory A96 gate |
| A96 codec quirks (HEVC, HDR, 4K) | Failed or altered parts | Test measured capabilities; clear errors; do not promise 4K |
| Experimental Media3 settings change | Upgrades break | Pin the version; one engine interface; repeat A96 gate |
| API-26 dependency or legacy storage issue | Old-device failure | M0 manifest/build check and API-26 test; separate publication path |

## Later: split by size

The planner only needs a size estimate for any time range, so Version 2 adds a planner rule without changing the engine. It must inherit the same original-file, hard-bound, validation and cleanup invariants.

## Signing and repository hygiene

- Debug builds may use a CI-generated debug key; no user release secret is needed for them.
- The release keystore, passwords, aliases and signing credentials are created/stored by the user outside this repository. They are never committed, printed in CI logs, or placed in research files.
- A release build is not marked ready until the user verifies the signed artifact and the A96 release-candidate gate.
