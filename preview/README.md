# Video Splitter V1 static companion

This directory contains the polished, responsive static showcase and clickable V1 mirror for Video Splitter. It is intentionally HTML/CSS/JavaScript only: no backend, paid APIs, trackers, analytics, media uploads, browser encoding, or generated video files.

The responsive phone-frame preview walks through:

1. Home;
2. Choose Video;
3. Editor with Equal parts or Trim, 15/30/60/90-second presets, custom duration, and Fast or Exact;
4. Review Parts;
5. Exporting with notification-style progress, validation, and Cancel; and
6. Results with validated clips, partial failure, Retry, Share next, Share all, per-part Share, and simulated quick playback.

Settings & About includes the Material 3 Light/Dark theme, default mode and duration, the offline privacy pledge, and open-source notices. The companion showcase explains the Fast vs Exact trade-off and keeps the exact project status and trust messaging visible.

The disclosure is deliberate: **Simulated UI Preview — real video splitting runs offline in the native Android APK.** The file picker uses only a displayed local filename; this page never reads media bytes.

## Run locally

From the repository root:

```bash
python3 -m http.server 4173 --bind 0.0.0.0 --directory preview
```

Open `http://localhost:4173/`. The standalone `VIDEO-SPLITER-APP_CLICKABLE_PROTOTYPE.html` contains the same HTML, CSS, and JavaScript inline for offline review. Keep it synchronized with `index.html`, `styles.css`, and `app.js` when changing the preview.

The repository-root `index.html` is a tiny root gateway to `/preview/`, while `vercel.json` rewrites static asset paths into this directory for Vercel. Together they keep the public Vercel root working without adding a backend or processing service.
