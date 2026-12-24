# Cutline Black & White flagship demo

This directory contains the single final preview direction for the offline ten-tool video toolkit: **Cutline**. The design follows the locked Black & White reference system:

- dark default canvas `#0A0A0A`, surfaces `#141414` / `#1C1C1C`, hairline `#262626`;
- light toggle canvas `#FFFFFF`, surfaces `#F5F5F5` / `#EBEBEB`, hairline `#E5E5E5`;
- white dark-mode CTA / black light-mode CTA;
- `#EF4444` active timestamp, `#10B981` validated state and `#F59E0B` warning/spark only;
- original matte obsidian Cutline film-frame mark with a sharp diagonal cut and warm spark;
- transform/opacity motion, pill transitions, card entrance stagger, trim-marker pulse, progress shimmer and reduced-motion override.

## Flagship scope

`flagship-demo.html` is a standalone, installable PWA UI demo. It keeps the ten-tool hub interactive and honest:

- Splitter and Trimmer are marked **V1 Active**;
- Merger, Compressor, Crop / Resize, Audio Extractor, Rotate / Flip, Speed Changer, GIF Maker and Frame Extractor are marked **V2 Planned**;
- local filename picker, storage preflight, Fast / Exact selection, simulated export/cancel/partial-failure/retry, validated results, ordered Share Next / Share All, history, settings and Compose-ready tokens remain available;
- the browser never claims to encode media or write output files.

The root `index.html` redirects cleanly to `flagship-demo.html`. `manifest.webmanifest`, `sw.js` and `icons/cutline-mark.svg` provide the installable PWA shell.

## Run locally

From the repository root:

```bash
python3 -m http.server 4173 --bind 0.0.0.0 --directory preview
```

Open `http://localhost:4173/`. For the browser install prompt, use localhost or HTTPS. The preview is responsive and should be checked at both a desktop width and a narrow mobile width.

Native Android media processing remains separate and offline. No Android Kotlin, Gradle or CI files are changed by this preview update.
