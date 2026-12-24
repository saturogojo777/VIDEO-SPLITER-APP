# Cutline UI/UX synthesis and flagship demo handoff

**Date:** 2026-12-22
**Branch:** `arena/bd0908f0-video-spliter-app`
**Research scope:** seven Drive design packages plus ten pinned open-source Android repositories
**Implementation boundary:** `preview/flagship-demo.html` is a standalone, simulated web UI. It does not process browser media or change the Android app.

## Executive direction

Ship a **dark-first, quiet Material 3 command center** for an offline Android media toolkit. The product should feel closer to a well-labelled utility than a social editor: one primary action, compact source metadata, strong time values, generous touch targets, and honest disclosure of where work is copied, decoded, or re-encoded.

The prototype makes the central truth visible: **Splitter and Trimmer are V1-active; the other eight tools are V2-planned.** It demonstrates the shared job loop without implying native implementation or browser processing:

`local picker → source metadata → storage preflight → Fast / Exact choice → progress → cancel → partial failure / retry → validation → history → share handoff`

## What the research consistently rewarded

### From the seven design packages

- **Phone-flow storytelling:** Framelo, Kerf, Klyro and the Video Splitter packages made the core task legible as a sequence rather than as a dense dashboard.
- **A useful tool hub:** Klip's 10-tool hub and workspace make the product family discoverable, but the flagship keeps the cards compact and separates V1 from planned work.
- **Source bars and metadata:** filename, duration, resolution, codec and local-only status should sit near the preview, not hide in a settings screen.
- **Filmstrip / timeline preview:** a filmstrip, typed time values, range handles and playhead communicate what will happen better than a generic slider.
- **Fast versus Exact disclosure:** the user should choose the trade-off; a copy/keyframe path must not silently promise arbitrary precision.
- **Export drawer and result states:** progress, cancel, retry, partial success and share actions are first-class states, not afterthought dialogs.
- **Design-system handoff:** the best packages included light/dark roles, spacing, shape and Compose-ready tokens. Those ideas are reproduced as a small inline token section in the demo.
- **Local honesty:** “offline”, “no watermark”, “no cloud uploads” and “source remains read-only” are useful trust signals when they are true.

### From the ten pinned OSS repositories

| Repository / pinned SHA | License | Exact source areas reviewed | Adopt | Avoid / bloat assessment |
|---|---|---|---|---|
| [tazztone/losslesscut-android](https://github.com/tazztone/losslesscut-android/tree/4d051ecd9d8fbb778d74fc829fdcdb422fc5481f) @ `4d051ecd9d8fbb778d74fc829fdcdb422fc5481f` | Apache-2.0 | `feature/home/*`, `feature/video/*`, `feature/settings/*`, `feature/export/*`, `ui/components/*`, resource strings | Compose dashboard cards, recent sessions, sample media, labelled controls, custom seeker / waveform direction, animated and cancellable export overlay | It is a broad editor with a neon/complex treatment. Do not copy the feature surface or visual noise into the focused V1 path. |
| [jsh-me/simple-android-editor](https://github.com/jsh-me/simple-android-editor/tree/6c7b3aa165124afb792793a5f54ec563b7aef4f4) @ `6c7b3aa165124afb792793a5f54ec563b7aef4f4` | Apache-2.0 | `TrimmerActivity.kt`, `TrimmerAdapter.kt`, `TimeLineView.kt`, `activity_video_edit.xml`, `item_video_timeline_list.xml`, `TrimmerPresenter.kt` | Player + dark timeline, draw/cut/undo/redo concepts, custom bitmap filmstrip | Fixed screen math, weak hierarchy, small legacy controls and imperative state are not suitable as-is. |
| [SysAdminDoc/ClearCut](https://github.com/SysAdminDoc/ClearCut/tree/dee082e5bb0bde00179594fafbd26d25caf00044) @ `dee082e5bb0bde00179594fafbd26d25caf00044` | MIT | `AdaptiveEditorLayout.kt`, `DesktopSidebar.kt`, `PreviewPanel.kt`, `TimelineToolbar.kt`, `Timeline.kt`, `ExportSheet.kt`, `ProjectListScreen.kt`, `SettingsScreen.kt`, `Theme.kt` | 600dp adaptive breakpoint, phone stacked layout, tablet side-by-side layout, semantic content descriptions, labelled timeline toolbar, bottom-sheet export, ETA, cancel, incident report, trash confirmation | Feature surface is an entire NLE. Keep the adaptive shell and failure semantics; do not import multi-track, AI, interchange and project-management bloat into V1. |
| [AndroidDeveloperLB/VideoTrimmer](https://github.com/AndroidDeveloperLB/VideoTrimmer/tree/c15f1be0a1f9c7692318a1e78ce7680e2ae3bb65) @ `c15f1be0a1f9c7692318a1e78ce7680e2ae3bb65` | MIT | `VideoTrimmerActivity.java`, `VideoTrimmerView.java`, `RangeSeekBar.java`, trim layouts and strings | Minimal filmstrip, range-handle and preview relationship | Fixed dimensions, sparse labels, legacy progress behavior and limited accessibility. |
| [Intuz-production/VideoTrimmer_Android](https://github.com/Intuz-production/VideoTrimmer_Android/tree/5cfbe81ae6b796df548caabdcddd4b0da5d9bf99) @ `5cfbe81ae6b796df548caabdcddd4b0da5d9bf99` | MIT | trim activity / custom view, layouts, adapter, resources | Small trim surface and direct preview-to-range flow | Legacy dialog/progress and unclear cancellation / error affordances. |
| [iknow4x/Android-Video-Trimmer](https://github.com/iknow4x/Android-Video-Trimmer/tree/32bfa94dac8229b82e19605eb8b778016e2ce760) @ `32bfa94dac8229b82e19605eb8b778016e2ce760` | Apache-2.0 | trimmer activity, frame RecyclerView / adapter, playhead, time and max-duration resources | RecyclerView filmstrip, red playhead, frame stepping and maximum-duration guidance | Raw strings, older view conventions and incomplete semantics should not become the new UI language. |
| [titansgroup/k4l-video-trimmer](https://github.com/titansgroup/k4l-video-trimmer/tree/29601369245a34af57fe9f14b51475c46d31fb5b) @ `29601369245a34af57fe9f14b51475c46d31fb5b` | MIT | trimmer view / range seek bar, player activity, layouts, drawables and strings | Minimal trim mechanics and handle affordances | Fixed phone layout, sparse labels and old progress / error patterns. |
| [tharunbirla/LibreCuts](https://github.com/tharunbirla/LibreCuts/tree/a510390371fae96f0b44b833c941213bba8f3570) @ `a510390371fae96f0b44b833c941213bba8f3570` | MIT app; bundled FFmpeg path requires separate review | home/editor fragments, custom seek bar, bottom nav / sheets, export screen, history / settings, theme resources | Rich dark home/editor composition, bottom sheets, custom seeker, explicit export surface and task history | It is a large, XML-heavy editing suite. Use its grouping / sheet patterns, not its broad feature count or binary route. |
| [Ilovecat1949/AudioAndVideoEditor](https://github.com/Ilovecat1949/AudioAndVideoEditor/tree/b9e8778c4e15fe75310d578989ca6731f6dfb6c4) @ `b9e8778c4e15fe75310d578989ca6731f6dfb6c4` | Apache-2.0 | Compose home / functions center, task center, tool screens, config, theme / generated Material colors | Consistent Material 3 function grid, dedicated tool screens, task-center progress/cancel/delete affordances | Repetitive generic cards, ad/task/user-center surface and broad scope dilute a focused offline utility. |
| [LLhon/Android-Video-Editor](https://github.com/LLhon/Android-Video-Editor/tree/63d47268f624aaf2119e9376e5f261f69d2b34e0) @ `63d47268f624aaf2119e9376e5f261f69d2b34e0` | No repository license detected | main/editor activities, preview / filmstrip / filter layouts, adapters, strings and drawables | Simple black preview + filmstrip + filter relationship | Dated XML, Chinese-first strings, no detected license and no strong failure/accessibility contract. Do not copy code. |

**License rule:** use the repository findings as design and architecture references. Do not copy code from the unlicensed LLhon repository or from sources with unclear licensing. The Android implementation remains governed by the prior toolkit report's license audit.

## Adopt / avoid decision table

| Area | Adopt | Avoid |
|---|---|---|
| Hierarchy | One clear primary action; source bar; current tool title; one control card; results after validation | Giant undifferentiated tool grid; competing “export” actions; hidden active/planned status |
| Tool hub | Ten cards with two active V1 cards and eight visibly planned V2 cards | Making planned cards look shipped |
| Editor | Preview, filmstrip, typed time, large handles, explicit Fast/Exact choice | Icon-only editing chrome, fixed phone-only dimensions, ambiguous trim bounds |
| Export | Preflight, visible estimate, determinate progress, cancel, ETA, retry and partial success | Indeterminate “Saving…” dialog; progress without cancellation; publishing before validation |
| Results | Validated outputs, preview, share next, share all, failed/canceled outputs retained as reference | Treating every generated file as shareable or losing valid parts after one failure |
| History | Small local job ledger with status and detail; durable Android path later | Cloud account assumptions or history that only lives in a toast |
| Settings | Theme, preflight preference, reduced-motion respect, privacy boundary | Settings sprawl before the core flow is reliable |
| Layout | Compact phone stack; 600dp+ adaptive tablet arrangement | Desktop sidebar permanently consuming phone width |
| Motion | Transform/opacity, 150–360ms, selection spring only, reduced-motion override | Neon looping decoration, bounce on progress, motion that carries meaning alone |
| Accessibility | Text labels for icon actions, 44px targets, live status, keyboard-equivalent reorder actions, semantic progress | Generic icon buttons, color-only state, inaccessible filmstrip handles |
| Trust copy | Offline, no cloud uploads, source read-only, requested vs actual boundary | Browser media-processing implication, vague privacy claims, false exact-size promises |

## Flagship demo implementation

### File and usage

- **Main deliverable:** `preview/flagship-demo.html`
**Drive copies:** [HTML demo](https://drive.google.com/file/d/1DUdZ4in2vcuWtttk8iW2c20nvuxpkbec/view?usp=drivesdk) · [Markdown handoff](https://docs.google.com/document/d/1IYouuO5xyXh_u6RZsF3TWFSnSGgMeX0K/edit?usp=drivesdk)
- **Run locally:** `python3 -m http.server 4173 --bind 0.0.0.0 --directory preview`, then open `/flagship-demo.html`.
- **Standalone:** one HTML file; inline CSS, SVG and JavaScript; no CDN, package install or external asset dependency.
- **Existing preview assets:** the earlier V1 mirror assets remain as reference; `preview/index.html` now routes the public preview entry to the flagship, while the earlier inline prototype remains available. The new file is the original flagship replacement/extension for this research pass.

### Implemented flows

- Hub with all ten tools and explicit V1/V2 status.
- Splitter by duration / equal parts.
- Trimmer with typed start/end values, range controls, frame nudge and Fast/Exact choice.
- Local filename picker preview that intentionally does not read media bytes.
- Storage preflight with free-space, read-only source and unique-destination checks.
- Simulated progress with per-part status, cancel, complete, partial failure and retry.
- Validated result list with preview, share next and share all.
- Local history modal and settings modal.
- Dark/light theme toggle with local persistence.
- Reduced-motion CSS path and labelled icon buttons.
- Planned contracts for Merger, Compressor, Crop / Resize, Audio Extractor, Rotate / Flip, Speed Changer, GIF Maker and Frame Extractor.
- Inline Compose token handoff and adopt/avoid rationale.

## Review checklist and evidence boundary

| Check | Result |
|---|---|
| Ten tools represented | Pass — hub and tool rail enumerate all ten |
| V1 vs V2 explicit | Pass — active/planned badges and copy appear in hub, rail, cards and tool workspace |
| Desktop flow | Pass by source review; 1480px shell, adaptive two-column workspace, sticky rail |
| Mobile flow | Pass by source review; 800px rail becomes horizontal scroller, controls stack, 480px actions become full-width |
| Reduced motion | Pass by source review; global `prefers-reduced-motion` rule disables transitions/animations and JS uses smooth-scroll guard |
| Picker | Pass — local filename-only preview; no bytes read |
| Preflight | Pass — storage/read-only/destination check modal |
| Export | Pass — simulated determinate progress |
| Cancel | Pass — unfinished parts are not published |
| Retry | Pass — partial failure preserves completed parts and retries the failed part |
| History | Pass — local simulated ledger in `localStorage` |
| Share | Pass — only validated parts expose share handoff |
| Settings | Pass — theme, preflight and reduced-motion disclosure |
| Browser media processing | Explicitly not claimed; stage uses abstract artwork |
| Android source changes | No Android Kotlin/Gradle/CI files changed in this pass |
| Native app status | V1 remains CI-verified on `main` at `1b9ba54cf4fe325d71199d9098566fcf099833ca`; physical Oppo A96 test is still unverified |

Automated checks run after implementation:

```text
node --check /tmp/flagship-demo.js                         PASS
python3 -m http.server 4173 --bind 0.0.0.0 --directory preview PASS
curl http://127.0.0.1:4173/flagship-demo.html          PASS
```

The demo was source-checked and served successfully in this environment. A real Android device, browser media pipeline and native exporter were intentionally not represented as tested evidence.

## Next native implementation gates

1. Keep the current Android V1 behavior and acceptance boundary unchanged.
2. Add a shared tool registry, job/result model and output lifecycle before implementing V2 tools.
3. Build the picker → preflight → progress → cancel → validation → history contract in Compose for Splitter/Trimmer first.
4. Verify adaptive layouts and accessibility semantics on a real compact phone and a 600dp+ width.
5. Run media acceptance against the hard-bound matrix from `TOOLKIT_10_TOOLS_RESEARCH_AND_PLAN.md`.
6. Install and runtime-test the Debug APK on the Oppo A96 before claiming V1 device readiness.
7. Only then implement Merger/Compressor and later tools in the approved order; keep GIF and MP3 behind their separate licensing, memory and device gates.
