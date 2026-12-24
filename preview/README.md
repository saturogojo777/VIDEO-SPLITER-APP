# VYLO Studio mobile editor design review

This directory now serves **VYLO Studio**, an original mobile-first video editor direction with a near-black surface system and violet `#7C5CFF` accent. The public entry is a standalone, installable PWA shell with two reviewable screens:

1. **Home** — New Project, recent project cards, quick tools, local-first trust copy, and install affordance;
2. **Editor** — preview stage, play/undo/redo, scrollable filmstrip timeline, fixed center playhead, audio/text lanes, zoom controls, and sliding bottom-sheet tool surfaces.

This is the requested **design approval step**. Import opens the real local file picker and a selected video can play in the preview, but editing/export actions are deliberately marked as design-review / Coming soon until the Home and Editor direction is approved. No button pretends to process media.

## PWA shell

- `manifest.webmanifest` provides the install metadata and original VYLO icon.
- `sw.js` caches the app shell for offline launch after the first visit.
- `studio.css` contains the mobile-first responsive system, 8px spacing rhythm, 44px+ touch targets, violet accent, bottom sheets, and reduced-motion rules.
- `studio.js` owns the design-review navigation, local picker preview, playback, timeline seeking, zoom preview, sheets and install prompt.

## Run locally

From the repository root:

```bash
python3 -m http.server 4173 --bind 0.0.0.0 --directory preview
```

Open `http://localhost:4173/`. Use HTTPS or localhost for the browser install prompt. The earlier Video Splitter V1 mirror remains available in `VIDEO-SPLITER-APP_CLICKABLE_PROTOTYPE.html`, with its historical assets in `styles.css` and `app.js`.

Native Android media processing remains separate and offline. The first approved feature implementation should be built and tested one feature at a time against a real video on an Android phone, as requested.
