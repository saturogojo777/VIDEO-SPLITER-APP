# Video Splitter

Offline Android video splitter and trimmer, now at the approved first testable half milestone.

## Current status

- The focused offline direction, V1 scope, Fast/Exact honesty rules and validated-parts-only publication are approved.
- The repository now contains a Gradle 8.13 wrapper, pure Kotlin duration/trim/equal-part planning with unit tests, Android Photo Picker/document fallback, metadata probing, a Media3 preview, Fast stream copy, Exact Transformer re-encode, closed-file validation, pending MediaStore publication and a Compose Home → Editor → Exporting → Results flow.
- The implementation is source-complete for this half milestone, but it is not a compiled or device-validated claim. No GitHub Actions run, APK, installation or Oppo A96 test has run yet.
- The physical Oppo A96 remains the mandatory device gate. Android 13 is recorded from the user; the exact ColorOS version/build, storage and runtime behavior still need evidence.
- Display name `Video Splitter` and package ID `com.saturogojo.videosplitter` are **provisional**. Confirm both before release setup; release signing credentials remain outside this repository.

## Integrity and privacy rules

- The selected source URI is read-only. Processing is local and no upload, account, ad, watermark, paid API or paid SDK is used.
- Fast and Exact are separate explicit paths. Fast never silently becomes Exact; keyframe-approximate boundaries are shown as warnings.
- A temporary output is validated only after the muxer/Transformer closes it. Invalid, over-limit, failed and cancelled candidates are deleted before gallery publication.
- Android 10+ publication uses a pending MediaStore row under `Movies/VideoSplitter/`; older Android uses the same destination folder with a FileProvider share URI.
- The manifest intentionally has no `INTERNET` permission. No GPL implementation is copied.

## Free-usage guardrail

Before manually running the GitHub Actions workflow, check GitHub billing and budgets and ensure the hard-stop/no-charge settings from [`research/ROADMAP_AND_TEST_PLAN.md`](research/ROADMAP_AND_TEST_PLAN.md) are in place. The workflow is intentionally `workflow_dispatch`-only so a push cannot start paid or metered work unexpectedly.

## Live website (Vercel, 100% in-browser)

`site/` is the deployed static Vercel app at **https://video-spliter-app-preview.vercel.app/** (project root `site`, build `npm run build`, output `dist`). Splitting runs entirely in the browser with `@ffmpeg/ffmpeg` + `@ffmpeg/core` (`ffmpeg.wasm`, ESM core loaded from the same origin): no video is uploaded, no server stores media, no ads/watermarks/third-party APIs. Duration / Equal / Trim, explicit Fast (`-c copy -shortest`) and Exact (`libx264`/`aac`) modes, closed-file duration validation, honest keyframe warnings, selective Exact retry, safe cancel, inline preview, share/download and store-only ZIP are all live. Browser E2E passed in Chromium on the deployed build (`31271df`), with only same-origin requests.

## Working website (local Python + native ffmpeg)

`web/server.py` serves a **functional local web app** (not a simulated demo). Pick a video, probe it with ffmpeg, split by duration / equal parts / trim in explicit **Fast** (stream copy) or **Exact** (H.264/AAC re-encode) mode, watch real progress, cancel safely, preview, and download parts or a ZIP. Every closed file is validated against the hard maximum before download. Files are deleted on request or after 30 minutes idle.

```bash
pip install -r web/requirements.txt
python3 web/server.py            # http://localhost:4173  ·  /showcase.html = design showcase
```

See [`web/README.md`](web/README.md) for endpoints, environment variables and privacy details. This server is a separate local tool; the Android app itself remains offline with no `INTERNET` permission.

## Local web preview (static design showcase)

The `preview/` showcase uses only static files and does not upload or process a video. It remains a flow reference, not the Android implementation. From the repository root:

```bash
python3 -m http.server 4173 --bind 0.0.0.0 --directory preview
```

## Android build

The sandbox does not include Java, the Android SDK or Maven access, so no local Android build has been claimed. The committed `gradlew` wrapper declares Gradle 8.13; the manual GitHub Actions workflow is the planned compile/test/APK evidence path after the free-usage safety check. Release credentials never belong in this repository.
