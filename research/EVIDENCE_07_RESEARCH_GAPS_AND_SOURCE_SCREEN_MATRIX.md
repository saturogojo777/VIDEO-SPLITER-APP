# Evidence 07 — research gap closure and screen/source matrix

Compiled 2026-12-22 UTC. This supplement closes two explicit evidence gaps before prototype approval: the current official WhatsApp Status duration and a screen-by-screen comparison of relevant competitor/open-source flows. It does not claim that any Android application was installed, built or run.

## Evidence labels

- **Verified from source/listing:** directly supported by an inspected store listing, official page, repository file or pinned source checkout.
- **Observed in source, runtime unobserved:** the named screen/component/code path was read at the pinned commit, but the app was not built or run.
- **Listing-only, runtime unobserved:** the public Google Play listing text and published screenshots were inspected; the app was not installed, navigated or benchmarked.
- **Assumption / planned test:** a design hypothesis or a validation item that still requires the prototype, engine spike or Oppo A96 evidence.
- **Not observed:** behavior that was not available in the inspected material. It must not be presented as a product fact.

## Official WhatsApp Status duration verification

### Current general Status composer limit

**Verified from official WhatsApp Help Center search excerpts retrieved 2026-12-22 UTC:**

- [How to create and share a status — WhatsApp Help Center](https://faq.whatsapp.com/643144237275579/?cms_platform=android&locale=en_US) states that WhatsApp supports 3GP and MPEG-4 videos and that videos can be **up to 90 seconds long**.
- [Can't create or share status — WhatsApp Help Center](https://faq.whatsapp.com/896930805262380) repeats that status videos have a **maximum duration of 90 seconds** and says that, when a longer video is attempted, only the first 90 seconds will be shared.

The direct FAQ fetch returned HTTP 403 in this environment, so the quoted wording is recorded as an official-domain search excerpt rather than as a direct page scrape. The official domain, page titles and links are preserved for later re-checking.

### Separate third-party Share to Status API constraint

[How to integrate status with third-party apps — WhatsApp Help Center](https://faq.whatsapp.com/669870872481343/?cms_platform=android) lists a **60-second** duration for a video passed through the documented third-party Share to Status integration. This is a separate integration surface and should not be silently generalized to the in-app Status composer’s current 90-second limit.

### Product decision

- Keep a clearly labelled 90-second WhatsApp Status preset based on the current general composer evidence.
- Treat the third-party handoff/API path as a separate compatibility check; do not promise that a 90-second file will be accepted by every WhatsApp sharing surface.
- **Retain Custom duration regardless of either platform value.** Custom means the splitter can produce a user-requested duration; it does not promise that WhatsApp or another destination will accept every resulting file.
- In the Android flow, show the destination/preset limit as a sharing hint, not as the engine’s global maximum. The app’s own hard maximum and post-export validation remain independent.

Status: **official general limit verified; API surface discrepancy explicitly documented; device/share handoff test planned.**

## Competitor screen-by-screen matrix

This is a screen-level comparison of relevant specialist splitters and larger editors. For store products, the link points to the actual inspected Google Play listing containing the published screenshot strip and product description. Those screenshots are listing evidence only: no app was installed or run. For every row, runtime boundaries, cancellation, retry, cleanup and actual file validity are **not observed** unless explicitly stated.

| Product | Screen / step inspected | Link to inspected screen/listing | What was verified or visible | Status and implication |
|---|---|---|---|---|
| Video Splitter for WhatsApp (`com.technicles.videosplitter`) | Home / choose | [Google Play listing](https://play.google.com/store/apps/details?id=com.technicles.videosplitter) | Specialist WhatsApp framing, local selection, presets and custom split are presented. | Listing-only, runtime unobserved. Keep the narrow entry point, but do not copy its branding or screenshot composition. |
| Video Splitter for WhatsApp | Split setup | [Same listing](https://play.google.com/store/apps/details?id=com.technicles.videosplitter) | The listing describes 15/30/60/90-second presets, custom duration and trim. | Listing-only, runtime unobserved. Show preset plus Custom; explain mode and boundary behavior rather than hiding it. |
| Video Splitter for WhatsApp | Results / share | [Same listing](https://play.google.com/store/apps/details?id=com.technicles.videosplitter) | Ordered multi-part save/share and a recent-results style workflow are part of the listing promise. | Listing-only, runtime unobserved. Results and ordered sharing are first-class screens in the prototype. |
| Video Splitter — Status Maker (`com.psma.videosplitter`) | Home / choose | [Google Play listing](https://play.google.com/store/apps/details?id=com.psma.videosplitter) | A two-tap status/story splitter with a direct choose-and-split promise is visible in the listing. | Listing-only, runtime unobserved. Preserve the short path; avoid ads and commercial interruptions. |
| Video Splitter — Status Maker | Split setup | [Same listing](https://play.google.com/store/apps/details?id=com.psma.videosplitter) | 15/30-second presets and custom mode are described. | Listing-only, runtime unobserved. A platform preset should never be the only way to enter a duration. |
| Video Splitter — Status Maker | Results / quality | [Same listing](https://play.google.com/store/apps/details?id=com.psma.videosplitter) | The listing positions parts as ready for status sharing; a visible review reports slower processing/lower quality after an update and another reports a watermark change. | Review/listing evidence, runtime unobserved. Validate outputs and keep trust claims narrower than “no quality loss.” |
| Video Splitter & Trim Videos (`com.betteridea.video.split`) | Home / choose | [Google Play listing](https://play.google.com/store/apps/details?id=com.betteridea.video.split) | The listing offers duration, quantity, file-size and manual-point entry alongside trim. | Listing-only, runtime unobserved. Use a focused V1 and defer file-size splitting; keep explicit time entry. |
| Video Splitter & Trim Videos | Split / trim controls | [Same listing](https://play.google.com/store/apps/details?id=com.betteridea.video.split) | Multiple setup modes and manual points are visible in the product description/screens. | Listing-only, runtime unobserved. Separate Split and Trim so the user does not have to infer the current job. |
| Video Splitter & Trim Videos | Results | [Same listing](https://play.google.com/store/apps/details?id=com.betteridea.video.split) | Numbered outputs and quality choices are described; a review reports a requested 10-second split displayed as 11 seconds. | Review/listing evidence, runtime unobserved. Show planned and validated durations instead of trusting requested timestamps. |
| Video Splitter: Story Cutter (`com.riseapps.videosplitter`) | Choose / setup | [Google Play listing](https://play.google.com/store/apps/details?id=com.riseapps.videosplitter) | The listing presents split duration or one trim range, preview and save/share. | Listing-only, runtime unobserved. This split-versus-trim mental model is appropriate for a narrow first release. |
| Video Splitter: Story Cutter | Boundary entry | [Same listing](https://play.google.com/store/apps/details?id=com.riseapps.videosplitter) | A visible review reports 1–2 second drift and difficulty entering exact seconds. | Review evidence, runtime unobserved. Add typed time fields/visible boundaries and a Fast warning. |
| Video Splitter: Story Cutter | Results / share | [Same listing](https://play.google.com/store/apps/details?id=com.riseapps.videosplitter) | Preview and per-part share are described. | Listing-only, runtime unobserved. Keep per-part share and add validation status. |
| Video Cutter for Long Story (`com.tushar.storysplitter`) | Setup | [Google Play listing](https://play.google.com/store/apps/details?id=com.tushar.storysplitter) | Custom duration, preview, trim and per-part sharing are described. | Listing-only, runtime unobserved. Keep Custom and trim adjacent but distinct. |
| Video Cutter for Long Story | Results / sharing | [Same listing](https://play.google.com/store/apps/details?id=com.tushar.storysplitter) | A positive review praises organized per-part sharing; another reports 6:55/6:57 results for a requested 6:56 and early/skipped boundaries. | Review evidence, runtime unobserved. Ordered sharing is useful only when each output is validated and labelled. |
| CapCut (`com.lemon.lvoverseas`) | Home / project entry | [Google Play listing](https://play.google.com/store/apps/details?id=com.lemon.lvoverseas) | Large-editor positioning, templates, projects and a broad creation surface are visible. | Listing-only, runtime unobserved. Use the clarity of a focused entry, not general-editor scope. |
| CapCut | Timeline / export | [Same listing](https://play.google.com/store/apps/details?id=com.lemon.lvoverseas) | Multi-track timeline, split/merge, captions, effects and export controls are described. | Listing-only, runtime unobserved. Defer effects, music, templates and multi-track work. |
| InShot (`com.camerasideas.instashot`) | Edit / export | [Google Play listing](https://play.google.com/store/apps/details?id=com.camerasideas.instashot) | Friendly trim/merge, social ratios, music, effects and export are visible. | Listing-only, runtime unobserved. Social context is useful; commercial/editorial complexity is not V1 scope. |

### Competitor behaviors explicitly not observed

Across all store competitors above, the following were **not run or directly observed** in this research pass: exact keyframe placement; video/audio end validation; output duration after muxing; cancellation during a multi-part job; retry of one failed part; cleanup after cancellation/failure; whether a source file is untouched; actual offline behavior; gallery publication atomicity; WhatsApp handoff success; performance, heat or memory on Oppo A96. These are planned prototype/engine/device tests, not competitor facts.

## Open-source screen/source/component matrix

Each link below is a pinned GitHub source link to the actual inspected file/component at the checkout commit recorded in the evidence pack. Source behavior is verified at code-reading level; no listed app was built or run during this pass.

| Project / license | Screen or component | Inspected source link | Source-level finding | Runtime status / decision |
|---|---|---|---|---|
| [StatusCut · MIT](https://github.com/DeveloperSarim/StatusCut/tree/b3345774c4fc989fb7824ed435fedd56c2d60582) | Home / status list | [`StatusCutScreen.kt`](https://github.com/DeveloperSarim/StatusCut/blob/b3345774c4fc989fb7824ed435fedd56c2d60582/app/src/main/java/app/statuscut/StatusCutScreen.kt) | State separates home, statuses/recent, editor, result, viewer and settings; pick-video and recent work share a vertical surface. | Observed in source, runtime unobserved. Adopt job structure, not visual identity. |
| StatusCut · MIT | Editor / setup | [`StatusCutScreen.kt`](https://github.com/DeveloperSarim/StatusCut/blob/b3345774c4fc989fb7824ed435fedd56c2d60582/app/src/main/java/app/statuscut/StatusCutScreen.kt) and [`Components.kt`](https://github.com/DeveloperSarim/StatusCut/blob/b3345774c4fc989fb7824ed435fedd56c2d60582/app/src/main/java/app/statuscut/Components.kt) | Clip-length pills, predicted part count, labelled controls and a primary split action are visible in code. | Observed in source, runtime unobserved. Use standard semantic controls first. |
| StatusCut · MIT | Export / processing | [`SplitService.kt`](https://github.com/DeveloperSarim/StatusCut/blob/b3345774c4fc989fb7824ed435fedd56c2d60582/app/src/main/java/app/statuscut/SplitService.kt) and [`VideoProcessor.kt`](https://github.com/DeveloperSarim/StatusCut/blob/b3345774c4fc989fb7824ed435fedd56c2d60582/app/src/main/java/app/statuscut/VideoProcessor.kt) | Foreground-priority work, notification progress/cancel, cleanup and Media3 clipping/trim optimisation are represented. | Observed in source, runtime unobserved. Strengthen the failure path by retaining validated earlier parts. |
| StatusCut · MIT | Results / sharing | [`StatusCutScreen.kt`](https://github.com/DeveloperSarim/StatusCut/blob/b3345774c4fc989fb7824ed435fedd56c2d60582/app/src/main/java/app/statuscut/StatusCutScreen.kt) | Share-all, per-part share and posted markers are represented. | Observed in source, runtime unobserved. Keep Share next, Share all and per-part status. |
| [LosslessCut Android · Apache-2.0](https://github.com/tazztone/losslesscut-android/tree/d16dcb73a734554438b0ff8625aa0dd5e106fb51) | Timeline / seeker | [`CustomVideoSeeker.kt`](https://github.com/tazztone/losslesscut-android/blob/d16dcb73a734554438b0ff8625aa0dd5e106fb51/app/src/main/java/com/tazztone/losslesscut/customviews/CustomVideoSeeker.kt) and [`SeekerTouchHandler.kt`](https://github.com/tazztone/losslesscut-android/blob/d16dcb73a734554438b0ff8625aa0dd5e106fb51/app/src/main/java/com/tazztone/losslesscut/customviews/SeekerTouchHandler.kt) | Keyframe markers, snapping, pinch/zoom and touch mapping are implemented. | Observed in source, runtime unobserved. Defer custom timeline until Material controls fail the need. |
| LosslessCut Android · Apache-2.0 | Accessibility / playhead | [`SeekerAccessibilityHelper.kt`](https://github.com/tazztone/losslesscut-android/blob/d16dcb73a734554438b0ff8625aa0dd5e106fb51/app/src/main/java/com/tazztone/losslesscut/customviews/SeekerAccessibilityHelper.kt) | Virtual handle/playhead nodes expose descriptions and scroll-forward/back actions. | Observed in source, runtime unobserved. Preserve an alternate precise input path and semantics. |
| LosslessCut Android · Apache-2.0 | Loading / success | [`LoadingOverlay.kt`](https://github.com/tazztone/losslesscut-android/blob/d16dcb73a734554438b0ff8625aa0dd5e106fb51/app/src/main/java/com/tazztone/losslesscut/ui/compose/loading/LoadingOverlay.kt) and [`ExportSuccessScreen.kt`](https://github.com/tazztone/losslesscut-android/blob/d16dcb73a734554438b0ff8625aa0dd5e106fb51/app/src/main/java/com/tazztone/losslesscut/ui/compose/export/ExportSuccessScreen.kt) | Determinate/indeterminate loading, cancel feedback and share/open success actions are represented. | Observed in source, runtime unobserved. Use readable progress and explicit cancellation. |
| [Open Video Editor · GPL-3.0](https://github.com/devhyper/open-video-editor/tree/8433439dc2cfbb8946155c86a808a0587a6c2d6f) | Editor / range controls | [`VideoEditorScreen.kt`](https://github.com/devhyper/open-video-editor/blob/8433439dc2cfbb8946155c86a808a0587a6c2d6f/app/src/main/java/io/github/devhyper/openvideoeditor/videoeditor/VideoEditorScreen.kt) | Material RangeSlider/Slider, preview and playback controls provide a useful precise-edit pattern. | Observed in source, runtime unobserved. Reference only; do not copy GPL code or identity. |
| Open Video Editor · GPL-3.0 | Main / export | [`MainScreen.kt`](https://github.com/devhyper/open-video-editor/blob/8433439dc2cfbb8946155c86a808a0587a6c2d6f/app/src/main/java/io/github/devhyper/openvideoeditor/main/MainScreen.kt) | Top-level navigation and export dialog/state are represented. | Observed in source, runtime unobserved. Keep V1 narrower than a general editor. |
| [ClearCut · MIT](https://github.com/SysAdminDoc/ClearCut/tree/b9e6430daba1fb781dc7bb9a1c532a78b63228dd) | Adaptive editor | [`AdaptiveEditorLayoutPolicy.kt`](https://github.com/SysAdminDoc/ClearCut/blob/b9e6430daba1fb781dc7bb9a1c532a78b63228dd/app/src/main/java/com/novacut/editor/ui/editor/AdaptiveEditorLayoutPolicy.kt) and [`EditorScreen.kt`](https://github.com/SysAdminDoc/ClearCut/blob/b9e6430daba1fb781dc7bb9a1c532a78b63228dd/app/src/main/java/com/novacut/editor/ui/editor/EditorScreen.kt) | Window-size decisions and adaptive single/two/three-pane layouts are explicit. | Observed in source, runtime unobserved. Use width/height decisions rather than phone/tablet guesses. |
| ClearCut · MIT | Timeline / semantics | [`Timeline.kt`](https://github.com/SysAdminDoc/ClearCut/blob/b9e6430daba1fb781dc7bb9a1c532a78b63228dd/app/src/main/java/com/novacut/editor/ui/editor/Timeline.kt) | Lazy thumbnail handling, haptic/accessibility actions and visible clip descriptions are represented. | Observed in source, runtime unobserved. Keep semantics; defer full timeline complexity. |
| ClearCut · MIT | Export overlay | [`ExportProgressOverlay.kt`](https://github.com/SysAdminDoc/ClearCut/blob/b9e6430daba1fb781dc7bb9a1c532a78b63228dd/app/src/main/java/com/novacut/editor/ui/editor/ExportProgressOverlay.kt) | Progress range, live-region description, elapsed/remaining estimates and cancel action are represented. | Observed in source, runtime unobserved. Prototype mirrors readable progress/cancel states. |
| [OpenCut · MIT](https://github.com/zaitxcode/opencut/tree/89af7e7edeeebe432769064957f3d1a9deadcbb4) | Timeline | [`TimelineView.kt`](https://github.com/zaitxcode/opencut/blob/89af7e7edeeebe432769064957f3d1a9deadcbb4/app/src/main/java/com/zaitxcode/opencut/ui/editor/TimelineView.kt) | Drag gestures map to split, duplicate and delete operations. | Observed in source, runtime unobserved. Do not adopt its broad editor/account/network scope. |
| OpenCut · MIT | Export | [`ExportScreen.kt`](https://github.com/zaitxcode/opencut/blob/89af7e7edeeebe432769064957f3d1a9deadcbb4/app/src/main/java/com/zaitxcode/opencut/ui/export/ExportScreen.kt) | Percentage progress and an export route are represented. | Observed in source, runtime unobserved. Prototype makes cancellation and partial retention more explicit. |
| [StreamClip · Apache-2.0 flavour](https://github.com/pisces312/StreamClip/tree/c02ae80bfb4aed0c9dc0450eea9bd870020ba9ca) | Simple trim | [`TrimSimpleFragment.kt`](https://github.com/pisces312/StreamClip/blob/c02ae80bfb4aed0c9dc0450eea9bd870020ba9ca/app/src/main/java/com/pisces312/streamclip/ui/trim/TrimSimpleFragment.kt) | Typed time entry and preview are represented. | Observed in source, runtime unobserved. Supports explicit time entry; engine suitability remains unproven. |
| StreamClip · Apache-2.0 flavour | Range trim | [`Trim2Fragment.kt`](https://github.com/pisces312/StreamClip/blob/c02ae80bfb4aed0c9dc0450eea9bd870020ba9ca/app/src/main/java/com/pisces312/streamclip/ui/trim/Trim2Fragment.kt) | RangeSlider-based trim interaction is represented. | Observed in source, runtime unobserved. Use as an interaction reference only. |

### Open-source behavior explicitly not observed

No repository above was built or run in this pass. Therefore the following remain unobserved for every project: actual gesture feel; TalkBack semantics in a running build; frame accuracy; audio/video duration after export; codec/container coverage; background behavior; cancellation race handling; cleanup success; gallery publication; performance/heat/memory; WhatsApp handoff; and Oppo A96 behavior. Source inspection is not device evidence.

## Decisions carried into the clickable prototype

1. Keep the familiar path but make it explicit: **Home → Choose Video → Split or Trim → Review Parts → Export → Results and Sharing**.
2. Show Fast/Exact before export, with target and safe boundaries visible.
3. Treat a hard maximum as a validation rule, not a timestamp suggestion.
4. Show simulated progress, cancellation, partial failure, retry and retention of earlier successful parts.
5. Keep custom duration independent of the current WhatsApp preset/API limit.
6. Use an original provisional visual direction only; final brand name, palette, typography and iconography remain open.

The prototype is a design study. Android implementation, deployment and paid services remain blocked pending explicit review and approval.
