# Video Splitter V1 design showcase

A dark-blue, reference-matched visual design showcase for the **offline Android Video Splitter V1** flow. It is HTML/CSS/JavaScript only: no backend, paid APIs, trackers, analytics, media uploads, browser encoding, or generated video files. Real video splitting runs offline in the native Android APK.

The showcase presents ten phone screens covering only the implemented V1 surface:

1. **Home** — Choose Video, V1 tool cards (Split, By Parts, Trim, 90s Status) and the offline pledge.
2. **Video Preview** — placeholder scenic frame, scrubber, file name, duration, resolution, size and audio metadata.
3. **Video Splitter (Editor)** — By Duration / By Parts, 15/30/60/90s presets, custom duration, equal-parts stepper, optional trim, and explicit Fast / Exact modes.
4. **Review Parts** — part list with times and sizes, visible Fast keyframe warning, free-space check and Export.
5. **Exporting…** — circular progress, per-part status list and safe Cancel.
6. **Video Trimmer** — start/end handles and duration.
7. **Choose Mode** — honest Fast vs Exact comparison with no silent fallback.
8. **Results** — validated parts, Share All / per-part share and Open Folder.
9. **Safety Checks** — hard duration bound, closed-file validation, pending MediaStore publication and read-only source.
10. **Settings** — defaults and privacy state.

Buttons and chips are interactive **simulations** (presets, part count, mode, animated export progress, cancel, share states). The disclosure banner states plainly that no media is read, uploaded, or encoded in the browser.

## Files

- `index.html`, `styles.css`, `app.js` — the editable showcase.
- `assets/scene-mountain-lake.jpg`, `assets/scene-sunset.jpg` — local scenic thumbnails.
- `VIDEO-SPLITER-APP_CLICKABLE_PROTOTYPE.html` — standalone offline single-file mirror with CSS, JS and thumbnails inlined. Regenerate with `python3 tools/build_preview.py` after editing.

The repository-root `index.html` is a tiny root gateway to `/preview/`, while `vercel.json` rewrites static asset paths into this directory for Vercel. Together they keep the public Vercel root working without adding a backend or processing service.

## Run locally

From the repository root:

```bash
python3 -m http.server 4173 --bind 0.0.0.0 --directory preview
```

Open `http://localhost:4173/`, or open `VIDEO-SPLITER-APP_CLICKABLE_PROTOTYPE.html` directly from disk with no server.
