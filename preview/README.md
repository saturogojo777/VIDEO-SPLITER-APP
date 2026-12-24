# Cutline UI/UX flagship demo

`flagship-demo.html` is the original standalone flagship demo produced from the UI/UX research pass. It is intentionally HTML/CSS/JavaScript only: no backend, paid APIs, trackers, analytics, remote fonts, media uploads, browser encoding, or generated video files.

The flagship includes:

- a ten-tool hub with explicit **V1-active** versus **V2-planned** status;
- Splitter and Trimmer control contracts with source metadata, filmstrip/range preview, typed time, Fast versus Exact disclosure, and a local filename-only picker;
- storage preflight, simulated determinate progress, cancel, partial failure, retry, validation, local history, preview and share handoffs;
- planned contracts for Merger, Compressor, Crop / Resize, Audio Extractor, Rotate / Flip, Speed Changer, GIF Maker and Frame Extractor;
- dark/light theme tokens, Compose-ready handoff, labelled icon actions, 44px-class controls, responsive phone/tablet layouts, and `prefers-reduced-motion` support.

The page is a **simulated UI demo**. It does not read media bytes or imply browser media processing. Native Android processing remains offline and separate. V1 Splitter and Trimmer remain CI-verified on `main` at `1b9ba54cf4fe325d71199d9098566fcf099833ca`; physical Oppo A96 testing remains unverified.

## Run locally

From the repository root:

```bash
python3 -m http.server 4173 --bind 0.0.0.0 --directory preview
```

Open `http://localhost:4173/` or `http://localhost:4173/flagship-demo.html`. The directory index redirects to the flagship. Earlier V1 mirror assets remain available as reference in `VIDEO-SPLITER-APP_CLICKABLE_PROTOTYPE.html`, `styles.css`, and `app.js`.

The repository-root `index.html` and `vercel.json` route the public static entry point into `preview/` without adding a backend or processing service.
