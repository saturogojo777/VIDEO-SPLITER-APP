# VIDEO-SPLITER-APP — clickable prototype design rationale

**Checkpoint:** Phase 1 research/design gate
**Status:** Awaiting user approval; Android implementation remains blocked
**Compiled:** 2026-12-22 UTC

## Prototype artifact

- Drive prototype file: https://drive.google.com/file/d/1a46TEmiI5VDm5iSBjRoms7DvlJO48U7x/view?usp=drivesdk
- Drive prototype folder: https://drive.google.com/drive/folders/1udydXoSRAxx_AA6e1z6BHh1ZyN2k3CuW
- Drive rationale file: https://docs.google.com/document/d/1hsu6wU_hr_RgbiOUDWXMqzZSbrWE09AT/edit?usp=drivesdk
- Repository source: https://github.com/saturogojo777/VIDEO-SPLITER-APP/tree/arena/ca6f7ba0-video-spliter-app/preview
- Local run: `python3 -m http.server 4173 --bind 0.0.0.0 --directory preview`

The Drive file is a standalone HTML artifact. It can be downloaded and opened locally; the repository source keeps the editable HTML, CSS and JavaScript separated. No deployment or paid service was used.

## What is being proposed

This is an original interaction direction for a focused offline video utility, not a final brand system. The displayed working name **Video Splitter** is descriptive and provisional. The final brand name, exact palette, typography and icon system remain open for approval.

The proposed visual language uses a quiet ink/slate base, a blue action color, amber warnings and green validation. It is intentionally restrained: strong hierarchy, generous spacing, compact status tags and stable layouts do the work instead of decorative motion. The colors are a direction to critique, not a locked design token set.

## Flow rationale

### 1. Home

A clear “Start a new split” action is paired with three trust promises: offline by default, proof before publish and recoverable work. This makes the product’s differentiator visible before the user chooses media and keeps the home surface narrower than a general editor.

### 2. Choose Video

The source card is explicit about read-only handling and local-only behavior. The file picker is represented for layout review, but the prototype reads only a displayed filename. Duration and keyframe spacing are demo controls so the boundary behavior can be inspected without a real media engine.

### 3. Split or Trim

Split and Trim are separate jobs rather than hidden modes. Fast and Exact are side-by-side with plain-language trade-offs:

- **Fast:** keep compatible encoded tracks where safe; a requested boundary may move earlier to a keyframe.
- **Exact:** re-encode when needed to prioritize requested timing; it is slower, can change output characteristics and still needs validation.

The boundary preview shows the requested line and safe line together. A hard maximum is described as a closed-output validation rule, not merely a requested timestamp.

### 4. Review Parts

The review screen gives each predicted part a number, start, end, duration and filename before work begins. The amber warning appears for Fast boundary movement and for Exact’s validation caveat. A simulation selector makes the three important test narratives easy to review without pretending that a real export occurred.

### 5. Export

The export screen is deliberately calm and legible. A simulated-processing pill, determinate progress, current part, queue status and three integrity checks communicate what the future Android implementation must prove. Cancel is a first-class action. The prototype also demonstrates a partial failure where Part 02 needs a retry while Part 01 remains validated.

### 6. Results and Sharing

Results show only validated parts as shareable. Failed, canceled and not-reached rows remain visible but cannot be silently included. Share next, Share all and per-part Share make ordered handoff explicit. The prototype uses toast feedback for the handoff; the Android app must later resolve the actual WhatsApp intent and capture device evidence.

## Research-to-screen mapping

| Evidence / principle | Prototype response |
|---|---|
| Specialist splitters use choose → preset/custom → split → share | Short six-step flow with an obvious primary action at every stage |
| Reviews report wrong durations and difficult exact entry | Predicted boundaries, typed demo duration, target/safe lines and a boundary warning |
| Media3 clipping is not an application-level final-file maximum | Hard maximum is shown as post-export validation before publication |
| StatusCut exposes progress, results and ordered sharing | Queue, validated rows, Share next and Share all |
| LosslessCut and ClearCut show the cost of custom gestures and rich timelines | Standard-looking controls and explicit state labels first; no custom timeline claim |
| Android privacy guidance favors picker access and pending publication | Read-only/source-safe copy and private-until-validated language |
| WhatsApp general Status evidence currently says 90 seconds; API handoff page says 60 seconds | 90-second preset can be reviewed, API caveat stays separate, Custom remains available |
| Product constraints: offline, no upload, no ads, no watermark, no accounts, no paid APIs | Banner and repeated status language; no network or account affordance |

## Explicitly simulated / not yet proven

- No video bytes are read or encoded.
- No output file is created, published to a gallery or handed to WhatsApp.
- Progress, Fast/Exact boundaries, validation, cancellation, partial failure and retry are illustrative state transitions.
- Actual codecs, B-frames, audio tails, VFR, rotation, storage, heat, memory, background behavior and Oppo A96 performance are not observed.
- Actual WhatsApp intent resolution and acceptance of 90-second versus 60-second handoff surfaces are not observed.
- Competitor runtime behavior and the open-source apps’ running UI behavior remain unobserved; the source/listing matrix is linked in `EVIDENCE_07_RESEARCH_GAPS_AND_SOURCE_SCREEN_MATRIX.md`.

## Approval questions

1. Is the focused utility direction preferable to a general editor?
2. Is the six-step flow and the proposed V1 scope correct?
3. Are Fast and Exact understandable and honest enough?
4. Should the boundary warning, partial-success retention and retry behavior change before Android implementation?
5. Which brand name, palette, typography and icon direction should replace this provisional visual direction?

**Gate:** Do not begin Android implementation, modify application code, deploy or purchase services until the research direction, V1 scope and clickable prototype are explicitly approved.
