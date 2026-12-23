# Evidence 03 — UI/UX design research

Compiled 2026-12-22. This document translates competitor patterns, source inspection and official Android/Material guidance into a proposed experience for a focused offline splitter. It is a design recommendation, not a user-validation result and not a final visual identity.

## Research inputs

- Specialist and general-editor product flows and store claims: [EVIDENCE_01_COMPETITOR_RESEARCH.md](EVIDENCE_01_COMPETITOR_RESEARCH.md).
- User reports and issue evidence: [EVIDENCE_05_USER_REVIEWS_AND_PAIN_POINTS.md](EVIDENCE_05_USER_REVIEWS_AND_PAIN_POINTS.md).
- Source-level UI patterns: [EVIDENCE_02_OPEN_SOURCE_CODE_ANALYSIS.md](EVIDENCE_02_OPEN_SOURCE_CODE_ANALYSIS.md).
- Official guidance: [Compose animation quick guide](https://developer.android.com/develop/ui/compose/animation/quick-guide), [Compose semantics](https://developer.android.com/develop/ui/compose/accessibility/semantics), [Compose accessibility defaults](https://developer.android.com/develop/ui/compose/accessibility/api-defaults), [adaptive apps](https://developer.android.com/develop/ui/compose/layouts/adaptive/get-started-with-adaptive-apps), [Photo Picker](https://developer.android.com/training/data-storage/shared/photo-picker), [shared media storage](https://developer.android.com/training/data-storage/shared/media), and [Material 3 motion](https://m3.material.io/styles/motion/overview/how-it-works).

## Core user mental model

The user is not asking for a video editor. They are asking to make a long video shareable without losing trust in the source or having to repair the outputs manually. The experience should therefore answer six questions in order:

1. **Which video am I using?**
2. **What will the app do to it?**
3. **Where will the parts actually start and end?**
4. **Is the selected mode fast or exact, and what trade-off does it make?**
5. **Is the export still working, and can I stop it?**
6. **Where are the finished parts, and how do I share them in order?**

## Recommended information architecture

### 1. Home / Choose video

Purpose: start one job immediately and recover recent work.

- One dominant **Choose video** action.
- A short promise: offline processing, no watermark, source remains untouched. Keep this factual and testable.
- Recent split cards only when they exist; show filename, part count, date and a continue/open action.
- A small settings/about entry, not a dashboard of secondary tools.
- Use Android Photo Picker for video selection by default. It grants access to selected media without broad media-library permissions; offer the system document picker as a compatibility fallback where needed.

### 2. Source preview

Purpose: confirm the input before configuration.

- Video preview with play/pause and a standard accessible seek control.
- Filename, duration, resolution/orientation, audio presence and approximate source size.
- A clear **Use this video** / **Back** decision.
- Do not expose a full multi-track timeline at this stage.

### 3. Split setup

Purpose: make the request legible before export.

- Platform presets as selectable controls: WhatsApp Status, Instagram Story, 15 s, 30 s, 60 s, 90 s where the user wants them.
- Custom duration and equal-part options as explicit modes, not hidden behind a slider.
- A compact summary that updates immediately: “7 parts; last part 18 s.”
- Optional trim-before-split with start/end values and a preview.
- **Fast** and **Exact** cards with plain-language trade-offs:
  - Fast: preserves encoded media when possible; may move a boundary back to a safe keyframe and can be unavailable for some inputs.
  - Exact: re-encodes to honour the requested boundary more closely; may be slower, use more battery/storage and change codec/size/quality.
- A link or expandable explanation for users who want detail, without forcing every user through a technical screen.

### 4. Review parts

Purpose: make predicted boundaries visible before expensive work.

- Numbered list of parts: `Part 01`, start, end, duration and a thumbnail/preview affordance.
- Boundary warnings such as “Fast starts at the previous keyframe” or “Exact required for this boundary.”
- Output naming preview, e.g. `video_01.mp4`, `video_02.mp4`.
- Estimated temporary space and a preflight warning when free space is insufficient.
- One primary **Export parts** action and a secondary **Edit settings** action.

### 5. Export progress

Purpose: preserve confidence while the phone is busy.

- Overall progress and current-part progress.
- Current operation: preparing, exporting part 3 of 7, validating, publishing.
- Elapsed time; show an estimate only when confidence is reasonable.
- Cancel is always visible; cancellation explains that partial output will be removed or retained only when it has already passed validation.
- The system notification mirrors the same state for background safety. Avoid decorative animation that makes processing look busy without communicating work.

### 6. Results

Purpose: complete the sharing job.

- Success summary: number of validated parts, actual durations, mode used and any warnings.
- **Share all**, **Share next**, **Share one**, **Open**, and **Save/manage** actions.
- Numbered part cards with preview, duration, file size and validation status.
- A posted/shared marker is useful for ordered social posting, but it must never imply delivery confirmation from the target app.
- If one part failed, keep earlier validated parts visible and make retry explicit.

### 7. Settings / About

Keep this small in Version 1:

- Default preset and default mode.
- Save location / gallery behavior.
- Reduced-motion and haptics preferences where needed.
- Privacy statement: local processing, no account, no upload, no analytics unless explicitly added later.
- Open-source notices and support/report export.

## Component and layout guidance

### Hierarchy

- One primary action per state; secondary actions should not compete with Export or Share.
- Use stable surfaces, spacing and typography to create a premium feel. Do not rely on gradients, copied social-brand palettes or dense editor chrome.
- Keep technical details close to the decision they explain: boundary warnings belong next to the part, not only in Settings.

### Controls

- Prefer Material 3 Button, FilterChip/Segmented-style selection, Slider/RangeSlider, Dialog and BottomSheet components where they fit. They provide tested focus, keyboard and accessibility behavior.
- Every visible interactive target reserves at least 48dp. If the icon is visually smaller, keep the interactive layout area large enough rather than shrinking the target.
- A custom timeline or waveform must expose equivalent semantics: role, current value, range, start/end labels and accessible increment/decrement actions. A drag gesture alone is not sufficient.
- Do not use content descriptions for decorative thumbnails or icons whose adjacent text already names the action; do use meaningful descriptions for icon-only actions.

### Adaptive layout

Use window size and posture rather than a device-name check:

- **Compact phone:** single-pane vertical flow; preview and setup stack; results use a list.
- **Medium width / landscape:** keep preview visible while the setup or results panel scrolls beside it where it remains legible.
- **Expanded window:** two panes can show preview and review/export details together; do not turn the utility into a three-pane editor by default.
- Keep export status and cancel reachable in every arrangement, including short-height landscape windows.

### Storage and privacy UX

- Use the selected URI and persist access only when the workflow needs it.
- Write temporary results privately first. Publish to MediaStore with pending semantics only after validation; tell the user the final gallery location.
- Do not request broad storage access when the picker/document flow is sufficient.
- The app’s offline claim must be backed by a manifest/dependency audit: no `INTERNET` permission and no network-dependent export path.

## State model to design and test

`Empty → Picking → Inspecting → Ready → Reviewing → Exporting → Validating → Results`

Every long-running state also needs:

- `Error` with a human-readable cause and retry route;
- `Cancelled` with cleanup outcome;
- `PartialSuccess` when earlier parts are valid and a later part failed;
- `NoSpace` before work begins;
- `Unsupported` for an input/mode combination that cannot be processed safely.

The screen must never look “done” while validation or gallery publication is still pending.

## Design decisions intentionally left open

- Exact color scheme, type scale, icon set and brand name remain open until the visual direction is approved.
- Whether the custom boundary review is a compact timeline or a list with preview cards should be decided after the M1 engine can report real boundaries.
- Exact Android minimum SDK and notification permission wording remain implementation/release decisions; the privacy-first picker direction is settled.

## Acceptance checklist for the design prototype

Before full Compose implementation, the static flow should demonstrate:

- a first-time user can choose a video and reach a clear split configuration without hunting through editor tools;
- the difference between Fast and Exact is understandable without reading a long technical document;
- the user can see predicted boundaries, part count, filenames and warnings before export;
- progress, cancel, partial failure and retry are all represented;
- results make ordered sharing and individual sharing equally discoverable;
- large text, TalkBack labels, keyboard/focus navigation and reduced motion do not remove essential information.

This checklist is a design gate. It is not evidence that the Android UI has been built or tested.