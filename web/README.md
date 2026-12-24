# Video Splitter — working web application

A real, functional local web app for splitting and trimming videos — **not a simulated demo**. It serves `index.html`, `styles.css` and `app.js` from this directory and runs a local `ffmpeg` backend for actual media processing.

## Capabilities

- **Real video probing:** duration, resolution, video/audio codecs, rotation, file size and keyframe timestamps.
- **Three split methods:** by duration (15/30/60/90s presets or custom), equal parts (2–20), and single trim range.
- **Two explicit engines:**
  - **Fast:** `ffmpeg -c copy -shortest` — bit-preserving stream copy with real keyframe warnings; over-limit candidates are rejected rather than silently switched to Exact.
  - **Exact:** H.264/AAC re-encode — precise boundaries and wide codec support.
- **Closed-file validation:** every finished part is re-probed against the hard maximum before it is offered for download.
- **Cancellation, live progress, retry:** real `ffmpeg -progress pipe:1` updates; cancel terminates the active process and deletes partial files; failed parts can be retried in Exact without losing validated parts.
- **Playback and export:** inline `<video>` preview (HTTP Range support), per-part download, Web Share API where supported, and Download All as a ZIP.
- **Cleanup:** files live in `/tmp/vs-jobs/<uuid>/`, are deleted on "Delete files from server" or after 30 minutes idle.

## Setup and run

```bash
pip install -r web/requirements.txt          # provides a static ffmpeg binary
python3 web/server.py                        # 0.0.0.0:4173 by default
```

Open `http://localhost:4173/`. `/showcase.html` serves the preserved 10-screen design showcase from `preview/`.

Environment variables: `PORT` (default `4173`), `HOST` (default `0.0.0.0`), `FFMPEG_BIN` (path to an existing ffmpeg), `VIDEO_SPLITTER_JOBS` (job directory), `VIDEO_SPLITTER_MAX_UPLOAD_MB` (default `500`), `VIDEO_SPLITTER_VERBOSE=1` for request logs.

## API

| Route | Purpose |
|---|---|
| `GET /api/health` | ffmpeg availability, version, upload limit |
| `POST /api/probe` | multipart `file` upload → `jobId`, `metadata`, `keyframes` |
| `POST /api/split` | JSON `{jobId, plan, seconds\|parts\|trimStart+trimEnd, mode, onlyIndexes?}` |
| `GET /api/status/<jobId>` | phase, progress, current/total parts, per-part results |
| `POST /api/cancel/<jobId>` | safe cancellation and temp cleanup |
| `GET /api/download/<jobId>/<file>` | part download (supports `Range` and `?inline=1`) |
| `GET /api/zip/<jobId>` | ZIP of all validated parts |
| `DELETE /api/jobs/<jobId>` | delete source, parts and logs immediately |

## Privacy note

This website has no account, ads, analytics, watermark or third-party service. The file is sent to the **local app server** you started (not a remote cloud) and removed on request or after idle expiry. For strictly on-device processing with zero network use, use the native Android app in `app/` (no `INTERNET` permission).
