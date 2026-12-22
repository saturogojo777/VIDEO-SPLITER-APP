# Competitor Research

Compiled 2026-12-22. Store data comes from Google Play pages fetched that day. Review notes cover only the few reviews visible on those pages, so they are not a representative sample. Open-source notes come from code, docs and issues at the commits in [SOURCE_REGISTRY.md](SOURCE_REGISTRY.md). **No app was installed or run.**

## Summary

- Free, ad-supported "status splitter" apps are plentiful. The biggest one checked has 5M+ installs.
- The common baseline: preset lengths (15/30/60/90 s), a custom length, trimming, "no watermark", offline use, save and share.
- Visible complaints: inaccurate cut points, changed quality or size, slowness, ads and watermarks.
- Open-source options are toolkits, large editors, or very young splitters.
- None of the eight open-source codebases checked for it looks at free space before exporting.

## Google Play apps

| App | Installs / reviews | Updated | Money | What it offers | Complaints seen |
|---|---|---|---|---|---|
| [Video Splitter - Status Maker](https://play.google.com/store/apps/details?id=com.psma.videosplitter) (psma) | 5M+ / 87.6K | 2026-12-16 | Ads, in-app purchases | 30 s Status and 15 s Story presets, custom length | Watermark after an update; slower and lower quality since 5.1; ads despite a subscription |
| [Video Splitter for WhatsApp](https://play.google.com/store/apps/details?id=com.technicles.videosplitter) (technicles) | 1M+ / 12.7K | 2026-12-05 | Ads, in-app purchases | 15/30/60/90 s, custom, trim (FFmpeg); reminder to finish posting parts; shrink after splitting; import without gallery access | Visible reviews are positive. Some extras need an ad or Pro |
| [Better Video Splitter](https://play.google.com/store/apps/details?id=com.betteridea.video.split) | 1M+ / 15.6K | 2026-12-14 | Ads, in-app purchases | Split by time, count, file size or manual points; numbers on clips; compress | 10 s clips show as 11 s; unsupported formats |
| [Video Splitter: Story Cutter](https://play.google.com/store/apps/details?id=com.riseapps.videosplitter) | 100K+ / 11.5K | 2026-11-16 | Ads, in-app purchases | Custom split, trim, preview and share parts | 90 s parts run 1–2 s long; cannot type seconds |
| [Split video status parts](https://play.google.com/store/apps/details?id=com.salmahmed.videosplitter) | 100K+ / 1.79K | 2025-12-04 | Ads | 30 s default, custom, camera import | Output far larger than input; no "done" or stop; picker misses some videos; share one at a time |
| [Video Cutter & Status Splitter](https://play.google.com/store/apps/details?id=com.approids.videostatus.cutter.whatsapp) (approids) | 100K+ / 1.12K | 2026-07-08 | Ads | Fast (no re-encode) and Precise modes; equal parts; ordered sharing with tracking; many extra tools | Distorted quality after cutting (2023 review) |

One notable contradiction: the psma listing says "We **never** add a watermark", while the developer's reply to a review (2026-09-30) says the watermark can be removed by watching an ad.

## Open-source Android projects

| Project | License, stars | What it is | Worth learning | Weak spots seen |
|---|---|---|---|---|
| [losslesscut-android](https://github.com/tazztone/losslesscut-android) | Apache-2.0, 158 | Lossless trim, split and merge with a zoomable timeline | Cut points snap to keyframes; frame stepping; several segments in one export | Lossless only; `.mkv` error ([#152](https://github.com/tazztone/losslesscut-android/issues/152)); Android 10+; no space check or export service found |
| [StreamClip](https://github.com/pisces312/StreamClip) | Apache-2.0, 49 | Tabbed media toolkit built on FFmpeg | Plain trim screen with typed MM:SS; "open with" support | Whole seconds only; no percentage or cancel on trim; raw FFmpeg errors; asks for all-files access |
| [StatusCut](https://github.com/DeveloperSarim/StatusCut) | MIT, 5 | WhatsApp Status splitter on Media3 | Photo Picker; ordered posting with "Posted" ticks and undo; simple home screen | One failed part deletes every part; generic error message |
| [StatusSplitter](https://github.com/letmese/StatusSplitter) | MIT, 0 | Keyframe-aligned lossless 30 s splitter | Guided sequential posting | README only; code not examined |
| [Michaeldcs/video-splitter](https://github.com/Michaeldcs/video-splitter) | None, 0 | Split by duration, count or size | Planning and keyframe-snapping logic; resume and cleanup | No APK ever built; dense screen |
| [simplestCUT](https://github.com/zeromaster3307/simplestCUT) | GPL-3.0, 0 | Lossless and "smart" cut | Re-encodes only the edges of a cut | Android 15+ only |
| [open-video-editor](https://github.com/devhyper/open-video-editor) | GPL-3.0, 750 | Trim-focused editor | Offers both lossless and re-encode export | Export failures; depends on the retired ffmpeg-kit; last release 2024-09 |
| [LibreCuts](https://github.com/tharunbirla/LibreCuts) | MIT, 1294 | Full editor, in beta | Shows how large the scope grows | Many crash and export reports; ships a GPL FFmpeg build |
| [Compressor](https://github.com/JoshAtticus/Compressor) | MIT, 869 | Video compression | Size estimate before export; target-size presets; visible Cancel; no storage or internet permission | Killed in the background ([#99](https://github.com/JoshAtticus/Compressor/issues/99)) |
| [ffshare](https://github.com/caydey/ffshare) | GPL-3.0, 1165 | Compress, then share | Works from the share sheet | Backgrounding corrupts output ([#162](https://github.com/caydey/ffshare/issues/162)) |

**Desktop reference:** [LosslessCut](https://github.com/mifi/lossless-cut) (GPL-2.0, about 47k stars) shows keyframe markers with jump controls, and documents plainly that a lossless cut can start seconds earlier than chosen.

## What this suggests

These are inferences to test in the next phase, not user research.

1. Status presets, custom length and ordered sharing are the minimum.
2. Honest cut points are a gap: show where each part will really start and end, before exporting.
3. Trust matters: no watermark, and nothing between the user and Share.
4. Reliability is under-served: progress, cancel, background safety, space check, and keeping finished parts when one fails.
