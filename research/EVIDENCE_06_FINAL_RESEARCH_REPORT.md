# Evidence 06 — Final research report and approval brief

Compiled 2026-12-22. This is the final evidence synthesis for the current research gate. It is deliberately separate from the implementation plan in [FINAL_REPORT.md](FINAL_REPORT.md): this document says what the research supports and what still needs approval or measurement. No Android build, emulator run or Oppo A96 test is claimed here.

## Executive conclusion

Build a narrow Android utility that makes one job trustworthy: turn a selected local video into correctly numbered, shareable parts without ads, uploads or watermarks. The product should not compete with CapCut/VN/InShot as a general editor. Its advantage should be visible correctness and recovery:

- an honest Fast versus Exact choice;
- predicted boundaries and part count before export;
- a hard maximum applied to both video and audio tracks;
- source-safe, offline processing;
- background-safe progress and cancellation;
- validated results with Share all, Share next and Share one;
- clear partial-failure and retry behavior.

The research supports this direction, but it does not prove market demand or engine performance. Those claims require prototype review and real-device evidence.

## What the evidence says

### 1. The category has a stable job, not a stable trust model

Specialist products repeatedly use the path choose video → choose preset/custom duration → split → share. Presets, trim, recent outputs and ordered sharing are familiar. At the same time, visible reviews report wrong durations, missing/empty outputs, slow or failed processing, quality/size changes, ads and watermark changes. See [EVIDENCE_01_COMPETITOR_RESEARCH.md](EVIDENCE_01_COMPETITOR_RESEARCH.md) and [EVIDENCE_05_USER_REVIEWS_AND_PAIN_POINTS.md](EVIDENCE_05_USER_REVIEWS_AND_PAIN_POINTS.md).

**Decision:** keep the familiar path, but make boundary, mode, progress, cleanup and results more explicit than the baseline.

### 2. Open source has useful interaction patterns but no drop-in product

StatusCut is the closest narrow flow and demonstrates recent results, progress, ordered share and posted markers. LosslessCut Android demonstrates keyframe-aware seeking and custom accessibility. ClearCut demonstrates adaptive layout, semantic timeline actions and a rich export overlay. Open Video Editor and OpenCut demonstrate Compose editor structures but bring GPL/network or broad-scope constraints. The supporting repositories show how quickly export, storage and timeline edge cases grow.

**Decision:** adopt interaction ideas and an owned state model; do not copy GPL code, logos, names, icons, screenshots or distinctive visual identity. Use Media3 as a library dependency, not as an unexamined competitor implementation.

### 3. The engine constraint must be visible in the UI

A Media3 clip end is not, by itself, a final-file maximum. B-frames and complete audio frames can create a tail relative to the requested end. Fast copy/remux cannot cut arbitrarily; Exact re-encode can be slower and change output characteristics.

**Decision:** the UI must not say “exact” merely because a timestamp was entered. It must show the selected mode, predicted boundary, actual validation result and any limitation. Any over-limit candidate is rejected before gallery publication.

### 4. Android guidance favors privacy and standard semantics

The official Photo Picker can provide selected video access without broad runtime media permissions. MediaStore pending publication supports a private-until-complete workflow. Compose/Material components provide baseline semantics and 48dp interaction guidance; custom gestures need explicit semantics and alternate actions. Material motion guidance favors stable layouts, simple transitions and reduced-motion support.

**Decision:** use Photo Picker/document fallback, private temporary outputs plus pending publication, Material controls first and restrained standard motion.

## Recommended Version 1 experience

### Flow

1. **Home:** Choose video; show recent split jobs; keep settings secondary.
2. **Source preview:** confirm filename, duration, resolution, audio and size; play/scrub.
3. **Split setup:** choose WhatsApp/status preset, custom duration or equal part count; optional trim; choose Fast or Exact with plain-language trade-offs.
4. **Review:** show numbered predicted parts, start/end/duration, warnings, filename preview and space estimate.
5. **Export:** show overall/current-part progress, elapsed time, notification state and Cancel.
6. **Results:** show only validated outputs; Share all/next/one, preview/open, save/manage, retry failed part; preserve successful earlier parts.
7. **Settings/About:** default preset/mode, gallery behavior, privacy, open-source notices and a local copy-report action.

### Version 1 scope

- Split by duration.
- Split into an equal number of parts.
- Trim one selected range.
- A WhatsApp Status preset, without treating the platform’s current limit as a permanent engine truth.
- Fast and Exact modes with visible quality/speed/compatibility trade-offs.
- Numbered batch export, validation, progress, cancellation, retry and cleanup.
- Offline operation, no upload, no ads, no watermark, source untouched.

### Explicitly later or out of scope

- Split by file size.
- Filters, music, captions, templates, effects and multi-track editing.
- Accounts, cloud projects, analytics or online asset libraries.
- Copied competitor branding or proprietary visual identity.

## Product principles

1. **Maximum means maximum:** selected limits apply to the closed video and audio outputs, not only requested clip timestamps.
2. **Fast and Exact are honest labels:** Fast preserves encoded media where safe; Exact re-encodes when needed and can be slower/different.
3. **The source is read-only:** the picker URI is never modified or replaced.
4. **A result is not successful until validated and published safely:** failed/cancelled/over-limit temporary files are cleaned up.
5. **One failure does not hide safe work:** validated earlier parts remain available; failed parts show retry.
6. **Progress is a contract:** current operation, cancellation and cleanup status are always readable.
7. **Premium means calm and dependable:** hierarchy, spacing, feedback and accessibility matter more than visual effects.
8. **Evidence beats assumption:** no A96 performance, codec support, ColorOS background behavior or WhatsApp posting behavior is treated as proven until tested.

## Approval decisions requested

The research direction is ready for a product/design approval gate. Before full Compose UI or engine implementation proceeds, approve or revise:

1. The focused utility positioning rather than a general editor.
2. The Version 1 scope and the Fast/Exact terminology.
3. The screen flow: Home → Preview → Setup → Review → Export → Results.
4. The trust promises: offline, no upload, no ads, no watermark and source untouched, subject to later manifest/build verification.
5. The visual direction: restrained Material 3 hierarchy and standard motion, with exact palette/type/icon choices still open.
6. The rule that an over-limit or unvalidated candidate never reaches the gallery.

## Required next evidence gates

- Review the static flow prototype and record changes.
- Run the Media3 engine spike on representative clips, including B-frames, sparse keyframes, AAC tails, VFR, no-audio, portrait rotation and unsupported containers.
- Record the Oppo A96’s exact model/build, Android/ColorOS version, free storage and background restrictions.
- Measure Fast/Exact duration, file size, heat, memory, cancellation and gallery publication on the A96.
- Verify manifest/dependencies have no network permission/path and complete the license notice.
- Do not call a milestone passed until the evidence is captured; planned tests and source reading remain “not run.”

## Evidence files

- [EVIDENCE_01_COMPETITOR_RESEARCH.md](EVIDENCE_01_COMPETITOR_RESEARCH.md)
- [EVIDENCE_02_OPEN_SOURCE_CODE_ANALYSIS.md](EVIDENCE_02_OPEN_SOURCE_CODE_ANALYSIS.md)
- [EVIDENCE_03_UI_UX_DESIGN_RESEARCH.md](EVIDENCE_03_UI_UX_DESIGN_RESEARCH.md)
- [EVIDENCE_04_ANIMATION_AND_INTERACTION_RESEARCH.md](EVIDENCE_04_ANIMATION_AND_INTERACTION_RESEARCH.md)
- [EVIDENCE_05_USER_REVIEWS_AND_PAIN_POINTS.md](EVIDENCE_05_USER_REVIEWS_AND_PAIN_POINTS.md)
- [SOURCE_REGISTRY.md](SOURCE_REGISTRY.md) for the broader source/access register.

## Final status

Research synthesis: **complete for this gate**.

Implementation approval: **awaiting review of this evidence pack**.

Android build/device evidence: **not run**.