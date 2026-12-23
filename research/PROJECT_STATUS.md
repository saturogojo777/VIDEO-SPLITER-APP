# Project Status

Last updated: 2026-12-22

**Research and the revised planning pass are complete. The user approved the focused offline direction and V1 scope on 2026-12-22. The first testable Android half milestone is now written on the implementation branch; no Android build, APK, install or device test has passed.**

| Phase | Work | State |
|---|---|---|
| 0 | Inspect the repository and Google Drive | Done |
| 1 | Competitor and user-problem research | Done |
| 2 | Open-source code analysis | Done (code read, nothing run) |
| 3 | Features and Version 1 scope | Done; revised with hard bounds and integrity rules |
| 4 | Architecture and video engine | Done on paper; Media3 overrun risks documented |
| 5 | Build roadmap and test plan | Done; revised with free-budget controls, web preview and A96 gates |
| — | Final research report | Done; revised final plan approved |
| — | Android half milestone source | Written: wrapper, core planner/tests, picker, metadata, preview, Fast/Exact engine, validation/publication and Compose flow |
| — | Android compile/test/APK | Not run; Java/Android SDK are unavailable in this sandbox and CI is held for the free-usage check |
| — | Oppo A96 evidence gate | Not run; required before calling this milestone validated |
| — | Web flow preview | Built as a static flow reference |

## Current branch and repository

- Working branch: `arena/ca6f7ba0-video-spliter-app`, from `main` at `ca809c8`.
- The repository now has a reproducible Gradle 8.13 wrapper and the first implementation slice. The source exists, but compilation and runtime behavior remain unverified.
- Provisional development identity: `Video Splitter` / `com.saturogojo.videosplitter`. Confirm the permanent identity before release setup or publication.
- The Android sandbox lacks Java, the Android SDK and Maven access, so no local Android build, emulator run or device test has been claimed.

## Settled scope

- General splitter and trimmer, not WhatsApp-only.
- Version 1: split by duration, split into equal parts, trim, WhatsApp Status presets, numbered batch export.
- Version 2: split by file size.
- Offline, no upload, no watermarks, no ads or paid APIs.
- Original source remains untouched.
- Failed, cancelled and over-limit exports must not leave corrupt gallery files.
- Fast and Exact are explicit modes with visible quality/speed/compatibility trade-offs.
- Every Android milestone requires a real Oppo A96 gate; the user reports Android 13, while the exact ColorOS version/build remains to be recorded.
- Development/testing uses only free quotas; GitHub billing is checked before manually running CI.
- Batch export means all parts of one selected video in one run.
- Release signing credentials stay outside the repository.

## Implementation slice written in this milestone

- `core/` owns deterministic duration presets, equal-part boundaries, one trim range and numbered filenames.
- `app/` uses Photo Picker on modern Android and `ACTION_OPEN_DOCUMENT` as the lower-version fallback; the source URI is probed for duration, resolution, size, audio and rotation.
- Media3 ExoPlayer provides the basic preview. Fast uses Android `MediaExtractor`/`MediaMuxer` with normalized PTS and keyframe warnings. Exact uses an explicit Media3 Transformer re-encode.
- Every candidate remains private until the closed output passes duration/track validation. Valid outputs use pending MediaStore publication under `Movies/VideoSplitter/`; failed and cancelled temp files are deleted.
- Compose provides Home, Editor, inline part review, mode choice, Exporting progress/cancel, Results, sharing and retry for failed parts.

These are written/source facts only. They do not prove codec compatibility, output correctness on the A96, compile success or APK creation.

## Mandatory gates still open

1. Complete a read-only GitHub Actions quota/billing safety check; do not enable billing or paid runners.
2. After that check, manually run the workflow if free usage remains safe and record unit-test/lint/assemble/APK evidence.
3. Install the resulting debug APK on the physical Oppo A96, record exact ColorOS/device details and run the selected media matrix.
4. Confirm the provisional display name and package ID before release setup or publication.

## Evidence rule

No test is called passed unless it actually ran and its evidence is recorded. Source inspection, a planned test, an emulator result or a CI configuration is not a real-device pass. The Android source milestone exists, but compile, APK, installation and device results remain **not run**.
